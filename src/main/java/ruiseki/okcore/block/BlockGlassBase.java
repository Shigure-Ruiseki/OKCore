package ruiseki.okcore.block;

import net.minecraft.block.BlockGlass;
import net.minecraft.block.material.Material;

import com.gtnewhorizon.gtnhlib.api.blockstate.IBlockWithProperties;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;

import ruiseki.okcore.item.IInformationProvider;

public class BlockGlassBase extends BlockGlass
    implements IBlockGui, IInformationProvider, IBlockWithProperties, IBlockStatePlacement {

    /**
     * Make a new blockState instance.
     *
     * @param material         Material of this blockState.
     * @param ignoreSimilarity Whether neighbor blocks of the same type should connect/render seamlessly.
     */
    public BlockGlassBase(Material material, boolean ignoreSimilarity) {
        super(material, ignoreSimilarity);
    }

    @Override
    public void defineProperties(PropertyDefinition.Builder properties) {}
}
