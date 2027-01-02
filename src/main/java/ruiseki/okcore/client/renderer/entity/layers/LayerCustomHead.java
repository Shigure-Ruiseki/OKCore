package ruiseki.okcore.client.renderer.entity.layers;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySkullRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.StringUtils;

import com.mojang.authlib.GameProfile;

import ruiseki.okcore.client.renderer.GlStateManager;
import ruiseki.okcore.enums.DisplayPosition;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.helper.ModelHelpers;
import ruiseki.okcore.inventory.EntityEquipmentSlot;

public class LayerCustomHead implements ILayerRenderer<EntityLivingBase> {

    private final ModelRenderer modelRenderer;

    public LayerCustomHead(ModelRenderer modelRenderer) {
        this.modelRenderer = modelRenderer;
    }

    @Override
    public void doRenderLayer(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount, float partialTicks,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        ItemStack stack = livingBase.getEquipmentInSlot(EntityEquipmentSlot.HEAD.getSlotIndex());
        if (!ItemHelpers.isEmpty(stack, false)) {
            Item item = ItemHelpers.getItem(stack);
            GlStateManager.pushMatrix();

            if (livingBase.isSneaking()) {
                GlStateManager.translate(0.0F, 0.2F, 0.0F);
            }

            boolean flag = livingBase instanceof EntityVillager;

            if (livingBase.isChild() && !(livingBase instanceof EntityVillager)) {
                GlStateManager.translate(0.0F, 0.5F * scale, 0.0F);
                GlStateManager.scale(0.7F, 0.7F, 0.7F);
                GlStateManager.translate(0.0F, 16.0F * scale, 0.0F);
            }

            this.modelRenderer.postRender(0.0625F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

            if (item == Items.skull) {
                GlStateManager.scale(1.1875F, -1.1875F, -1.1875F);

                if (flag) {
                    GlStateManager.translate(0.0F, 0.0625F, 0.0F);
                }

                GameProfile gameprofile = null;

                if (ItemHelpers.hasTagCompound(stack)) {
                    NBTTagCompound nbttagcompound = ItemHelpers.getTagCompound(stack);

                    if (nbttagcompound.hasKey("SkullOwner", 10)) {
                        gameprofile = NBTUtil.func_152459_a(nbttagcompound.getCompoundTag("SkullOwner"));
                    } else if (nbttagcompound.hasKey("SkullOwner", 8)) {
                        String s = nbttagcompound.getString("SkullOwner");

                        if (!StringUtils.isBlank(s)) {
                            gameprofile = new GameProfile(null, nbttagcompound.getString("SkullOwner"));
                        }
                    }
                }

                TileEntitySkullRenderer.field_147536_b.func_152674_a(
                    -0.5F,
                    0.0F,
                    -0.5F,
                    ForgeDirection.UP.ordinal(),
                    180.0F,
                    ItemHelpers.getStackMeta(stack),
                    gameprofile);
            } else if (!(item instanceof ItemArmor armor) || armor.armorType != EntityEquipmentSlot.HEAD.getIndex()) {

                GlStateManager.translate(0.0F, -0.25F, 0.0F);
                GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
                GlStateManager.scale(0.625F, -0.625F, -0.625F);

                if (flag) {
                    GlStateManager.translate(0.0F, 0.1875F, 0.0F);
                }

                ModelHelpers.renderItem(DisplayPosition.HEAD, stack, livingBase);
            }

            GlStateManager.popMatrix();
        }
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
