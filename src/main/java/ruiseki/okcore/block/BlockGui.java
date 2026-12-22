package ruiseki.okcore.block;

import net.minecraft.block.material.Material;

import ruiseki.okcore.block.property.IBlockPropertyProvider;

/**
 * Block without a tile entity with a GUI that can hold ExtendedConfigs.
 * The container and GUI must be set inside the constructor of the extension.
 *
 * @author rubensworks
 *
 */
public abstract class BlockGui extends BlockBase implements IBlockPropertyProvider, IBlockGui {

    /**
     * Make a new block instance.
     *
     * @param material Material of this blockState.
     */
    public BlockGui(Material material) {
        super(material);
    }
}
