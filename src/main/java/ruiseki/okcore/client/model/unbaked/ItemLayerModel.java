package ruiseki.okcore.client.model.unbaked;

import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.POS_Y;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.UNASSIGNED;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.fromForgeDir;
import static com.gtnewhorizon.gtnhlib.util.DirectionUtil.rotateFacing;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.HashMap;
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

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.baked.PileOfQuads;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position.ModelDisplay;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuad;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadView;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

public final class ItemLayerModel {

    private static final float FRONT_Z = 7.5f / 16f;
    private static final float BACK_Z = 8.5f / 16f;
    private static final float LAYER_Z_OFFSET = 2.0e-3f;
    private static final float LAYER_SIDE_OFFSET = 1.0e-4f;
    private static final float SIDE_EPSILON = 1.0e-2f;
    private static final float SIDE_Z_EXPAND = 2.0e-3f / 16f;
    private static final float SIDE_SPAN_EXPAND = 2.0e-3f / 16f;

    private static final ForgeDirection[] HORIZONTAL_SIDES = { ForgeDirection.UP, ForgeDirection.DOWN };
    private static final ForgeDirection[] VERTICAL_SIDES = { ForgeDirection.WEST, ForgeDirection.EAST };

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

    public static BakedModel bake(Map<String, String> textures, Map<Position, ModelDisplay> display, boolean useAO,
                                  String renderType, Matrix4fc rotation) {
        Map<ModelQuadFacing, ArrayList<ModelQuadView>> sidedQuadStore = new HashMap<>();

        ArrayList<ModelQuadView> quads = new ArrayList<>();
        sidedQuadStore.put(UNASSIGNED, quads);

        List<Layer> layers = getLayers(textures);

        for (int i = 0; i < layers.size(); i++) {
            Layer layer = layers.get(i);
            bakeSprite(layer.sprite(), layer.tintIndex(), i, layer.analysis(), useAO, renderType, rotation, quads);
        }

        return new PileOfQuads(sidedQuadStore, display, null);
    }

    private static void bakeSprite(TextureAtlasSprite sprite, int tint, int layerIndex, SpriteAnalysis analysis,
                                   boolean useAO, String renderType, Matrix4fc rotation, ArrayList<ModelQuadView> quads) {
        FaceData faceData = analysis.getFaceData();
        boolean translucent = analysis.isTranslucent();

        float zExpand = layerIndex * LAYER_Z_OFFSET;
        float frontZ = FRONT_Z - zExpand;
        float backZ = BACK_Z + zExpand;

        bakeHorizontalSides(
            sprite,
            faceData,
            tint,
            layerIndex,
            frontZ,
            backZ,
            useAO,
            renderType,
            rotation,
            quads,
            translucent);
        bakeVerticalSides(
            sprite,
            faceData,
            tint,
            layerIndex,
            frontZ,
            backZ,
            useAO,
            renderType,
            rotation,
            quads,
            translucent);
        buildFrontBack(sprite, faceData, tint, frontZ, backZ, useAO, renderType, rotation, quads);
    }

    // ---------------------------------------------------------------------
    // Horizontal side quads
    // ---------------------------------------------------------------------

    private static void bakeHorizontalSides(TextureAtlasSprite sprite, FaceData faceData, int tint, int layerIndex,
                                            float frontZ, float backZ, boolean useAO, String renderType, Matrix4fc rotation,
                                            ArrayList<ModelQuadView> quads, boolean translucent) {
        int width = sprite.getIconWidth();
        int height = sprite.getIconHeight();

        for (ForgeDirection side : HORIZONTAL_SIDES) {
            for (int v = 0; v < height; v++) {
                if (!translucent) {
                    int start = -1;
                    int end = -1;

                    for (int u = 0; u < width; u++) {
                        if (faceData.get(side, u, v)) {
                            if (start < 0) {
                                start = u;
                            }
                            end = u + 1;
                        }
                    }

                    if (start >= 0) {
                        int offset = side == ForgeDirection.DOWN ? 1 : 0;
                        buildSideQuad(
                            sprite,
                            side,
                            tint,
                            start,
                            v + offset,
                            end - start,
                            layerIndex,
                            frontZ,
                            backZ,
                            useAO,
                            renderType,
                            rotation,
                            quads);
                    }
                } else {
                    int start = -1;

                    for (int u = 0; u <= width; u++) {
                        boolean face = u < width && faceData.get(side, u, v);

                        if (face && start < 0) {
                            start = u;
                        } else if (!face && start >= 0) {
                            int offset = side == ForgeDirection.DOWN ? 1 : 0;
                            buildSideQuad(
                                sprite,
                                side,
                                tint,
                                start,
                                v + offset,
                                u - start,
                                layerIndex,
                                frontZ,
                                backZ,
                                useAO,
                                renderType,
                                rotation,
                                quads);
                            start = -1;
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Vertical side quads
    // ---------------------------------------------------------------------

    private static void bakeVerticalSides(TextureAtlasSprite sprite, FaceData faceData, int tint, int layerIndex,
                                          float frontZ, float backZ, boolean useAO, String renderType, Matrix4fc rotation,
                                          ArrayList<ModelQuadView> quads, boolean translucent) {
        int width = sprite.getIconWidth();
        int height = sprite.getIconHeight();

        for (ForgeDirection side : VERTICAL_SIDES) {
            for (int u = 0; u < width; u++) {
                if (!translucent) {
                    int start = -1;
                    int end = -1;

                    for (int v = 0; v < height; v++) {
                        if (faceData.get(side, u, v)) {
                            if (start < 0) {
                                start = v;
                            }
                            end = v + 1;
                        }
                    }

                    if (start >= 0) {
                        int offset = side == ForgeDirection.EAST ? 1 : 0;
                        buildSideQuad(
                            sprite,
                            side,
                            tint,
                            u + offset,
                            start,
                            end - start,
                            layerIndex,
                            frontZ,
                            backZ,
                            useAO,
                            renderType,
                            rotation,
                            quads);
                    }
                } else {
                    int start = -1;

                    for (int v = 0; v <= height; v++) {
                        boolean face = v < height && faceData.get(side, u, v);

                        if (face && start < 0) {
                            start = v;
                        } else if (!face && start >= 0) {
                            int offset = side == ForgeDirection.EAST ? 1 : 0;
                            buildSideQuad(
                                sprite,
                                side,
                                tint,
                                u + offset,
                                start,
                                v - start,
                                layerIndex,
                                frontZ,
                                backZ,
                                useAO,
                                renderType,
                                rotation,
                                quads);
                            start = -1;
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Side quad geometry
    // ---------------------------------------------------------------------

    private static void buildSideQuad(TextureAtlasSprite sprite, ForgeDirection side, int tint, int u, int v, int size,
                                      int layerIndex, float frontZ, float backZ, boolean useAO, String renderType, Matrix4fc rotation,
                                      ArrayList<ModelQuadView> quads) {
        final float eps = SIDE_EPSILON;

        int width = sprite.getIconWidth();
        int height = sprite.getIconHeight();

        float x0 = (float) u / width;
        float y0 = (float) v / height;

        float x1 = x0;
        float y1 = y0;

        float z0 = frontZ - SIDE_Z_EXPAND;
        float z1 = backZ + SIDE_Z_EXPAND;

        switch (side) {
            case WEST:
                z0 = backZ + SIDE_Z_EXPAND;
                z1 = frontZ - SIDE_Z_EXPAND;
                // Fall through
            case EAST:
                y1 = (float) (v + size) / height;
                break;

            case DOWN:
                z0 = backZ + SIDE_Z_EXPAND;
                z1 = frontZ - SIDE_Z_EXPAND;
                // Fall through
            case UP:
                x1 = (float) (u + size) / width;
                break;

            default:
                throw new IllegalArgumentException("Unsupported side: " + side);
        }

        // Tính UV từ tọa độ gốc + thụt nhẹ vào trong pixel trước khi nới hình học
        float dx = side.offsetX * eps / width;
        float dy = side.offsetY * eps / height;

        float u0 = 16f * (x0 - dx);
        float u1 = 16f * (x1 - dx);

        float v0 = 16f * (1f - y0 - dy);
        float v1 = 16f * (1f - y1 - dy);

        // Nới nhẹ 2 đầu đoạn pixel để bịt khe hở ở góc bậc thang
        if (side == ForgeDirection.WEST || side == ForgeDirection.EAST) {
            float spanEpsU = (eps / height) * 16f;
            v0 -= spanEpsU;
            v1 += spanEpsU;
            y0 -= SIDE_SPAN_EXPAND;
            y1 += SIDE_SPAN_EXPAND;
        } else {
            float spanEpsU = (eps / width) * 16f;
            u0 += spanEpsU;
            u1 -= spanEpsU;
            x0 -= SIDE_SPAN_EXPAND;
            x1 += SIDE_SPAN_EXPAND;
        }

        ForgeDirection outDir = remap(side);
        float sideExpand = layerIndex * LAYER_SIDE_OFFSET;
        x0 += outDir.offsetX * sideExpand;
        x1 += outDir.offsetX * sideExpand;
        y0 += outDir.offsetY * sideExpand;
        y1 += outDir.offsetY * sideExpand;

        float[] positions = { x0, y0, z0, x1, y1, z0, x1, y1, z1, x0, y0, z1 };
        float[] uv = { u0, v0, u1, v1, u1, v1, u0, v0 };

        addGeneratedQuad(sprite, outDir, tint, positions, uv, useAO, renderType, rotation, quads);
    }

    private static ForgeDirection remap(ForgeDirection side) {
        return switch (side) {
            case UP -> ForgeDirection.DOWN;
            case DOWN -> ForgeDirection.UP;
            default -> side;
        };
    }

    private static void buildFrontBack(TextureAtlasSprite sprite, FaceData faceData, int tint, float frontZ,
                                       float backZ, boolean useAO, String renderType, Matrix4fc rotation, ArrayList<ModelQuadView> quads) {
        int width = sprite.getIconWidth();
        int height = sprite.getIconHeight();

        if (!faceData.hasOpaquePixels()) {
            emitFrontBackRect(
                sprite,
                tint,
                0,
                0,
                width,
                height,
                width,
                height,
                frontZ,
                backZ,
                useAO,
                renderType,
                rotation,
                quads);
            return;
        }

        BitSet visited = new BitSet(width * height);

        for (int v = 0; v < height; v++) {
            for (int u = 0; u < width; u++) {
                int idx = v * width + u;
                if (visited.get(idx) || !faceData.isOpaque(u, v)) {
                    continue;
                }

                int w = 1;
                while (u + w < width && !visited.get(idx + w) && faceData.isOpaque(u + w, v)) {
                    w++;
                }

                int h = 1;
                boolean canExpand = true;
                while (v + h < height && canExpand) {
                    int rowOffset = (v + h) * width + u;
                    for (int dx = 0; dx < w; dx++) {
                        if (visited.get(rowOffset + dx) || !faceData.isOpaque(u + dx, v + h)) {
                            canExpand = false;
                            break;
                        }
                    }
                    if (canExpand) {
                        h++;
                    }
                }

                for (int dy = 0; dy < h; dy++) {
                    int rowOffset = (v + dy) * width + u;
                    visited.set(rowOffset, rowOffset + w);
                }

                emitFrontBackRect(
                    sprite,
                    tint,
                    u,
                    v,
                    u + w,
                    v + h,
                    width,
                    height,
                    frontZ,
                    backZ,
                    useAO,
                    renderType,
                    rotation,
                    quads);
            }
        }
    }

    private static void emitFrontBackRect(TextureAtlasSprite sprite, int tint, int uMin, int vMin, int uMax, int vMax,
                                          int width, int height, float frontZ, float backZ, boolean useAO, String renderType, Matrix4fc rotation,
                                          ArrayList<ModelQuadView> quads) {
        float x0 = (float) uMin / width;
        float y0 = (float) vMin / height;
        float x1 = (float) uMax / width;
        float y1 = (float) vMax / height;

        float epsU = SIDE_EPSILON / width;
        float epsV = SIDE_EPSILON / height;

        float tu0 = 16f * (x0 + epsU);
        float tu1 = 16f * (x1 - epsU);
        float tv0 = 16f * (1f - y0 - epsV);
        float tv1 = 16f * (1f - y1 + epsV);

        // Front
        addGeneratedQuad(
            sprite,
            ForgeDirection.NORTH,
            tint,
            new float[] { x0, y0, frontZ, x0, y1, frontZ, x1, y1, frontZ, x1, y0, frontZ },
            new float[] { tu0, tv0, tu0, tv1, tu1, tv1, tu1, tv0 },
            useAO,
            renderType,
            rotation,
            quads);

        // Back
        addGeneratedQuad(
            sprite,
            ForgeDirection.SOUTH,
            tint,
            new float[] { x0, y0, backZ, x1, y0, backZ, x1, y1, backZ, x0, y1, backZ },
            new float[] { tu0, tv0, tu1, tv0, tu1, tv1, tu0, tv1 },
            useAO,
            renderType,
            rotation,
            quads);
    }

    private static void addGeneratedQuad(TextureAtlasSprite sprite, ForgeDirection direction, int tint,
                                         float[] positions, float[] uv, boolean useAO, String renderType, Matrix4fc rotation,
                                         ArrayList<ModelQuadView> quads) {
        ModelQuad quad = new ModelQuad();

        quad.setSprite(sprite);
        quad.setColorIndex(tint);
        quad.setHasAmbientOcclusion(useAO);
        quad.setDirectionalShading(true);

        if ("translucent".equals(renderType) || "minecraft:translucent".equals(renderType)) {
            quad.setTransparent();
        }

        ModelQuadFacing lightFace = rotateFacing(fromForgeDir(direction), rotation);

        quad.setLightFace(lightFace == UNASSIGNED ? POS_Y : lightFace);

        for (int i = 0; i < 4; i++) {
            Vector3f vertex = new Vector3f(positions[i * 3], positions[i * 3 + 1], positions[i * 3 + 2]);

            applyModelRotation(vertex, rotation);

            quad.setX(i, vertex.x());
            quad.setY(i, vertex.y());
            quad.setZ(i, vertex.z());

            quad.setColor(i, -1);

            quad.setTexU(i, sprite.getInterpolatedU(uv[i * 2]));
            quad.setTexV(i, sprite.getInterpolatedV(uv[i * 2 + 1]));
        }

        quads.add(quad);
    }

    private static void applyModelRotation(Vector3f vertex, Matrix4fc rotation) {
        if (rotation.equals(new Matrix4f(), 1.0e-6f)) return;
        Vector4f transformed = rotation
            .transform(new Vector4f(vertex.x() - 0.5f, vertex.y() - 0.5f, vertex.z() - 0.5f, 1.0f));

        vertex.set(transformed.x() + 0.5f, transformed.y() + 0.5f, transformed.z() + 0.5f);
    }

    // ---------------------------------------------------------------------
    // Sprite analysis & cache
    // ---------------------------------------------------------------------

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

                if (!transparent) {
                    faceData.setOpaque(u, v);
                    if (alpha < 255) {
                        translucent = true;
                    }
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
        private final BitSet opaque;

        private FaceData(int width, int height) {
            this.width = width;
            this.height = height;
            this.opaque = new BitSet(width * height);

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

        private void setOpaque(int u, int v) {
            if (u < 0 || u >= width || v < 0 || v >= height) {
                return;
            }
            opaque.set(v * width + u);
        }

        public boolean isOpaque(int u, int v) {
            if (u < 0 || u >= width || v < 0 || v >= height) {
                return false;
            }
            return opaque.get(v * width + u);
        }

        public boolean hasOpaquePixels() {
            return !opaque.isEmpty();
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
