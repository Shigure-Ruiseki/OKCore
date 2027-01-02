package ruiseki.okcore.client.renderer.block.model;

import static com.gtnewhorizon.gtnhlib.GTNHLibConfig.modelCacheSize;
import static com.gtnewhorizon.gtnhlib.client.model.unbaked.MissingModel.MISSING_MODEL;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.MinecraftForgeClient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.gtnewhorizon.gtnhlib.api.IBlockModelProvider;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.loading.ResourceLoc;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.JSONModel;
import com.gtnewhorizon.gtnhlib.concurrent.ThreadsafeCache;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameData;
import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.block.model.item.definition.DefinitionDeserializer;
import ruiseki.okcore.client.renderer.block.model.item.definition.IDefinitionList;
import ruiseki.okcore.client.renderer.block.model.item.definition.MissingDefinition;
import ruiseki.okcore.client.renderer.block.model.location.DefinitionLocation;
import ruiseki.okcore.client.renderer.block.model.location.StateLocation;
import ruiseki.okcore.client.renderer.block.model.state.IStateModelMap;
import ruiseki.okcore.client.renderer.block.model.state.MissingState;
import ruiseki.okcore.client.renderer.block.model.state.StateDeserializer;
import ruiseki.okcore.client.renderer.block.model.unbaked.BuiltinModelDeserializer;
import ruiseki.okcore.client.renderer.block.model.unbaked.ItemLayerModel;
import ruiseki.okcore.event.resource.ResourceEvent;
import ruiseki.okcore.helper.BlockStateHelpers;
import ruiseki.okcore.helper.Helpers;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.item.IItemModelInfo;

public class ModelRegistry {

    public static ModelRegistry INSTANCE = new ModelRegistry();

    public static BakedModel getBlockModel(BakedModelQuadContext context) {
        ContextualState state = BlockStateHelpers.getContextualState(context);
        if (state.getState()
            .getBlock() instanceof IBlockModelProvider provider) return provider.getModel(context);
        return getBakedModel(state);
    }

    public static BakedModel getStackModel(ItemModelContext context) {
        if (ItemHelpers.isEmpty(context.getStack())) return MISSING_MODEL.bake();
        Item item = ItemHelpers.getItem(context.getStack());
        if (item instanceof IItemModelInfo info) return info.getModel(context);
        return MISSING_MODEL.bake();
    }

    public static BakedModel getBakedModel(ItemModelContext context) {
        if (ItemHelpers.isEmpty(context.getStack())) return MISSING_MODEL.bake();
        Item item = ItemHelpers.getItem(context.getStack());
        IDefinitionList list = getDefinitionList(item);
        return list.selectModel(context)
            .bake();
    }

    public static BakedModel getBakedModel(BlockState state) {
        if (state == null) return MISSING_MODEL.bake();
        return getBakedModel(BlockStates.getContextualState(state));
    }

    public static BakedModel getBakedModel(BakedModelQuadContext context) {
        return getBakedModel(BlockStateHelpers.getContextualState(context));
    }

    public static BakedModel getBakedModel(ContextualState state) {
        return BLOCKSTATE_MODEL_CACHE.get(state);
    }

    public static JSONModel getJSONModel(ResourceLoc.ModelLoc loc) {
        return JSON_MODEL_CACHE.get(loc);
    }

    private static final Gson GSON = new GsonBuilder()
        .registerTypeAdapter(IStateModelMap.class, new StateDeserializer())
        .registerTypeAdapter(IDefinitionList.class, new DefinitionDeserializer())
        .registerTypeAdapter(JSONModel.class, new BuiltinModelDeserializer())
        .create();

    private static final ThreadsafeCache<ContextualState, BakedModel> BLOCKSTATE_MODEL_CACHE = new ThreadsafeCache<>(
        modelCacheSize,
        s -> bakeModel((ContextualState) s),
        false);

    private static final ThreadsafeCache<StateLocation, IStateModelMap> STATE_MODEL_MAP_CACHE = new ThreadsafeCache<>(
        modelCacheSize,
        s -> ((StateLocation) s).load(() -> MissingState.MISSING_STATE_MAP, GSON),
        false);

    private static final ThreadsafeCache<DefinitionLocation, IDefinitionList> DEFINITION_LIST_CACHE = new ThreadsafeCache<>(
        modelCacheSize,
        s -> ((DefinitionLocation) s).load(() -> MissingDefinition.MISSING_DEFINITION_LIST, GSON),
        false);

    private static final ThreadsafeCache<ResourceLoc.ModelLoc, JSONModel> JSON_MODEL_CACHE = new ThreadsafeCache<>(
        modelCacheSize,
        s -> loadAndResolveJSONModel((ResourceLoc.ModelLoc) s),
        false);

    private static BakedModel bakeModel(ContextualState state) {
        final Block block = state.getState()
            .getBlock();
        final IStateModelMap smm = getStateModelMap(block);
        return smm.selectModel(state)
            .bake();
    }

    private static IStateModelMap getStateModelMap(Block block) {
        final ResourceLocation location = Helpers.getLocation(block);
        final var stateLocation = new StateLocation(location);
        return STATE_MODEL_MAP_CACHE.get(stateLocation);
    }

    private static IDefinitionList getDefinitionList(Item item) {
        final ResourceLocation location = Helpers.getLocation(item);
        final var definitionLocation = new DefinitionLocation(location);
        return DEFINITION_LIST_CACHE.get(definitionLocation);
    }

    private static JSONModel loadAndResolveJSONModel(ResourceLoc.ModelLoc loc) {
        return loc.load(() -> MISSING_MODEL, GSON)
            .resolveParents(JSON_MODEL_CACHE::get);
    }

    @SubscribeEvent
    public void onResourceReload(ResourceEvent.Pre event) {
        // Flush all caches, we may have new models
        BLOCKSTATE_MODEL_CACHE.clear();
        STATE_MODEL_MAP_CACHE.clear();
        DEFINITION_LIST_CACHE.clear();
        JSON_MODEL_CACHE.clear();
        ItemLayerModel.clearCache();

        this.loadModeled();
    }

    @SuppressWarnings("unchecked")
    private void loadModeled() {
        GameData.getItemRegistry().registryObjects.forEach((s, b) -> {
            if (!(s instanceof String)) return;
            if (!(b instanceof Item item)) return;
            if (!(b instanceof IItemModelInfo)) return;
            MinecraftForgeClient.registerItemRenderer(item, ItemModelRenderer.INSTANCE);
        });

    }
}
