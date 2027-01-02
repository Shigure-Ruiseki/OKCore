package ruiseki.okcore.client.renderer.block.model.state;

import static com.gtnewhorizon.gtnhlib.client.model.unbaked.MissingModel.MISSING_MODEL;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

public class MissingState implements IStateModelMap {

    public static final MissingState MISSING_STATE_MAP = new MissingState();

    @Override
    public @NotNull UnbakedModel selectModel(ContextualState state) {
        return MISSING_MODEL;
    }
}
