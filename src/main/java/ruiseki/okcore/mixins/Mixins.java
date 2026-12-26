package ruiseki.okcore.mixins;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhmixins.builders.IMixins;
import com.gtnewhorizon.gtnhmixins.builders.MixinBuilder;

public enum Mixins implements IMixins {

    // EARLY
    // CAPABILITIES
    CAPABILITIES(new MixinBuilder("Add capabilities")
        .addCommonMixins(
            "capabilities.MixinItemStackCap",
            "capabilities.MixinEntityCap",
            "capabilities.MixinEntityLivingBase",
            "capabilities.MixinTileEntity",
            "capabilities.MixinTileEntityChest",
            "capabilities.MixinChunk",
            "capabilities.MixinAnvilChunkLoader")
        .setPhase(Phase.EARLY)),

    // CLIENT
    ITEM_RENDER(new MixinBuilder("Item Render Layer")
        .addCommonMixins("client.entity.MixinRenderLivingEntity", "client.entity.MixinItemRenderer")
        .setPhase(Phase.EARLY)),
    SLOT_BACKGROUND(new MixinBuilder("Add Slot BackGround").addClientMixins("client.gui.MixinGuiContainer")
        .setPhase(Phase.EARLY)),

    // EVENT
    ITEM_RENDER_EVENT(new MixinBuilder("Hook Item Render Event")
        .addClientMixins(
            "event.itemrender.MixinForgeHooksClient",
            "event.itemrender.MixinItemRenderer",
            "event.itemrender.MixinRenderItemFrame")
        .setPhase(Phase.EARLY)),
    DATA_EVENT(new MixinBuilder("Hook Data Event").addCommonMixins("event.data.MixinServerConfigurationManager")
        .setPhase(Phase.EARLY)),
    GENERIC_EVENT(new MixinBuilder("Hook Generic Event").addCommonMixins("event.generic.MixinASMEventHandler")
        .setPhase(Phase.EARLY)),
    GUI_INPUT_EVENT(new MixinBuilder("Add GUI input event").addCommonMixins("event.gui.MixinNetHandlerPlayServer")
        .addClientMixins(
            "event.gui.MixinGuiScreen",
            "event.gui.MixinGuiContainer",
            "event.gui.MixinSlot",
            "event.gui.MixinInventoryEffectRenderer",
            "event.gui.MixinPlayerControllerMP")
        .setPhase(Phase.EARLY)),
    INTERACTION_EVENT(new MixinBuilder("Hook Interaction Event")
        .addClientMixins("event.interaction.MixinMinecraft", "event.interaction.MixinPlayerControllerMP")
        .setPhase(Phase.EARLY)),
    ENTITY_EVENT(new MixinBuilder("Hook Entity Event")
        .addCommonMixins("event.entity.MixinEntityLivingBase", "event.entity.MixinEntityGhast")
        .setPhase(Phase.EARLY)),

    // GTNHLIB
    GTNHLIB(new MixinBuilder("GTNHLib Mixin").addClientMixins("gtnhlib.JSONModelAccessor")
        .setPhase(Phase.EARLY)),

    // SHARED_NBT
    ITEM_SHARED_NBT(new MixinBuilder("Add shared nbt to Item")
        .addCommonMixins(
            "sharedNBT.MixinC0EPacketClickWindow",
            "sharedNBT.MixinC10PacketCreativeInventoryAction",
            "sharedNBT.MixinNetHandlerPlayServer",
            "sharedNBT.MixinPacketBuffer")
        .setPhase(Phase.EARLY)),

    // MUI
    MUI2(new MixinBuilder("MUI2 Mixin").addClientMixins("modcompat.mui.MixinItemSlot")
        .addRequiredMod(TargetMods.MUI2)
        .setPhase(Phase.EARLY)),

    // BACKHAND
    BACKHAND(
        new MixinBuilder("Hook RenderOffhandItemEvent").addClientMixins("modcompat.backhand.MixinBackhandRenderHelper")
            .addRequiredMod(TargetMods.Backhand)
            .setPhase(Phase.EARLY)),

    // NETWORK
    NETWORK(new MixinBuilder("Allow registering more than one handler of the same type")
        .addCommonMixins("network.MixinSimpleNetworkWrapper")
        .addExcludedMod(TargetMods.MUI2)
        .setPhase(Phase.EARLY)),

    // COOLDOWN
    COOLDOWN(new MixinBuilder("Add cooldown api for EntityPlayer").addCommonMixins("entity.cooldown.MixinEntityPlayer")
        .addClientMixins("entity.cooldown.MixinRenderItem")
        .setPhase(Phase.EARLY)),

    // PERMISSION
    PERMISSION(new MixinBuilder("Synchronize player permission levels between server and client")
        .addCommonMixins("entity.permission.MixinEntityPlayerMP", "entity.permission.MixinServerConfigurationManager")
        .addClientMixins("entity.permission.MixinEntityPlayerSP")
        .setPhase(Phase.EARLY)),

    // EXPERIENCE
    EXPERIENCE(
        new MixinBuilder("Add experiences api for EntityPlayer").addCommonMixins("entity.experience.MixinEntityPlayer")
            .setPhase(Phase.EARLY)),

    // Tag
    TAG(new MixinBuilder("Add tweaks for Tag system").addCommonMixins("tag.MixinItem", "tag.MixinBlock")
        .setPhase(Phase.EARLY)),

    NATIVE_BLOCK_STATE(new MixinBuilder("Add BlockState storage")
        .addCommonMixins(
            "blockstate.MixinBlock",
            "blockstate.MixinBlockSnapshot",
            "blockstate.MixinChunk",
            "blockstate.MixinChunkCache",
            "blockstate.MixinExtendedBlockStorage",
            "blockstate.MixinS23Packet",
            "blockstate.MixinWorld")
        .setPhase(Phase.EARLY)),

    // LATE
    // RECIPE
    NEI_JSON_RECIPE(new MixinBuilder("Hook Json Recipe to NEI")
        .addCommonMixins("recipe.MixinShapedRecipeHandler", "recipe.MixinShapelessRecipeHandler")
        .addRequiredMod(TargetMods.NotEnoughItems)
        .setPhase(Phase.LATE)),;

    private final MixinBuilder builder;

    Mixins(MixinBuilder builder) {
        this.builder = builder;
    }

    @NotNull
    @Override
    public MixinBuilder getBuilder() {
        return this.builder;
    }
}
