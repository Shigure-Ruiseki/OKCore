package ruiseki.okcore.client.model.dynamic;

import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.fromForgeDir;

import java.awt.Color;
import java.util.List;

import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import org.joml.Vector3d;

import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuad;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadView;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadViewMutable;

public abstract class DynamicBaseModel implements BakedModel {

    // Rotation UV coordinates
    protected static final float[][] ROTATION_UV = { { 1, 0 }, { 1, 1 }, { 0, 1 }, { 0, 0 } };

    // A rotation offset fix for all sides
    protected static final int[] ROTATION_FIX = { 2, 0, 2, 0, 1, 3 };

    // u1, v1; u2, v2
    protected static final float[][] UVS = { { 0, 0 }, { 1, 1 } };

    protected static Vector3d rotate(Vector3d vec, ForgeDirection side) {
        return switch (side) {
            case DOWN -> new Vector3d(vec.x, -vec.y, -vec.z);
            case UP -> new Vector3d(vec.x, vec.y, vec.z);
            case NORTH -> new Vector3d(vec.x, vec.z, -vec.y);
            case SOUTH -> new Vector3d(vec.x, -vec.z, vec.y);
            case WEST -> new Vector3d(-vec.y, vec.x, vec.z);
            case EAST -> new Vector3d(vec.y, -vec.x, vec.z);
            default -> new Vector3d(vec);
        };
    }

    protected static Vector3d revRotate(Vector3d vec, ForgeDirection side) {
        return switch (side) {
            case DOWN -> new Vector3d(vec.x, -vec.y, -vec.z);
            case UP -> new Vector3d(vec.x, vec.y, vec.z);
            case NORTH -> new Vector3d(vec.x, -vec.z, vec.y);
            case SOUTH -> new Vector3d(vec.x, vec.z, -vec.y);
            case WEST -> new Vector3d(vec.y, -vec.x, vec.z);
            case EAST -> new Vector3d(-vec.y, vec.x, vec.z);
            default -> new Vector3d(vec);
        };
    }

    protected static int[] vertexToInts(float x, float y, float z, int color, IIcon texture, float u, float v) {
        return new int[] { Float.floatToRawIntBits(x), Float.floatToRawIntBits(y), Float.floatToRawIntBits(z), color,
            Float.floatToRawIntBits(texture.getInterpolatedU(u)), Float.floatToRawIntBits(texture.getInterpolatedV(v)),
            0 };
    }

    /**
     * Make vertex UV and color data.
     */
    protected static void vertexToQuad(ModelQuadViewMutable quad, int index, Vector3d pos, IIcon icon, float u, float v,
        int color) {
        float minU = icon.getMinU();
        float minV = icon.getMinV();
        float dU = icon.getMaxU() - minU;
        float dV = icon.getMaxV() - minV;

        quad.setX(index, (float) pos.x);
        quad.setY(index, (float) pos.y);
        quad.setZ(index, (float) pos.z);

        quad.setTexU(index, minU + u * dU);
        quad.setTexV(index, minV + v * dV);

        quad.setColor(index, color);
    }

    /**
     * Add a given quad to a list of quads.
     */
    protected static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, ForgeDirection side) {
        addBakedQuad(quads, x1, x2, z1, z2, y, texture, side, 0);
    }

    /**
     * Add a given colored quad to a list of quads.
     */
    protected static void addColoredBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, Color shadeColor, ForgeDirection side) {
        addColoredBakedQuad(quads, x1, x2, z1, z2, y, texture, shadeColor.getRGB(), side);
    }

    /**
     * Add a given colored quad to a list of quads.
     */
    protected static void addColoredBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, int shadeColor, ForgeDirection side) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, 0, ROTATION_UV, shadeColor);
    }

    /**
     * Add a given quad with custom rotation.
     */
    protected static void addBakedQuadRotated(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, ForgeDirection side, int rotation) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, rotation, ROTATION_UV);
    }

    /**
     * Add a given quad with custom UV coordinates.
     */
    protected static void addBakedQuadRotated(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, ForgeDirection side, int rotation, float[][] uvs) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, rotation, uvs, -1);
    }

    /**
     * Add a given colored quad with custom UV coordinates.
     */
    protected static void addBakedQuadRotated(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, ForgeDirection side, int rotation, float[][] uvs, int color) {
        Vector3d pivot = new Vector3d(0.5, 0.5, 0.5);

        Vector3d[] vertices = { new Vector3d(x1, y, z1), new Vector3d(x1, y, z2), new Vector3d(x2, y, z2),
            new Vector3d(x2, y, z1) };

        ModelQuad quad = new ModelQuad();

        for (int i = 0; i < 4; i++) {
            Vector3d pos = rotate(new Vector3d(vertices[i]).sub(pivot), side).add(pivot);

            int uvIndex = (i + rotation) & 3;

            vertexToQuad(quad, i, pos, texture, uvs[uvIndex][0], uvs[uvIndex][1], color);
        }

        quad.setSprite(texture);
        quad.setLightFace(fromForgeDir(side));
        quad.setHasAmbientOcclusion(true);
        quad.setDirectionalShading(true);
        quad.setColorIndex(-1);

        quads.add(quad);
    }

    /**
     * Add a default quad with custom rotation.
     */
    protected static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, ForgeDirection side, int rotation) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, rotation, ROTATION_UV);
    }

    /**
     * Add a default quad with optional color.
     */
    protected static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, ForgeDirection side, int rotation, int color) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, rotation, ROTATION_UV, color);
    }
}
