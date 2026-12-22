
package ruiseki.okcore.helper;

import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.POS_Y;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.UNASSIGNED;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.fromForgeDir;
import static com.gtnewhorizon.gtnhlib.util.DirectionUtil.rotateFacing;
import static net.minecraftforge.client.IItemRenderer.ItemRenderType.ENTITY;
import static net.minecraftforge.client.IItemRenderer.ItemRenderType.INVENTORY;
import static net.minecraftforge.client.IItemRenderer.ItemRendererHelper.BLOCK_3D;
import static net.minecraftforge.client.IItemRenderer.ItemRendererHelper.ENTITY_BOBBING;
import static net.minecraftforge.client.IItemRenderer.ItemRendererHelper.ENTITY_ROTATION;
import static net.minecraftforge.client.IItemRenderer.ItemRendererHelper.INVENTORY_BLOCK;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.logging.log4j.Level;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.JSONModel;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuad;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadViewMutable;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

import ruiseki.okcore.OKCore;
import ruiseki.okcore.client.renderer.GlStateManager;

public class ModelHelpers {

    public static final float RESCALE_22_5 = 1.0F / (float) Math.cos((float) (Math.PI / 8)) - 1.0F;

    public static final float RESCALE_45 = 1.0F / (float) Math.cos((float) (Math.PI / 4)) - 1.0F;

    public static final Map<ForgeDirection, Matrix4f> UV_TRANSFORM_LOCAL_TO_GLOBAL = new EnumMap<>(
        ForgeDirection.class);

    public static final Map<ForgeDirection, Matrix4f> UV_TRANSFORM_GLOBAL_TO_LOCAL = new EnumMap<>(
        ForgeDirection.class);

    static {
        UV_TRANSFORM_LOCAL_TO_GLOBAL.put(ForgeDirection.SOUTH, new Matrix4f());
        UV_TRANSFORM_LOCAL_TO_GLOBAL.put(ForgeDirection.EAST, new Matrix4f().rotateY((float) (Math.PI / 2.0)));
        UV_TRANSFORM_LOCAL_TO_GLOBAL.put(ForgeDirection.WEST, new Matrix4f().rotateY((float) (-Math.PI / 2.0)));
        UV_TRANSFORM_LOCAL_TO_GLOBAL.put(ForgeDirection.NORTH, new Matrix4f().rotateY((float) Math.PI));
        UV_TRANSFORM_LOCAL_TO_GLOBAL.put(ForgeDirection.UP, new Matrix4f().rotateX((float) (-Math.PI / 2.0)));
        UV_TRANSFORM_LOCAL_TO_GLOBAL.put(ForgeDirection.DOWN, new Matrix4f().rotateX((float) (Math.PI / 2.0)));

        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            UV_TRANSFORM_GLOBAL_TO_LOCAL
                .put(direction, new Matrix4f(UV_TRANSFORM_LOCAL_TO_GLOBAL.get(direction)).invert());
        }
    }

    private ModelHelpers() {}

    /**
     * Creates a JSON-style baked quad.
     *
     * @param from             element minimum position, normalized to 0..1
     * @param to               element maximum position, normalized to 0..1
     * @param face             JSON model face
     * @param sprite           resolved texture sprite
     * @param modelRotation    whole-model transformation matrix
     * @param elementRotation  element rotation, nullable
     * @param uvLocked         whether UV lock is enabled
     * @param shade            directional shading flag
     * @param ambientOcclusion ambient occlusion flag
     */
    public static ModelQuad makeBakedQuad(Vector3f from, Vector3f to, ModelDeserializer.ModelElement.Face face,
        IIcon sprite, Matrix4fc modelRotation, ModelDeserializer.ModelElement.Rotation elementRotation,
        boolean uvLocked, boolean shade, boolean ambientOcclusion) {
        if (uvLocked && modelRotation == null) {
            throw new IllegalArgumentException("modelRotation cannot be null when uvLocked is true");
        }

        ForgeDirection facing = face.name();

        JSONModel.BakedUV bakedUV = face.bakedUV();

        // Resolve default UV when the face does not specify UV coordinates.
        if (bakedUV.uv() == null) {
            bakedUV = calculateDefaultUV(from, to, facing, bakedUV.rotation());
        }

        // Recompute UV coordinates using the whole-model rotation.
        if (uvLocked) {
            bakedUV = recomputeUVs(bakedUV, facing, modelRotation);
        }

        ModelQuad quad = new ModelQuad();

        quad.setSprite(sprite);
        quad.setColorIndex(face.tintIndex());
        quad.setDirectionalShading(shade);
        quad.setHasAmbientOcclusion(ambientOcclusion);

        // Bake vertices.
        for (int i = 0; i < 4; i++) {
            Vector3f vertex = mapSideToVertex(from, to, i, facing);

            applyElementRotation(vertex, elementRotation);

            if (modelRotation != null) {
                applyModelRotation(vertex, modelRotation);
            }

            fillVertex(quad, i, vertex, sprite, bakedUV);
        }

        // Match JSONModel's lighting-face behavior.
        ModelQuadFacing lightFace = fromForgeDir(facing);

        if (modelRotation != null) {
            lightFace = rotateFacing(lightFace, modelRotation);
        }

        quad.setLightFace(lightFace == UNASSIGNED ? POS_Y : lightFace);

        return quad;
    }

    public static void fillVertex(ModelQuadViewMutable quad, int index, Vector3f position, IIcon sprite,
        JSONModel.BakedUV uv) {
        quad.setX(index, position.x);
        quad.setY(index, position.y);
        quad.setZ(index, position.z);

        quad.setColor(index, -1);

        quad.setTexU(index, sprite.getInterpolatedU(uv.getU(index)));
        quad.setTexV(index, sprite.getInterpolatedV(uv.getV(index)));
    }

    public static JSONModel.BakedUV calculateDefaultUV(Vector3f from, Vector3f to, ForgeDirection face, int rotation) {
        Vector4f uv = switch (face) {
            case DOWN -> new Vector4f(from.x * 16.0F, 16.0F - to.z * 16.0F, to.x * 16.0F, 16.0F - from.z * 16.0F);

            case UP -> new Vector4f(from.x * 16.0F, from.z * 16.0F, to.x * 16.0F, to.z * 16.0F);

            case NORTH -> new Vector4f(
                16.0F - to.x * 16.0F,
                16.0F - to.y * 16.0F,
                16.0F - from.x * 16.0F,
                16.0F - from.y * 16.0F);

            case SOUTH -> new Vector4f(from.x * 16.0F, 16.0F - to.y * 16.0F, to.x * 16.0F, 16.0F - from.y * 16.0F);

            case WEST -> new Vector4f(from.z * 16.0F, 16.0F - to.y * 16.0F, to.z * 16.0F, 16.0F - from.y * 16.0F);

            case EAST -> new Vector4f(
                16.0F - to.z * 16.0F,
                16.0F - to.y * 16.0F,
                16.0F - from.z * 16.0F,
                16.0F - from.y * 16.0F);

            default -> throw new IllegalArgumentException("Unsupported face: " + face);
        };

        return new JSONModel.BakedUV(uv, rotation);
    }

    public static JSONModel.BakedUV recomputeUVs(JSONModel.BakedUV bakedUV, ForgeDirection face,
        Matrix4fc modelRotation) {
        Matrix4f uvLockTransform = getUVLockTransform(modelRotation, face);

        float minU = bakedUV.getU(bakedUV.getReverseIndex(0));
        float minV = bakedUV.getV(bakedUV.getReverseIndex(0));

        Vector4f transformedFirstUV = uvLockTransform.transform(new Vector4f(minU / 16.0F, minV / 16.0F, 0.0F, 1.0F));

        float transformedMinU = 16.0F * transformedFirstUV.x;
        float transformedMinV = 16.0F * transformedFirstUV.y;

        float maxU = bakedUV.getU(bakedUV.getReverseIndex(2));
        float maxV = bakedUV.getV(bakedUV.getReverseIndex(2));

        Vector4f transformedSecondUV = uvLockTransform.transform(new Vector4f(maxU / 16.0F, maxV / 16.0F, 0.0F, 1.0F));

        float transformedMaxU = 16.0F * transformedSecondUV.x;
        float transformedMaxV = 16.0F * transformedSecondUV.y;

        float u0;
        float u1;

        if (Math.signum(maxU - minU) == Math.signum(transformedMaxU - transformedMinU)) {
            u0 = transformedMinU;
            u1 = transformedMaxU;
        } else {
            u0 = transformedMaxU;
            u1 = transformedMinU;
        }

        float v0;
        float v1;

        if (Math.signum(maxV - minV) == Math.signum(transformedMaxV - transformedMinV)) {
            v0 = transformedMinV;
            v1 = transformedMaxV;
        } else {
            v0 = transformedMaxV;
            v1 = transformedMinV;
        }

        float rotationRadians = (float) Math.toRadians(bakedUV.rotation());

        Matrix3f rotationMatrix = new Matrix3f(uvLockTransform);

        Vector3f transformedRotation = rotationMatrix
            .transform(new Vector3f(MathHelper.cos(rotationRadians), MathHelper.sin(rotationRadians), 0.0F));

        int rotation = Math.floorMod(
            -((int) Math.round(Math.toDegrees(Math.atan2(transformedRotation.y, transformedRotation.x)) / 90.0)) * 90,
            360);

        return new JSONModel.BakedUV(new Vector4f(u0, v0, u1, v1), rotation);
    }

    public static Matrix4f getUVLockTransform(Matrix4fc modelRotation, ForgeDirection face) {
        ForgeDirection rotatedFace = rotate(modelRotation, face);

        Matrix4f inverse = inverseOrIdentity(modelRotation);

        Matrix4f result = new Matrix4f(UV_TRANSFORM_GLOBAL_TO_LOCAL.get(face));

        result.mul(inverse);
        result.mul(UV_TRANSFORM_LOCAL_TO_GLOBAL.get(rotatedFace));

        return blockCenterToCorner(result);
    }

    public static Matrix4f inverseOrIdentity(Matrix4fc matrix) {
        if (Math.abs(matrix.determinant()) < 1.0e-6F) {
            OKCore.okLog(
                Level.ERROR,
                "Failed to invert the UV transformation! Likely something wrong with scaling values.");
            return new Matrix4f();
        }

        return new Matrix4f(matrix).invert();
    }

    public static Matrix4f blockCenterToCorner(Matrix4f transform) {
        Matrix4f matrix = new Matrix4f().translation(0.5F, 0.5F, 0.5F);

        matrix.mul(transform);
        matrix.translate(-0.5F, -0.5F, -0.5F);

        return matrix;
    }

    public static ForgeDirection rotate(Matrix4fc matrix, ForgeDirection direction) {
        Vector3f normal = new Vector3f(direction.offsetX, direction.offsetY, direction.offsetZ);

        Vector4f transformed = matrix.transform(new Vector4f(normal.x, normal.y, normal.z, 0.0F));

        return getApproximateNearest(transformed.x, transformed.y, transformed.z);
    }

    public static ForgeDirection getApproximateNearest(float x, float y, float z) {
        ForgeDirection closest = ForgeDirection.NORTH;
        float best = -Float.MAX_VALUE;

        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            float dot = x * direction.offsetX + y * direction.offsetY + z * direction.offsetZ;

            if (dot > best) {
                best = dot;
                closest = direction;
            }
        }

        return closest;
    }

    public static Vector3f mapSideToVertex(Vector3f from, Vector3f to, int index, ForgeDirection side) {
        return switch (side) {
            case DOWN -> switch (index) {
                    case 0 -> new Vector3f(from.x, from.y, to.z);
                    case 1 -> new Vector3f(from.x, from.y, from.z);
                    case 2 -> new Vector3f(to.x, from.y, from.z);
                    case 3 -> new Vector3f(to.x, from.y, to.z);
                    default -> throw new IndexOutOfBoundsException(index);
                };

            case UP -> switch (index) {
                    case 0 -> new Vector3f(from.x, to.y, from.z);
                    case 1 -> new Vector3f(from.x, to.y, to.z);
                    case 2 -> new Vector3f(to.x, to.y, to.z);
                    case 3 -> new Vector3f(to.x, to.y, from.z);
                    default -> throw new IndexOutOfBoundsException(index);
                };

            case NORTH -> switch (index) {
                    case 0 -> new Vector3f(to.x, to.y, from.z);
                    case 1 -> new Vector3f(to.x, from.y, from.z);
                    case 2 -> new Vector3f(from.x, from.y, from.z);
                    case 3 -> new Vector3f(from.x, to.y, from.z);
                    default -> throw new IndexOutOfBoundsException(index);
                };

            case SOUTH -> switch (index) {
                    case 0 -> new Vector3f(from.x, to.y, to.z);
                    case 1 -> new Vector3f(from.x, from.y, to.z);
                    case 2 -> new Vector3f(to.x, from.y, to.z);
                    case 3 -> new Vector3f(to.x, to.y, to.z);
                    default -> throw new IndexOutOfBoundsException(index);
                };

            case WEST -> switch (index) {
                    case 0 -> new Vector3f(from.x, to.y, from.z);
                    case 1 -> new Vector3f(from.x, from.y, from.z);
                    case 2 -> new Vector3f(from.x, from.y, to.z);
                    case 3 -> new Vector3f(from.x, to.y, to.z);
                    default -> throw new IndexOutOfBoundsException(index);
                };

            case EAST -> switch (index) {
                    case 0 -> new Vector3f(to.x, to.y, to.z);
                    case 1 -> new Vector3f(to.x, from.y, to.z);
                    case 2 -> new Vector3f(to.x, from.y, from.z);
                    case 3 -> new Vector3f(to.x, to.y, from.z);
                    default -> throw new IndexOutOfBoundsException(index);
                };

            default -> throw new IllegalArgumentException("Unsupported face: " + side);
        };
    }

    public static void applyElementRotation(Vector3f vertex, ModelDeserializer.ModelElement.Rotation rotation) {
        if (rotation == null) {
            return;
        }

        Vector3f axis;

        Vector3f rescale = switch (rotation.axis()) {
            case X -> {
                axis = new Vector3f(1.0F, 0.0F, 0.0F);
                yield new Vector3f(0.0F, 1.0F, 1.0F);
            }
            case Y -> {
                axis = new Vector3f(0.0F, 1.0F, 0.0F);
                yield new Vector3f(1.0F, 0.0F, 1.0F);
            }
            case Z -> {
                axis = new Vector3f(0.0F, 0.0F, 1.0F);
                yield new Vector3f(1.0F, 1.0F, 0.0F);
            }
            default -> throw new IllegalArgumentException("There are only 3 axes");
        };

        Quaternionf quaternion = new Quaternionf().rotationAxis(rotation.angle(), axis);

        if (rotation.rescale()) {
            if (Math.abs(rotation.angle()) == (float) Math.toRadians(22.5)) {
                rescale.mul(RESCALE_22_5);
            } else {
                rescale.mul(RESCALE_45);
            }

            rescale.add(1.0F, 1.0F, 1.0F);
        } else {
            rescale.set(1.0F, 1.0F, 1.0F);
        }

        transformVertex(vertex, rotation.origin(), new Matrix4f().rotation(quaternion), rescale);
    }

    public static void applyModelRotation(Vector3f vertex, Matrix4fc rotation) {
        if (!rotation.equals(new Matrix4f(), 1.0e-6f)) {
            transformVertex(vertex, new Vector3f(0.5F, 0.5F, 0.5F), rotation, new Vector3f(1.0F, 1.0F, 1.0F));
        }
    }

    public static void transformVertex(Vector3f vertex, Vector3f origin, Matrix4fc rotation, Vector3f scale) {
        Vector4f transformed = rotation
            .transform(new Vector4f(vertex.x - origin.x, vertex.y - origin.y, vertex.z - origin.z, 1.0F));

        transformed.mul(new Vector4f(scale, 1.0F));

        vertex.set(transformed.x + origin.x, transformed.y + origin.y, transformed.z + origin.z);
    }

    public static void renderInventory(IItemRenderer renderer, @NotNull ItemStack stack, float x, float y, float zLevel,
        boolean inColor, RenderBlocks renderBlocks) {

        boolean inventoryBlock = renderer.shouldUseRenderHelper(INVENTORY, stack, INVENTORY_BLOCK);

        boolean previousTint = renderBlocks.useInventoryTint;
        boolean previousLighting = GL11.glIsEnabled(GL11.GL_LIGHTING);

        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y, -3.0F + zLevel);
            GL11.glScalef(16f, 16f, 16f);
            GL11.glScalef(1.0F, 1.0F, -1F);

            if (inColor) {
                int color = ItemHelpers.getItem(stack)
                    .getColorFromItemStack(stack, 0);
                float r = (float) (color >> 16 & 0xff) / 255F;
                float g = (float) (color >> 8 & 0xff) / 255F;
                float b = (float) (color & 0xff) / 255F;
                GL11.glColor4f(r, g, b, 1.0F);
            }

            GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            GL11.glRotatef(-180f, 1.0f, 0.0f, 0.0f);
            GL11.glTranslatef(-0.5F, -0.5F, -0.5F);

            if (inventoryBlock) {
                // 3D model transform
                renderBlocks.useInventoryTint = inColor;
            } else {
                // 2D GUI rendering
                GL11.glDisable(GL11.GL_LIGHTING);
            }

            renderer.renderItem(INVENTORY, stack, renderBlocks);
        } finally {
            renderBlocks.useInventoryTint = previousTint;

            if (previousLighting) {
                GL11.glEnable(GL11.GL_LIGHTING);
            } else {
                GL11.glDisable(GL11.GL_LIGHTING);
            }

            GL11.glPopMatrix();
        }
    }

    public static void renderEntity(IItemRenderer renderer, @NotNull ItemStack stack, EntityItem entity, float bobing,
        float rotation, Random random, RenderBlocks renderBlocks, int count) {
        if (renderer.shouldUseRenderHelper(ENTITY, stack, ENTITY_ROTATION)) {
            GL11.glRotatef(rotation, 0.0F, 1.0F, 0.0F);
        }
        if (!renderer.shouldUseRenderHelper(ENTITY, stack, ENTITY_BOBBING)) {
            GL11.glTranslatef(0.0F, -bobing, 0.0F);
        }

        boolean is3D = renderer.shouldUseRenderHelper(ENTITY, stack, BLOCK_3D);
        Block block = Block.getBlockFromItem(ItemHelpers.getItem(stack));
        if (is3D || (block != null && RenderBlocks.renderItemIn3d(block.getRenderType()))) {
            boolean blend = block != null && block.getRenderBlockPass() > 0;

            if (RenderItem.renderInFrame) {
                GL11.glScalef(1.25F, 1.25F, 1.25F);
                GL11.glTranslatef(0F, -0.05F, 0F);
                GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
            }

            if (blend) {
                GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
                GL11.glEnable(GL11.GL_BLEND);
                GL14.glBlendFuncSeparate(770, 771, 1, 0);
            }

            for (int j = 0; j < count; j++) {
                GL11.glPushMatrix();
                if (j > 0) {
                    GL11.glTranslatef(
                        ((random.nextFloat() * 2.0F - 1.0F) * 0.2F),
                        ((random.nextFloat() * 2.0F - 1.0F) * 0.2F),
                        ((random.nextFloat() * 2.0F - 1.0F) * 0.2F));
                }

                GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
                renderer.renderItem(ENTITY, stack, renderBlocks, entity);
                GL11.glPopMatrix();
            }

            if (blend) {
                GL11.glDisable(GL11.GL_BLEND);
            }
        } else {
            GL11.glPushMatrix();
            GL11.glTranslatef(-0.5f, -0.5f, -0.5f);
            renderer.renderItem(ENTITY, stack, renderBlocks, entity);
            GL11.glPopMatrix();
        }
    }

    public static void renderEquipped(IItemRenderer renderer, ItemStack stack, RenderBlocks renderBlocks,
        EntityLivingBase entity) {
        GL11.glPushMatrix();

        try {
            if (renderer.shouldUseRenderHelper(
                IItemRenderer.ItemRenderType.EQUIPPED,
                stack,
                IItemRenderer.ItemRendererHelper.EQUIPPED_BLOCK)) {
                // Block transform
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                GL11.glRotatef(135F, 0F, 1F, 0F);
                GL11.glRotatef(-70F, 0F, 0F, 1F);
                GL11.glRotatef(-90F, 0F, 1F, 0F);
                GL11.glTranslatef(-0.5F, -0.5F, -0.5F);

                GL11.glTranslatef(-0.8F, -1.1F, -1.5F);
                GL11.glScaled(1F / 0.375F, 1F / 0.375F, 1F / 0.375F);
            } else {
                // Normal item transform
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                GL11.glRotatef(-120F, 0F, 1F, 0F);
                GL11.glRotatef(10F, 0F, 0F, 1F);
                GL11.glRotatef(-17F, 1F, 0F, 0F);
                GL11.glTranslatef(0.05F, -1F, 0.25F);
                GL11.glTranslatef(-0.5F, -0.5F, -0.5F);

                GL11.glTranslatef(-0.5f, -0.5f, -0.5f);
                GL11.glScaled(1F / 0.375F, 1F / 0.375F, 1F / 0.375F);
            }

            renderer.renderItem(IItemRenderer.ItemRenderType.EQUIPPED, stack, renderBlocks, entity);
        } finally {
            GL11.glPopMatrix();
        }
    }

    public static void renderEquippedFirstPerson(IItemRenderer renderer, ItemStack stack, RenderBlocks renderBlocks,
        EntityLivingBase entity) {
        GL11.glPushMatrix();

        try {
            if (renderer.shouldUseRenderHelper(
                IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON,
                stack,
                IItemRenderer.ItemRendererHelper.EQUIPPED_BLOCK)) {
                // Block transform
                GL11.glTranslatef(0.5f, 0.5f, 0.5f);
                GL11.glRotatef(-90f, 0.0f, 1.0f, 0.0f);
                GL11.glTranslatef(-0.5f, -0.5f, -0.5f);

                GL11.glTranslatef(-1.1f, -0.5f, 1f);
                GL11.glScaled(1f / 0.4f, 1f / 0.4f, 1f / 0.4f);

            } else {

                GL11.glTranslatef(0.5f, 0.5f, 0.5f);
                GL11.glRotatef(-35f, 0.0f, 1.0f, 0.0f);
                GL11.glTranslatef(-0.5f, -0.5f, -0.5f);

                GL11.glTranslatef(-1.75f, -1.25f, -0.9f);
                GL11.glScaled(1f / 0.4f, 1f / 0.4f, 1f / 0.4f);
            }
            renderer.renderItem(IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON, stack, renderBlocks, entity);
        } finally {
            GL11.glPopMatrix();
        }
    }

    public static void renderItem(IItemRenderer renderer, IItemRenderer.ItemRenderType type, ItemStack stack,
        RenderBlocks renderBlocks, EntityLivingBase entity) {
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
            GlStateManager.SourceFactor.SRC_ALPHA,
            GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE,
            GlStateManager.DestFactor.ZERO);
        GlStateManager.pushMatrix();

        GlStateManager.pushMatrix();
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        renderer.renderItem(type, stack, renderBlocks, entity);
        GlStateManager.popMatrix();

        GlStateManager.cullFace(GlStateManager.CullFace.BACK);
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
    }
}
