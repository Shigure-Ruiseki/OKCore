
package ruiseki.okcore.client.model.unbaked;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

public final class ItemLayerModel {

    private static final ConcurrentMap<List<String>, List<Layer>> CACHE = new ConcurrentHashMap<>();

    private static final ConcurrentMap<CacheKey, SpriteAnalysis> ANALYSIS_CACHE = new ConcurrentHashMap<>();

    private ItemLayerModel() {}

    public static void clearCache() {
        CACHE.clear();
        ANALYSIS_CACHE.clear();
    }

    public static int getCacheSize() {
        return CACHE.size();
    }

    public static int getAnalysisCacheSize() {
        return ANALYSIS_CACHE.size();
    }

    public static List<Layer> getLayers(Map<String, String> textures) {
        List<String> textureNames = resolveTextureNames(textures);

        return CACHE.computeIfAbsent(textureNames, ItemLayerModel::loadLayers);
    }

    private static List<String> resolveTextureNames(Map<String, String> textures) {
        List<String> textureNames = new ArrayList<>();

        for (int index = 0;; index++) {
            String textureName = textures.get("#layer" + index);

            if (textureName == null) {
                textureName = textures.get("layer" + index);
            }

            if (textureName == null) {
                break;
            }

            if (textureName.startsWith("#")) {
                textureName = "minecraft:missing";
            }

            textureNames.add(textureName);
        }

        return List.copyOf(textureNames);
    }

    private static List<Layer> loadLayers(List<String> textureNames) {
        var atlas = Minecraft.getMinecraft()
            .getTextureMapBlocks();

        List<Layer> layers = new ArrayList<>(textureNames.size());

        for (int index = 0; index < textureNames.size(); index++) {
            String textureName = textureNames.get(index);

            TextureAtlasSprite sprite = atlas.getAtlasSprite(textureName);

            SpriteAnalysis analysis = analyze(textureName, sprite);

            layers.add(new Layer(index, textureName, sprite, analysis));
        }

        return List.copyOf(layers);
    }

    private static SpriteAnalysis analyze(String textureName, TextureAtlasSprite sprite) {
        Objects.requireNonNull(textureName, "textureName");
        Objects.requireNonNull(sprite, "sprite");

        CacheKey key = new CacheKey(textureName, sprite);

        return ANALYSIS_CACHE.computeIfAbsent(key, ignored -> analyzeUncached(textureName, sprite));
    }

    private static SpriteAnalysis analyzeUncached(String textureName, TextureAtlasSprite sprite) {
        int width = sprite.getIconWidth();
        int height = sprite.getIconHeight();

        FaceData faceData = new FaceData(width, height);

        boolean translucent = false;
        boolean foundFrame = false;

        // Analyze all available animation frames.
        for (int frame = 0; frame < sprite.getFrameCount(); frame++) {
            int[][] frameData = sprite.getFrameTextureData(frame);

            if (frameData == null || frameData.length == 0 || frameData[0] == null) {
                continue;
            }

            int[] pixels = frameData[0];

            if (pixels.length < width * height) {
                continue;
            }

            foundFrame = true;
            translucent |= analyzeFrame(pixels, width, height, faceData);
        }

        // Static textures may have their frame data cleared by Forge.
        if (!foundFrame) {
            int[] pixels = loadTexturePixels(textureName, width, height);

            if (pixels != null) {
                translucent = analyzeFrame(pixels, width, height, faceData);
            }
        }

        return new SpriteAnalysis(faceData, translucent);
    }

    private static boolean analyzeFrame(int[] pixels, int width, int height, FaceData faceData) {
        boolean translucent = false;

        boolean[] previousVertical = new boolean[width];
        Arrays.fill(previousVertical, true);

        for (int v = 0; v < height; v++) {
            boolean previousHorizontal = true;

            for (int u = 0; u < width; u++) {
                int alpha = getAlpha(pixels, width, height, u, v);

                boolean transparent = alpha / 255f <= 0.1f;

                if (!transparent && alpha < 255) {
                    translucent = true;
                }

                // WEST: transparent -> opaque
                if (previousHorizontal && !transparent) {
                    faceData.set(ForgeDirection.WEST, u, v);
                }

                // EAST: opaque -> transparent
                if (!previousHorizontal && transparent) {
                    faceData.set(ForgeDirection.EAST, u - 1, v);
                }

                // UP: transparent -> opaque
                if (previousVertical[u] && !transparent) {
                    faceData.set(ForgeDirection.UP, u, v);
                }

                // DOWN: opaque -> transparent
                if (!previousVertical[u] && transparent) {
                    faceData.set(ForgeDirection.DOWN, u, v - 1);
                }

                previousHorizontal = transparent;
                previousVertical[u] = transparent;
            }

            // Right edge
            if (!previousHorizontal) {
                faceData.set(ForgeDirection.EAST, width - 1, v);
            }
        }

        // Bottom edge
        for (int u = 0; u < width; u++) {
            if (!previousVertical[u]) {
                faceData.set(ForgeDirection.DOWN, u, height - 1);
            }
        }

        return translucent;
    }

    private static int getAlpha(int[] pixels, int width, int height, int u, int v) {
        return pixels[u + (height - 1 - v) * width] >>> 24 & 0xFF;
    }

    private static int[] loadTexturePixels(String textureName, int width, int height) {
        ResourceLocation texture;

        try {
            texture = new ResourceLocation(textureName);
        } catch (IllegalArgumentException e) {
            return null;
        }

        String path = texture.getResourcePath();

        if (!path.startsWith("textures/")) {
            path = "textures/" + path;
        }

        if (!path.endsWith(".png")) {
            path += ".png";
        }

        ResourceLocation resourceLocation = new ResourceLocation(texture.getResourceDomain(), path);

        IResourceManager resourceManager = Minecraft.getMinecraft()
            .getResourceManager();

        try {
            IResource resource = resourceManager.getResource(resourceLocation);

            try (InputStream input = resource.getInputStream()) {
                BufferedImage image = ImageIO.read(input);

                if (image == null) {
                    return null;
                }

                int imageWidth = image.getWidth();
                int imageHeight = image.getHeight();

                if (imageWidth != width || imageHeight < height) {
                    return null;
                }

                return image.getRGB(0, 0, width, height, null, 0, width);
            }
        } catch (IOException e) {
            return null;
        }
    }

    public static final class FaceData {

        private final int width;
        private final int height;

        private final EnumMap<ForgeDirection, BitSet> data = new EnumMap<>(ForgeDirection.class);

        private FaceData(int width, int height) {
            this.width = width;
            this.height = height;

            data.put(ForgeDirection.WEST, new BitSet(width * height));
            data.put(ForgeDirection.EAST, new BitSet(width * height));
            data.put(ForgeDirection.UP, new BitSet(width * height));
            data.put(ForgeDirection.DOWN, new BitSet(width * height));
        }

        private void set(ForgeDirection side, int u, int v) {
            BitSet bits = data.get(side);

            if (bits == null || u < 0 || u >= width || v < 0 || v >= height) {
                return;
            }

            bits.set(v * width + u);
        }

        public boolean get(ForgeDirection side, int u, int v) {
            BitSet bits = data.get(side);

            if (bits == null || u < 0 || u >= width || v < 0 || v >= height) {
                return false;
            }

            return bits.get(v * width + u);
        }
    }

    public static final class SpriteAnalysis {

        private final FaceData faceData;
        private final boolean translucent;

        private SpriteAnalysis(FaceData faceData, boolean translucent) {
            this.faceData = faceData;
            this.translucent = translucent;
        }

        public FaceData getFaceData() {
            return faceData;
        }

        public boolean isTranslucent() {
            return translucent;
        }
    }

    private static final class CacheKey {

        private final String textureName;
        private final TextureAtlasSprite sprite;

        private CacheKey(String textureName, TextureAtlasSprite sprite) {
            this.textureName = textureName;
            this.sprite = sprite;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }

            if (!(obj instanceof CacheKey other)) {
                return false;
            }

            return sprite == other.sprite && textureName.equals(other.textureName);
        }

        @Override
        public int hashCode() {
            return 31 * textureName.hashCode() + System.identityHashCode(sprite);
        }
    }

    public record Layer(int tintIndex, String textureName, TextureAtlasSprite sprite, SpriteAnalysis analysis) {}
}
