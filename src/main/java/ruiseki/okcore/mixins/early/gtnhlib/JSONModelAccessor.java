package ruiseki.okcore.mixins.early.gtnhlib;

import java.util.List;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.ModelElement;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position.ModelDisplay;
import com.gtnewhorizon.gtnhlib.client.model.loading.ResourceLoc;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.JSONModel;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;

@Mixin(value = JSONModel.class, remap = false)
public interface JSONModelAccessor {

    @Accessor("parentId")
    ResourceLoc.ModelLoc getParentId();

    @Accessor("useAO")
    boolean isUseAO();

    @Accessor("display")
    Map<Position, ModelDisplay> getDisplay();

    @Accessor("elements")
    List<ModelElement> getElements();

    @Accessor("renderType")
    String getRenderType();

    @Accessor("textures")
    Object2ObjectMap<String, String> getTextures();
}
