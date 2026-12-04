
package ruiseki.okcore.client.model.unbaked;

import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.POS_Y;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.UNASSIGNED;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.fromForgeDir;
import static com.gtnewhorizon.gtnhlib.util.DirectionUtil.rotateFacing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraftforge.common.util.ForgeDirection;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.gtnewhorizon.gtnhlib.client.model.BakeData;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.baked.PileOfQuads;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position.ModelDisplay;
import com.gtnewhorizon.gtnhlib.client.model.loading.ResourceLoc.ModelLoc;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.JSONModel;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.MissingModel;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuad;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadView;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

import ruiseki.okcore.helper.SpriteAlphaHelpers;
import ruiseki.okcore.helper.SpriteAlphaHelpers.FaceData;
import ruiseki.okcore.helper.SpriteAlphaHelpers.SpriteAnalysis;

public class BuiltinModel extends JSONModel {

    private final ConcurrentMap<Matrix4f, BakedModel> bakedCache = new ConcurrentHashMap<>();

    private static final float FRONT_Z = 7.5f / 16f;
    private static final float BACK_Z = 8.5f / 16f;
    private static final float SIDE_EPSILON = 1.0e-2f;

    private static final ForgeDirection[] HORIZONTAL_SIDES = { ForgeDirection.UP, ForgeDirection.DOWN };

    private static final ForgeDirection[] VERTICAL_SIDES = { ForgeDirection.WEST, ForgeDirection.EAST };

    private boolean generated;

    public BuiltinModel(JSONModel og) {
        super(og);

        if (og instanceof BuiltinModel model) {
            this.generated = model.generated;
        }
    }

    public boolean isGenerated() {
        return generated;
    }

    // ---------------------------------------------------------------------
    // Parent resolution
    // ---------------------------------------------------------------------

    @Override
    public JSONModel resolveParents(Function<ModelLoc, JSONModel> modelLoader) {
        if (parentId == null || parent != null) {
            return this;
        }

        // builtin/generated is a special model, not a JSON resource.
        if (isBuiltinGenerated(parentId)) {
            generated = true;
            return this;
        }

        this.parent = modelLoader.apply(parentId)
            .resolveParents(modelLoader);

        if (parent instanceof MissingModel) {
            return parent;
        }

        // Propagate generated state.
        if (!(parent instanceof BuiltinModel parentModel)) {
            throw new IllegalStateException(
                "Expected BuiltinModel parent, got: " + parent.getClass()
                    .getName());
        }

        // Propagate generated state.
        generated = parentModel.generated;

        // Inherit elements.
        if (this.elements.isEmpty()) {
            this.elements = parentModel.elements;
        }

        // Inherit render type.
        if (this.renderType == null) {
            this.renderType = parentModel.renderType;
        }

        // Inherit textures, prioritizing child mappings.
        for (Map.Entry<String, String> entry : parentModel.textures.entrySet()) {
            this.textures.putIfAbsent(entry.getKey(), entry.getValue());
        }

        // Flatten texture variables.
        boolean flat = false;
        final Map<String, String> tmp = new HashMap<>();

        while (!flat) {
            flat = true;
            tmp.clear();

            for (Map.Entry<String, String> entry : this.textures.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();

                if (this.textures.containsKey(value)) {
                    if (!key.equals(value)) {
                        tmp.put(key, this.textures.get(value));
                    } else {
                        tmp.put(key, "");
                    }

                    flat = false;
                } else {
                    tmp.put(key, value);
                }
            }

            this.textures.putAll(tmp);
        }

        // Inherit display settings.
        if (parentModel.display != null) {
            for (Map.Entry<Position, ModelDisplay> entry : parentModel.display.entrySet()) {
                this.display.putIfAbsent(entry.getKey(), entry.getValue());
            }
        }

        return this;
    }

    private boolean isBuiltinGenerated(ModelLoc id) {
        return "minecraft".equals(id.owner()) && "builtin/generated".equals(id.path());
    }

    // ---------------------------------------------------------------------
    // Baking
    // ---------------------------------------------------------------------

    @Override
    public BakedModel bake(BakeData data) {
        if (!generated) {
            return super.bake(data);
        }

        Matrix4f rotation = new Matrix4f(data.getAffineMatrix());

        return bakedCache.computeIfAbsent(rotation, key -> bakeGenerated(key));
    }

    private BakedModel bakeGenerated(Matrix4fc rotation) {

        Map<ModelQuadFacing, ArrayList<ModelQuadView>> sidedQuadStore = new HashMap<>();

        ArrayList<ModelQuadView> quads = new ArrayList<>();
        sidedQuadStore.put(UNASSIGNED, quads);

        for (int layer = 0;; layer++) {
            String textureName = getLayerTexture(layer);

            if (textureName == null) {
                break;
            }

            if (textureName.startsWith("#")) {
                textureName = "minecraft:missing";
            }

            var atlas = Minecraft.getMinecraft()
                .getTextureMapBlocks();
            TextureAtlasSprite sprite = atlas.getAtlasSprite(textureName);

            bakeSprite(textureName, sprite, layer, rotation, quads);
        }

        return new PileOfQuads(sidedQuadStore, this.display, null);
    }

    private String getLayerTexture(int layer) {
        String texture = textures.get("#layer" + layer);

        if (texture == null) {
            texture = textures.get("layer" + layer);
        }

        return texture;
    }

    // ---------------------------------------------------------------------
    // Horizontal side quads
    // ---------------------------------------------------------------------

    private void bakeHorizontalSides(TextureAtlasSprite sprite, FaceData faceData, int tint, Matrix4fc rotation,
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

                        buildSideQuad(sprite, side, tint, start, v + offset, end - start, rotation, quads);
                    }
                } else {
                    int start = -1;

                    for (int u = 0; u <= width; u++) {
                        boolean face = u < width && faceData.get(side, u, v);

                        if (face && start < 0) {
                            start = u;
                        } else if (!face && start >= 0) {
                            int offset = side == ForgeDirection.DOWN ? 1 : 0;

                            buildSideQuad(sprite, side, tint, start, v + offset, u - start, rotation, quads);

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

    private void bakeVerticalSides(TextureAtlasSprite sprite, FaceData faceData, int tint, Matrix4fc rotation,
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

                        buildSideQuad(sprite, side, tint, u + offset, start, end - start, rotation, quads);
                    }
                } else {
                    int start = -1;

                    for (int v = 0; v <= height; v++) {
                        boolean face = v < height && faceData.get(side, u, v);

                        if (face && start < 0) {
                            start = v;
                        } else if (!face && start >= 0) {
                            int offset = side == ForgeDirection.EAST ? 1 : 0;

                            buildSideQuad(sprite, side, tint, u + offset, start, v - start, rotation, quads);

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

    private void buildSideQuad(TextureAtlasSprite sprite, ForgeDirection side, int tint, int u, int v, int size,
        Matrix4fc rotation, ArrayList<ModelQuadView> quads) {
        final float eps = SIDE_EPSILON;

        int width = sprite.getIconWidth();
        int height = sprite.getIconHeight();

        float x0 = (float) u / width;
        float y0 = (float) v / height;

        float x1 = x0;
        float y1 = y0;

        float z0 = FRONT_Z;
        float z1 = BACK_Z;

        switch (side) {
            case WEST:
                z0 = BACK_Z;
                z1 = FRONT_Z;
                // Fall through
            case EAST:
                y1 = (float) (v + size) / height;
                break;

            case DOWN:
                z0 = BACK_Z;
                z1 = FRONT_Z;
                // Fall through
            case UP:
                x1 = (float) (u + size) / width;
                break;

            default:
                throw new IllegalArgumentException("Unsupported side: " + side);
        }

        float dx = side.offsetX * eps / width;
        float dy = side.offsetY * eps / height;

        float u0 = 16f * (x0 - dx);
        float u1 = 16f * (x1 - dx);

        float v0 = 16f * (1f - y0 - dy);
        float v1 = 16f * (1f - y1 - dy);

        float[] positions = { x0, y0, z0, x1, y1, z0, x1, y1, z1, x0, y0, z1 };

        float[] uv = { u0, v0, u1, v1, u1, v1, u0, v0 };

        addGeneratedQuad(sprite, remap(side), tint, positions, uv, rotation, quads);
    }

    private static ForgeDirection remap(ForgeDirection side) {
        return switch (side) {
            case UP -> ForgeDirection.DOWN;
            case DOWN -> ForgeDirection.UP;
            default -> side;
        };
    }

    private void buildFrontBack(TextureAtlasSprite sprite, int tint, Matrix4fc rotation,
        ArrayList<ModelQuadView> quads) {
        // Front: NORTH.
        addGeneratedQuad(
            sprite,
            ForgeDirection.NORTH,
            tint,
            new float[] { 0, 0, FRONT_Z, 0, 1, FRONT_Z, 1, 1, FRONT_Z, 1, 0, FRONT_Z },
            new float[] { 0, 16, 0, 0, 16, 0, 16, 16 },
            rotation,
            quads);

        // Back: SOUTH.
        addGeneratedQuad(
            sprite,
            ForgeDirection.SOUTH,
            tint,
            new float[] { 0, 0, BACK_Z, 1, 0, BACK_Z, 1, 1, BACK_Z, 0, 1, BACK_Z },
            new float[] { 0, 16, 16, 16, 16, 0, 0, 0 },
            rotation,
            quads);
    }

    private void addGeneratedQuad(TextureAtlasSprite sprite, ForgeDirection direction, int tint, float[] positions,
        float[] uv, Matrix4fc rotation, ArrayList<ModelQuadView> quads) {
        ModelQuad quad = new ModelQuad();

        quad.setSprite(sprite);
        quad.setColorIndex(tint);
        quad.setHasAmbientOcclusion(this.useAO);
        quad.setDirectionalShading(true);

        if ("translucent".equals(this.renderType) || "minecraft:translucent".equals(this.renderType)) {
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
        if (rotation.equals(new Matrix4f(), 1.0e-6f)) {
            return;
        }

        Vector4f transformed = rotation
            .transform(new Vector4f(vertex.x() - 0.5f, vertex.y() - 0.5f, vertex.z() - 0.5f, 1.0f));

        vertex.set(transformed.x() + 0.5f, transformed.y() + 0.5f, transformed.z() + 0.5f);
    }

    private void bakeSprite(String textureName, TextureAtlasSprite sprite, int tint, Matrix4fc rotation,
        ArrayList<ModelQuadView> quads) {
        SpriteAnalysis analysis = SpriteAlphaHelpers.analyze(textureName, sprite);

        FaceData faceData = analysis.getFaceData();
        boolean translucent = analysis.isTranslucent();

        bakeHorizontalSides(sprite, faceData, tint, rotation, quads, translucent);

        bakeVerticalSides(sprite, faceData, tint, rotation, quads, translucent);

        buildFrontBack(sprite, tint, rotation, quads);
    }
}
