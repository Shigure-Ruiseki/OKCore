package ruiseki.okcore.client.renderer.block.model.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.client.model.ItemContext;

public class ItemModelContext extends ItemContext {

    private @Nullable net.minecraft.world.World world;
    private @Nullable EntityLivingBase entity;
    private IItemRenderer.ItemRenderType type;

    public void set(ItemStack stack, @Nullable net.minecraft.world.World world, @Nullable EntityLivingBase entity,
        IItemRenderer.ItemRenderType type) {
        this.stack = stack;
        this.world = world;
        this.entity = entity;
        this.type = type;
    }

    @Override
    public void reset() {
        super.reset();
        this.world = null;
        this.entity = null;
        this.type = null;
    }

    public ItemStack getStack() {
        return this.stack;
    }

    public @Nullable net.minecraft.world.World getWorld() {
        return world;
    }

    public @Nullable EntityLivingBase getEntity() {
        return entity;
    }

    public IItemRenderer.ItemRenderType getType() {
        return type;
    }
}
