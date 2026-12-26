
package ruiseki.okcore.client.renderer.block.model.dynamic;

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

import ruiseki.okcore.helper.Helpers;

public abstract class DynamicBaseModel implements BakedModel {

    // Default texture coordinates.
    protected static final float[][] ROTATION_UV = { { 1, 0 }, { 1, 1 }, { 0, 1 }, { 0, 0 } };

    // Rotation offset for each ForgeDirection ordinal.
    protected static final int[] ROTATION_FIX = { 2, 0, 2, 0, 1, 3 };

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
        quad.setX(index, (float) pos.x);
        quad.setY(index, (float) pos.y);
        quad.setZ(index, (float) pos.z);
        quad.setTexU(index, icon.getInterpolatedU(u));
        quad.setTexV(index, icon.getInterpolatedV(v));
        quad.setColor(index, color);
    }

    protected static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, ForgeDirection side) {
        addBakedQuad(quads, x1, x2, z1, z2, y, texture, -1, side);
    }

    protected static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, int shadeColor, ForgeDirection side) {
        addBakedQuad(quads, x1, x2, z1, z2, y, texture, shadeColor, side, false);
    }

    protected static void addColoredBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, Color shadeColor, ForgeDirection side) {
        int color = Helpers
            .RGBAToInt(shadeColor.getBlue(), shadeColor.getGreen(), shadeColor.getRed(), shadeColor.getAlpha());
        addColoredBakedQuad(quads, x1, x2, z1, z2, y, texture, color, side);
    }

    protected static void addColoredBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, int shadeColor, ForgeDirection side) {
        addBakedQuad(quads, x1, x2, z1, z2, y, texture, shadeColor, side, true);
    }

    private static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, int shadeColor, ForgeDirection side, boolean isColored) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, 0, isColored, shadeColor);
    }

    /**
     * Add a rotated quad using the default full-texture UV mapping.
     */
    protected static void addBakedQuadRotated(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, ForgeDirection side, int rotation) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, rotation, false, -1);
    }

    /**
     * Add a rotated quad using automatic UV mapping.
     */
    protected static void addBakedQuadRotated(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, ForgeDirection side, int rotation, boolean isColored, int shadeColor) {
        Vector3d[] vertices = { new Vector3d(x1, y, z1), new Vector3d(x1, y, z2), new Vector3d(x2, y, z2),
            new Vector3d(x2, y, z1) };
        // UV follows geometry dimensions.
        float[][] uvs = { { x1, z1 }, { x1, z2 }, { x2, z2 }, { x2, z1 } };
        ModelQuad quad = new ModelQuad();
        int color = isColored ? shadeColor : -1;
        int rotationOffset = ROTATION_FIX[side.ordinal()];
        for (int i = 0; i < 4; i++) {
            Vector3d pos = rotate(new Vector3d(vertices[i]).sub(0.5, 0.5, 0.5), side).add(0.5, 0.5, 0.5);
            int uvIndex = Math.floorMod(i + rotation + rotationOffset, 4);
            vertexToQuad(quad, i, pos, texture, uvs[uvIndex][0] * 16F, uvs[uvIndex][1] * 16F, color);
        }

        quad.setSprite(texture);
        quad.setLightFace(fromForgeDir(side));
        quad.setHasAmbientOcclusion(true);
        quad.setDirectionalShading(true);
        quad.setColorIndex(-1);

        quads.add(quad);
    }
}
