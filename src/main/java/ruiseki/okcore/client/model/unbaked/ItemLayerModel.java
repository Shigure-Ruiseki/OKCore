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

    private static final Matrix4fc IDENTITY = new Matrix4f();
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

    // ---------------------------------------------------------------------
    // Baking
    // ---------------------------------------------------------------------

    public static BakedModel bake(Map<String, String> textures, Map<Position, ModelDisplay> display, boolean useAO,
        String renderType, Matrix4fc rotation) {
        ArrayList<ModelQuadView> quads = new ArrayList<>();
        Map<ModelQuadFacing, ArrayList<ModelQuadView>> sidedQuadStore = new HashMap<>();
        sidedQuadStore.put(UNASSIGNED, quads);

        boolean isIdentity = rotation.equals(IDENTITY, 1.0e-6f);
        List<Layer> layers = getLayers(textures);

        for (int i = 0; i < layers.size(); i++) {
            Layer layer = layers.get(i);
            float zExpand = i * LAYER_Z_OFFSET;
            LayerContext ctx = new LayerContext(
                layer.sprite(),
                layer.tintIndex(),
                i,
                FRONT_Z - zExpand,
                BACK_Z + zExpand,
                useAO,
                renderType,
                rotation,
                isIdentity,
                quads);

            bakeSprite(ctx, layer.analysis());
        }

        return new PileOfQuads(sidedQuadStore, display, null);
    }

    private static void bakeSprite(LayerContext ctx, SpriteAnalysis analysis) {
        FaceData faceData = analysis.getFaceData();
        boolean translucent = analysis.isTranslucent();

        bakeHorizontalSides(ctx, faceData, translucent);
        bakeVerticalSides(ctx, faceData, translucent);
        buildFrontBack(ctx, faceData);
    }

    // ---------------------------------------------------------------------
    // Side quads
    // ---------------------------------------------------------------------

    private static void bakeHorizontalSides(LayerContext ctx, FaceData faceData, boolean translucent) {
        int width = ctx.sprite.getIconWidth();
        int height = ctx.sprite.getIconHeight();

        for (ForgeDirection side : HORIZONTAL_SIDES) {
            int offset = side == ForgeDirection.DOWN ? 1 : 0;

            for (int v = 0; v < height; v++) {
                if (!translucent) {
                    int start = -1;
                    int end = -1;

                    for (int u = 0; u < width; u++) {
                        if (faceData.get(side, u, v)) {
                            if (start < 0) start = u;
                            end = u + 1;
                        }
                    }

                    if (start >= 0) {
                        buildSideQuad(ctx, side, start, v + offset, end - start);
                    }
                } else {
                    int start = -1;

                    for (int u = 0; u <= width; u++) {
                        boolean face = u < width && faceData.get(side, u, v);

                        if (face && start < 0) {
                            start = u;
                        } else if (!face && start >= 0) {
                            buildSideQuad(ctx, side, start, v + offset, u - start);
                            start = -1;
                        }
                    }
                }
            }
        }
    }

    private static void bakeVerticalSides(LayerContext ctx, FaceData faceData, boolean translucent) {
        int width = ctx.sprite.getIconWidth();
        int height = ctx.sprite.getIconHeight();

        for (ForgeDirection side : VERTICAL_SIDES) {
            int offset = side == ForgeDirection.EAST ? 1 : 0;

            for (int u = 0; u < width; u++) {
                if (!translucent) {
                    int start = -1;
                    int end = -1;

                    for (int v = 0; v < height; v++) {
                        if (faceData.get(side, u, v)) {
                            if (start < 0) start = v;
                            end = v + 1;
                        }
                    }

                    if (start >= 0) {
                        buildSideQuad(ctx, side, u + offset, start, end - start);
                    }
                } else {
                    int start = -1;

                    for (int v = 0; v <= height; v++) {
                        boolean face = v < height && faceData.get(side, u, v);

                        if (face && start < 0) {
                            start = v;
                        } else if (!face && start >= 0) {
                            buildSideQuad(ctx, side, u + offset, start, v - start);
                            start = -1;
                        }
                    }
                }
            }
        }
    }

    private static void buildSideQuad(LayerContext ctx, ForgeDirection side, int u, int v, int size) {
        int width = ctx.sprite.getIconWidth();
        int height = ctx.sprite.getIconHeight();

        float x0 = (float) u / width;
        float y0 = (float) v / height;
        float x1 = x0;
        float y1 = y0;

        float z0 = ctx.frontZ - SIDE_Z_EXPAND;
        float z1 = ctx.backZ + SIDE_Z_EXPAND;

        switch (side) {
            case WEST -> {
                z0 = ctx.backZ + SIDE_Z_EXPAND;
                z1 = ctx.frontZ - SIDE_Z_EXPAND;
                y1 = (float) (v + size) / height;
            }
            case EAST -> y1 = (float) (v + size) / height;
            case DOWN -> {
                z0 = ctx.backZ + SIDE_Z_EXPAND;
                z1 = ctx.frontZ - SIDE_Z_EXPAND;
                x1 = (float) (u + size) / width;
            }
            case UP -> x1 = (float) (u + size) / width;
            default -> throw new IllegalArgumentException("Unsupported side: " + side);
        }

        // Inset UVs inside the pixel before expanding quad geometry
        float dx = side.offsetX * SIDE_EPSILON / width;
        float dy = side.offsetY * SIDE_EPSILON / height;

        float u0 = 16f * (x0 - dx);
        float u1 = 16f * (x1 - dx);
        float v0 = 16f * (1f - y0 - dy);
        float v1 = 16f * (1f - y1 - dy);

        if (side == ForgeDirection.WEST || side == ForgeDirection.EAST) {
            float spanEps = (SIDE_EPSILON / height) * 16f;
            v0 -= spanEps;
            v1 += spanEps;
            y0 -= SIDE_SPAN_EXPAND;
            y1 += SIDE_SPAN_EXPAND;
        } else {
            float spanEps = (SIDE_EPSILON / width) * 16f;
            u0 += spanEps;
            u1 -= spanEps;
            x0 -= SIDE_SPAN_EXPAND;
            x1 += SIDE_SPAN_EXPAND;
        }

        ForgeDirection outDir = remap(side);
        float sideExpand = ctx.layerIndex * LAYER_SIDE_OFFSET;
        x0 += outDir.offsetX * sideExpand;
        x1 += outDir.offsetX * sideExpand;
        y0 += outDir.offsetY * sideExpand;
        y1 += outDir.offsetY * sideExpand;

        float[] positions = { x0, y0, z0, x1, y1, z0, x1, y1, z1, x0, y0, z1 };
        float[] uv = { u0, v0, u1, v1, u1, v1, u0, v0 };

        addGeneratedQuad(ctx, outDir, positions, uv);
    }

    private static ForgeDirection remap(ForgeDirection side) {
        return switch (side) {
            case UP -> ForgeDirection.DOWN;
            case DOWN -> ForgeDirection.UP;
            default -> side;
        };
    }

    // ---------------------------------------------------------------------
    // Front & back quads
    // ---------------------------------------------------------------------

    private static void buildFrontBack(LayerContext ctx, FaceData faceData) {
        int width = ctx.sprite.getIconWidth();
        int height = ctx.sprite.getIconHeight();

        if (!faceData.hasOpaquePixels()) {
            emitFrontBackRect(ctx, 0, 0, width, height, width, height);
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
                while (v + h < height && isRowUnvisitedOpaque(faceData, visited, u, v + h, w, width)) {
                    h++;
                }

                for (int dy = 0; dy < h; dy++) {
                    int rowOffset = (v + dy) * width + u;
                    visited.set(rowOffset, rowOffset + w);
                }

                emitFrontBackRect(ctx, u, v, u + w, v + h, width, height);
            }
        }
    }

    private static boolean isRowUnvisitedOpaque(FaceData faceData, BitSet visited, int uStart, int v, int w,
        int width) {
        int rowOffset = v * width + uStart;
        for (int dx = 0; dx < w; dx++) {
            if (visited.get(rowOffset + dx) || !faceData.isOpaque(uStart + dx, v)) {
                return false;
            }
        }
        return true;
    }

    private static void emitFrontBackRect(LayerContext ctx, int uMin, int vMin, int uMax, int vMax, int width,
        int height) {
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

        addGeneratedQuad(
            ctx,
            ForgeDirection.NORTH,
            new float[] { x0, y0, ctx.frontZ, x0, y1, ctx.frontZ, x1, y1, ctx.frontZ, x1, y0, ctx.frontZ },
            new float[] { tu0, tv0, tu0, tv1, tu1, tv1, tu1, tv0 });

        addGeneratedQuad(
            ctx,
            ForgeDirection.SOUTH,
            new float[] { x0, y0, ctx.backZ, x1, y0, ctx.backZ, x1, y1, ctx.backZ, x0, y1, ctx.backZ },
            new float[] { tu0, tv0, tu1, tv0, tu1, tv1, tu0, tv1 });
    }

    private static void addGeneratedQuad(LayerContext ctx, ForgeDirection direction, float[] positions, float[] uv) {
        ModelQuad quad = new ModelQuad();
        quad.setSprite(ctx.sprite);
        quad.setColorIndex(ctx.tint);
        quad.setHasAmbientOcclusion(ctx.useAO);
        quad.setDirectionalShading(true);

        if ("translucent".equals(ctx.renderType) || "minecraft:translucent".equals(ctx.renderType)) {
            quad.setTransparent();
        }

        ModelQuadFacing lightFace = rotateFacing(fromForgeDir(direction), ctx.rotation);
        quad.setLightFace(lightFace == UNASSIGNED ? POS_Y : lightFace);

        Vector3f vertex = new Vector3f();
        Vector4f transformed = ctx.isIdentity ? null : new Vector4f();

        for (int i = 0; i < 4; i++) {
            vertex.set(positions[i * 3], positions[i * 3 + 1], positions[i * 3 + 2]);

            if (transformed != null) {
                transformed.set(vertex.x() - 0.5f, vertex.y() - 0.5f, vertex.z() - 0.5f, 1.0f);
                ctx.rotation.transform(transformed);
                vertex.set(transformed.x() + 0.5f, transformed.y() + 0.5f, transformed.z() + 0.5f);
            }

            quad.setX(i, vertex.x());
            quad.setY(i, vertex.y());
            quad.setZ(i, vertex.z());
            quad.setColor(i, -1);
            quad.setTexU(i, ctx.sprite.getInterpolatedU(uv[i * 2]));
            quad.setTexV(i, ctx.sprite.getInterpolatedV(uv[i * 2 + 1]));
        }

        ctx.quads.add(quad);
    }

    // ---------------------------------------------------------------------
    // Sprite analysis & cache
    // ---------------------------------------------------------------------

    public static List<Layer> getLayers(Map<String, String> textures) {
        return CACHE.computeIfAbsent(resolveTextureNames(textures), ItemLayerModel::loadLayers);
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
            layers.add(new Layer(index, textureName, sprite, analyze(textureName, sprite)));
        }

        return List.copyOf(layers);
    }

    private static SpriteAnalysis analyze(String textureName, TextureAtlasSprite sprite) {
        Objects.requireNonNull(textureName, "textureName");
        Objects.requireNonNull(sprite, "sprite");

        return ANALYSIS_CACHE
            .computeIfAbsent(new CacheKey(textureName, sprite), ignored -> analyzeUncached(textureName, sprite));
    }

    private static SpriteAnalysis analyzeUncached(String textureName, TextureAtlasSprite sprite) {
        int width = sprite.getIconWidth();
        int height = sprite.getIconHeight();

        FaceData faceData = new FaceData(width, height);
        boolean translucent = false;
        boolean foundFrame = false;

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
                int alpha = (pixels[u + (height - 1 - v) * width] >>> 24) & 0xFF;
                boolean transparent = alpha / 255f <= 0.1f;

                if (!transparent) {
                    faceData.setOpaque(u, v);
                    if (alpha < 255) {
                        translucent = true;
                    }
                }

                if (previousHorizontal && !transparent) {
                    faceData.set(ForgeDirection.WEST, u, v);
                }
                if (!previousHorizontal && transparent) {
                    faceData.set(ForgeDirection.EAST, u - 1, v);
                }
                if (previousVertical[u] && !transparent) {
                    faceData.set(ForgeDirection.UP, u, v);
                }
                if (!previousVertical[u] && transparent) {
                    faceData.set(ForgeDirection.DOWN, u, v - 1);
                }

                previousHorizontal = transparent;
                previousVertical[u] = transparent;
            }

            if (!previousHorizontal) {
                faceData.set(ForgeDirection.EAST, width - 1, v);
            }
        }

        for (int u = 0; u < width; u++) {
            if (!previousVertical[u]) {
                faceData.set(ForgeDirection.DOWN, u, height - 1);
            }
        }

        return translucent;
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

        try (InputStream input = resourceManager.getResource(resourceLocation)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(input);
            if (image == null || image.getWidth() != width || image.getHeight() < height) {
                return null;
            }
            return image.getRGB(0, 0, width, height, null, 0, width);
        } catch (IOException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------------
    // Data types
    // ---------------------------------------------------------------------

    private record LayerContext(TextureAtlasSprite sprite, int tint, int layerIndex, float frontZ, float backZ,
        boolean useAO, String renderType, Matrix4fc rotation, boolean isIdentity, ArrayList<ModelQuadView> quads) {}

    public static final class FaceData {

        private final int width;
        private final int height;
        private final EnumMap<ForgeDirection, BitSet> data = new EnumMap<>(ForgeDirection.class);
        private final BitSet opaque;

        private FaceData(int width, int height) {
            this.width = width;
            this.height = height;
            this.opaque = new BitSet(width * height);

            for (ForgeDirection side : new ForgeDirection[] { ForgeDirection.WEST, ForgeDirection.EAST,
                ForgeDirection.UP, ForgeDirection.DOWN }) {
                data.put(side, new BitSet(width * height));
            }
        }

        private boolean inBounds(int u, int v) {
            return u >= 0 && u < width && v >= 0 && v < height;
        }

        private void set(ForgeDirection side, int u, int v) {
            BitSet bits = data.get(side);
            if (bits != null && inBounds(u, v)) {
                bits.set(v * width + u);
            }
        }

        public boolean get(ForgeDirection side, int u, int v) {
            BitSet bits = data.get(side);
            return bits != null && inBounds(u, v) && bits.get(v * width + u);
        }

        private void setOpaque(int u, int v) {
            if (inBounds(u, v)) {
                opaque.set(v * width + u);
            }
        }

        public boolean isOpaque(int u, int v) {
            return inBounds(u, v) && opaque.get(v * width + u);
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
            if (this == obj) return true;
            if (!(obj instanceof CacheKey other)) return false;
            return sprite == other.sprite && textureName.equals(other.textureName);
        }

        @Override
        public int hashCode() {
            return 31 * textureName.hashCode() + System.identityHashCode(sprite);
        }
    }

    public record Layer(int tintIndex, String textureName, TextureAtlasSprite sprite, SpriteAnalysis analysis) {}
}
