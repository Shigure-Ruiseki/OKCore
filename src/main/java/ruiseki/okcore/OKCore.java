package ruiseki.okcore;

import net.minecraft.command.ICommandSender;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.server.MinecraftServer;

import org.apache.logging.log4j.Level;

import com.falsepattern.chunk.api.DataRegistry;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelRegistry;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLModIdMappingEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import ruiseki.okcore.addon.waila.BlockProvider;
import ruiseki.okcore.block.state.BSSDataManager;
import ruiseki.okcore.block.state.SavedValueTable;
import ruiseki.okcore.capabilities.CapabilityManager;
import ruiseki.okcore.client.renderer.block.model.item.property.ItemModelProperties;
import ruiseki.okcore.command.CommandBlockState;
import ruiseki.okcore.command.CommandDatapack;
import ruiseki.okcore.config.ConfigHandler;
import ruiseki.okcore.data.DatapackLoader;
import ruiseki.okcore.enums.Mods;
import ruiseki.okcore.event.handler.ClientResourceReloadHandler;
import ruiseki.okcore.helper.CraftingHelpers;
import ruiseki.okcore.helper.MinecraftHelpers;
import ruiseki.okcore.helper.SmeltingHelpers;
import ruiseki.okcore.init.ModBaseVersionable;
import ruiseki.okcore.item.BucketRegistry;
import ruiseki.okcore.item.IBucketRegistry;
import ruiseki.okcore.modcompat.ModCompatLoader;
import ruiseki.okcore.modcompat.backhand.BackHandModCompat;
import ruiseki.okcore.modcompat.common.CommonModCompat;
import ruiseki.okcore.modcompat.efr.EFRModCompat;
import ruiseki.okcore.proxy.ICommonProxy;
import ruiseki.okcore.recipe.RecipeManager;
import ruiseki.okcore.recipe.ingredient.Ingredient;
import ruiseki.okcore.registries.ForgeRegistryManager;
import ruiseki.okcore.tag.TagManager;

@Mod(
    modid = Reference.MOD_ID,
    name = Reference.MOD_NAME,
    version = Reference.MOD_VERSION,
    dependencies = Reference.MOD_DEPENDENCIES,
    guiFactory = Reference.GUI_FACTORY)
public class OKCore extends ModBaseVersionable {

    private final SavedValueTable savedValueTable;

    @SidedProxy(serverSide = Reference.PROXY_COMMON, clientSide = Reference.PROXY_CLIENT)
    public static ICommonProxy proxy;

    @Mod.Instance(Reference.MOD_ID)
    public static OKCore _instance;

    public OKCore() {
        super(Reference.MOD_ID, Reference.MOD_NAME, Reference.MOD_VERSION);
        this.savedValueTable = new SavedValueTable(this);
        registerWorldStorage(this.savedValueTable);
        putGenericReference(REFKEY_MOD_VERSION, Reference.MOD_VERSION);
    }

    @Mod.EventHandler
    public void mappingChanged(FMLModIdMappingEvent event) {
        Ingredient.invalidateAll();
    }

    public SavedValueTable getSavedValueTable() {
        return this.savedValueTable;
    }

    @Override
    protected void loadModCompats(ModCompatLoader modCompatLoader) {
        super.loadModCompats(modCompatLoader);
        modCompatLoader.addModCompat(new CommonModCompat());
        modCompatLoader.addModCompat(new EFRModCompat());
        modCompatLoader.addModCompat(new BackHandModCompat());
    }

    @Override
    protected LiteralArgumentBuilder<ICommandSender> constructBaseCommand(MinecraftServer server) {
        return super.constructBaseCommand(server).then(new CommandDatapack(this, server).make())
            .then(new CommandBlockState(this).make());
    }

    @Override
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ForgeRegistryManager.fireCreateRegistryEvents();
        CapabilityManager.INSTANCE.injectCapabilities(event.getAsmData());
        this.getRegistryManager()
            .addRegistry(TagManager.class, TagManager.getManager());
        this.getRegistryManager()
            .addRegistry(RecipeManager.class, RecipeManager.getManager());

        getRegistryManager().addRegistry(IBucketRegistry.class, new BucketRegistry());

        super.preInit(event);

        // Load others
        CraftingHelpers.load();
        SmeltingHelpers.load();

        if (MinecraftHelpers.isClientSide()) {
            ModelRegistry.registerModid(Reference.MOD_ID);
            ItemModelProperties.load();
        }

        if (Mods.Waila.isModLoaded()) {
            BlockProvider.init();
        }
    }

    @Override
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ForgeRegistryManager.fireRegistryEvents();
        super.init(event);

        // Run After ChunkAPI
        DataRegistry.registerDataManager(new BSSDataManager(), 1);
    }

    @Override
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
        if (MinecraftHelpers.isClientSide()) {
            ClientResourceReloadHandler.register();
        }
    }

    @Override
    @Mod.EventHandler
    public void onServerAboutToStart(FMLServerAboutToStartEvent event) {
        super.onServerAboutToStart(event);
        DatapackLoader.loadAllData(event.getServer())
            .join();
    }

    @Override
    @Mod.EventHandler
    public void onServerStarting(FMLServerStartingEvent event) {
        super.onServerStarting(event);
    }

    @Override
    @Mod.EventHandler
    public void onServerStarted(FMLServerStartedEvent event) {
        super.onServerStarted(event);
    }

    @Override
    @Mod.EventHandler
    public void onServerStopping(FMLServerStoppingEvent event) {
        super.onServerStopping(event);
    }

    @Override
    @Mod.EventHandler
    public void onServerStopped(FMLServerStoppedEvent event) {
        super.onServerStopped(event);
    }

    @Override
    public CreativeTabs constructDefaultCreativeTab() {
        return null;
    }

    @Override
    public void onGeneralConfigsRegister(ConfigHandler configHandler) {
        configHandler.add(new GeneralConfig());
    }

    @Override
    public void onMainConfigsRegister(ConfigHandler configHandler) {
        Configs.register(configHandler);
    }

    @Override
    public ICommonProxy getProxy() {
        return proxy;
    }

    /**
     * Log a new info message for this mod.
     *
     * @param message The message to show.
     */
    public static void okLog(String message) {
        OKCore._instance.log(Level.INFO, message);
    }

    /**
     * Log a new message of the given level for this mod.
     *
     * @param level   The level in which the message must be shown.
     * @param message The message to show.
     */
    public static void okLog(Level level, String message) {
        OKCore._instance.log(level, message);
    }

    /**
     * Log a new message of the given level for this mod.
     *
     * @param level   The level in which the message must be shown.
     * @param message The message to show.
     * @param params  Parameters to replace in the message.
     */
    public static void okLog(Level level, String message, Object... params) {
        OKCore._instance.log(level, message, params);
    }
}
