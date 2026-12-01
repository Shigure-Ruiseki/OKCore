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

import ruiseki.okcore.helper.Helpers;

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
        quad.setX(index, (float) pos.x);
        quad.setY(index, (float) pos.y);
        quad.setZ(index, (float) pos.z);
        quad.setTexU(index, icon.getInterpolatedU(u));
        quad.setTexV(index, icon.getInterpolatedV(v));
        quad.setColor(index, color);
    }

    /**
     * Add a given quad to a list of quads.
     *
     * @param quads   The quads to append to.
     * @param x1      Start X
     * @param x2      End X
     * @param z1      Start Z
     * @param z2      End Z
     * @param y       Y
     * @param texture The base texture
     * @param side    The side to add render quad at.
     */
    protected static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, ForgeDirection side) {
        addBakedQuad(quads, x1, x2, z1, z2, y, texture, -1, side);
    }

    /**
     * Add a given quad to a list of quads.
     *
     * @param quads      The quads to append to.
     * @param x1         Start X
     * @param x2         End X
     * @param z1         Start Z
     * @param z2         End Z
     * @param y          Y
     * @param texture    The base texture
     * @param shadeColor shade color for the texture in BGR format
     * @param side       The side to add render quad at.
     */
    protected static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, int shadeColor, ForgeDirection side) {
        addBakedQuad(quads, x1, x2, z1, z2, y, texture, shadeColor, side, false);
    }

    /**
     * Add a given colored quad to a list of quads.
     *
     * @param quads      The quads to append to.
     * @param x1         Start X
     * @param x2         End X
     * @param z1         Start Z
     * @param z2         End Z
     * @param y          Y
     * @param texture    The base texture
     * @param shadeColor shade color for the texture
     * @param side       The side to add render quad at.
     */
    protected static void addColoredBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, Color shadeColor, ForgeDirection side) {
        int color = Helpers
            .RGBAToInt(shadeColor.getBlue(), shadeColor.getGreen(), shadeColor.getRed(), shadeColor.getAlpha());
        addColoredBakedQuad(quads, x1, x2, z1, z2, y, texture, color, side);
    }

    /**
     * Add a given colored quad to a list of quads.
     *
     * @param quads      The quads to append to.
     * @param x1         Start X
     * @param x2         End X
     * @param z1         Start Z
     * @param z2         End Z
     * @param y          Y
     * @param texture    The base texture
     * @param shadeColor shade color for the texture in BGR format
     * @param side       The side to add render quad at.
     */
    protected static void addColoredBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, int shadeColor, ForgeDirection side) {
        addBakedQuad(quads, x1, x2, z1, z2, y, texture, shadeColor, side, true);
    }

    /**
     * Add a given quad to a list of quads.
     *
     * @param quads      The quads to append to.
     * @param x1         Start X
     * @param x2         End X
     * @param z1         Start Z
     * @param z2         End Z
     * @param y          Y
     * @param texture    The base texture
     * @param shadeColor shade color for the texture in BGR format
     * @param side       The side to add render quad at.
     * @param isColored  When set to true a colored baked quad will be made, otherwise a regular baked quad is used.
     */
    private static void addBakedQuad(List<ModelQuadView> quads, float x1, float x2, float z1, float z2, float y,
        IIcon texture, int shadeColor, ForgeDirection side, boolean isColored) {
        addBakedQuadRotated(
            quads,
            x1,
            x2,
            z1,
            z2,
            y,
            texture,
            side,
            0,
            isColored,
            shadeColor,
            new float[][] { { x1, z1 }, { x1, z2 }, { x2, z2 }, { x2, z1 } });
    }

    /**
     * Add a given rotated quad to a list of quads.
     *
     * @param quads    The quads to append to.
     * @param x1       Start X
     * @param x2       End X
     * @param z1       Start Z
     * @param z2       End Z
     * @param y        Y
     * @param texture  The base texture
     * @param side     The side to add render quad at.
     * @param rotation The rotation index to rotate by.
     */
    protected static void addBakedQuadRotated(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, ForgeDirection side, int rotation) {
        addBakedQuadRotated(quads, x1, x2, z1, z2, y, texture, side, rotation, false, -1, ROTATION_UV);
    }

    /**
     * Add a given colored quad with custom UV coordinates.
     */
    protected static void addBakedQuadRotated(List<ModelQuadView> quads, float x1, float x2, float z1, float z2,
        float y, IIcon texture, ForgeDirection side, int rotation, boolean isColored, int shadeColor, float[][] uvs) {
        Vector3d[] vertices = { rotate(new Vector3d(x1 - .5, y - .5, z1 - .5), side).add(.5, .5, .5),
            rotate(new Vector3d(x1 - .5, y - .5, z2 - .5), side).add(.5, .5, .5),
            rotate(new Vector3d(x2 - .5, y - .5, z2 - .5), side).add(.5, .5, .5),
            rotate(new Vector3d(x2 - .5, y - .5, z1 - .5), side).add(.5, .5, .5) };
        ModelQuad quad = new ModelQuad();
        int color = isColored ? shadeColor : -1;
        for (int i = 0; i < 4; i++) {
            int uvIndex = Math.floorMod(i + rotation, 4);
            vertexToQuad(quad, i, vertices[i], texture, uvs[uvIndex][0] * 16F, uvs[uvIndex][1] * 16F, color);
        }

        quad.setSprite(texture);
        quad.setLightFace(fromForgeDir(side));
        quad.setHasAmbientOcclusion(true);
        quad.setDirectionalShading(true);
        quad.setColorIndex(-1);

        quads.add(quad);
    }

}
