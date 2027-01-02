package ruiseki.okcore.block;

import net.minecraft.block.BlockTorch;

import com.gtnewhorizon.gtnhlib.api.blockstate.IBlockWithProperties;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;

import ruiseki.okcore.item.IInformationProvider;

/**
 * Torch blockState that can hold ExtendedConfigs
 *
 * @author rubensworks
 *
 */
public class BlockTorchBase extends BlockTorch
    implements IBlockGui, IInformationProvider, IBlockWithProperties, IBlockStatePlacement {

    /**
     * Make a new blockState instance.
     *
     */
    public BlockTorchBase() {
        this.setHardness(0.0F);
        this.setLightLevel(0.9375F);
        this.setStepSound(soundTypeWood);
    }

    @Override
    public void defineProperties(PropertyDefinition.Builder properties) {}
}
