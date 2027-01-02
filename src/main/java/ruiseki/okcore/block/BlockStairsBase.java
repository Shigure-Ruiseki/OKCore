package ruiseki.okcore.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;

import com.gtnewhorizon.gtnhlib.api.blockstate.IBlockWithProperties;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;

import ruiseki.okcore.item.IInformationProvider;

public class BlockStairsBase extends BlockStairs
    implements IBlockGui, IInformationProvider, IBlockWithProperties, IBlockStatePlacement {

    public BlockStairsBase(Block block) {
        super(block, 0);
    }

    @Override
    public void defineProperties(PropertyDefinition.Builder properties) {}
}
