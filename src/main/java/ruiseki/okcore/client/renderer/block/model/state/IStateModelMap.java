package ruiseki.okcore.client.renderer.block.model.state;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

public interface IStateModelMap {

    /// @param state The blockstate properties as strings
    /// @return The appropriate model, or [MissingModel#MISSING_MODEL] if none match
    @NotNull
    UnbakedModel selectModel(ContextualState state);
}
