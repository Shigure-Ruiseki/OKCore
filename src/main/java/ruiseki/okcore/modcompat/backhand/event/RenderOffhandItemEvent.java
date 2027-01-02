package ruiseki.okcore.modcompat.backhand.event;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

public abstract class RenderOffhandItemEvent extends Event {

    private final EntityPlayer player;
    private final ModelBiped model;
    private final float partialTicks;

    public RenderOffhandItemEvent(EntityPlayer player, ModelBiped model, float partialTicks) {
        this.player = player;
        this.model = model;
        this.partialTicks = partialTicks;
    }

    public EntityPlayer getPlayer() {
        return player;
    }

    public ModelBiped getModel() {
        return model;
    }

    public float getPartialTicks() {
        return partialTicks;
    }

    @Cancelable
    public static class Pre extends RenderOffhandItemEvent {

        public Pre(EntityPlayer player, ModelBiped model, float partialTicks) {
            super(player, model, partialTicks);
        }
    }

    public static class Post extends RenderOffhandItemEvent {

        public Post(EntityPlayer player, ModelBiped model, float partialTicks) {
            super(player, model, partialTicks);
        }
    }
}
