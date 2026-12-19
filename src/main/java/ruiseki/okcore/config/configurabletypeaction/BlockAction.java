package ruiseki.okcore.config.configurabletypeaction;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.oredict.OreDictionary;

import org.apache.logging.log4j.Level;
import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.blockstate.core.BlockProperty;

import cpw.mods.fml.common.registry.GameRegistry;
import ruiseki.okcore.OKCore;
import ruiseki.okcore.block.BlockTile;
import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.config.ConfigurableType;
import ruiseki.okcore.config.extendedconfig.BlockConfig;
import ruiseki.okcore.config.extendedconfig.ExtendedConfig;
import ruiseki.okcore.helper.BlockStateHelpers;

/**
 * The action used for {@link BlockConfig}.
 *
 * @author rubensworks
 * @see ConfigurableTypeAction
 */
public class BlockAction extends ConfigurableTypeAction<BlockConfig, Block> {

    /**
     * Registers a block without a custom item class/instance.
     */
    public static void register(Block block, ExtendedConfig<BlockConfig, Block> config,
        @Nullable CreativeTabs creativeTabs) {
        register(block, (Class<? extends Item>) null, config, creativeTabs);
    }

    /**
     * Registers a block.
     *
     * @param block        The block instance.
     * @param itemclass    The optional item block class.
     * @param eConfig      The config.
     * @param creativeTabs The creative tab this block will reside in.
     */
    @SuppressWarnings("unchecked")
    public static void register(Block block, @Nullable Class<? extends Item> itemclass,
        ExtendedConfig<BlockConfig, Block> eConfig, @Nullable CreativeTabs creativeTabs) {
        String name = eConfig.getSubUniqueName();
        if (itemclass == null) {
            GameRegistry.registerBlock(block, null, name);
        } else if (ItemBlock.class.isAssignableFrom(itemclass)) {
            GameRegistry.registerBlock(block, (Class<? extends ItemBlock>) itemclass, name);
        } else {
            GameRegistry.registerBlock(block, null, name);
            try {
                Constructor<? extends Item> itemConstructor = itemclass.getConstructor(Block.class);
                Item item = itemConstructor.newInstance(block);
                item.setUnlocalizedName(name);
                item.setTextureName(
                    eConfig.getMod()
                        .getModId() + ":"
                        + eConfig.getNamedId());
                GameRegistry.registerItem(item, name);
            } catch (InstantiationException | IllegalAccessException | InvocationTargetException
                | NoSuchMethodException e) {
                OKCore.okLog(Level.ERROR, "Failed to instantiate custom item for block " + name, e);
            }
        }

        if (creativeTabs != null) {
            block.setCreativeTab(creativeTabs);
        }
    }

    /**
     * Registers a block using an already instantiated Item.
     *
     * @param block        The block instance.
     * @param item         The item instance associated with the block (can be ItemBlock or standalone Item).
     * @param eConfig      The config.
     * @param creativeTabs The creative tab this block/item will reside in.
     */
    public static void register(Block block, @Nullable Item item, ExtendedConfig<BlockConfig, Block> eConfig,
        @Nullable CreativeTabs creativeTabs) {
        String name = eConfig.getSubUniqueName();

        if (item == null) {
            GameRegistry.registerBlock(block, null, name);
        } else if (item instanceof ItemBlock itemBlock) {
            GameRegistry.registerBlock(block, itemBlock.getClass(), name);
        } else {
            GameRegistry.registerBlock(block, null, name);
            item.setUnlocalizedName(name);
            if (item.iconString == null) {
                item.setTextureName(
                    eConfig.getMod()
                        .getModId() + ":"
                        + eConfig.getNamedId());
            }
            GameRegistry.registerItem(item, name);
        }

        if (creativeTabs != null) {
            block.setCreativeTab(creativeTabs);
            if (item != null) {
                item.setCreativeTab(creativeTabs);
            }
        }
    }

    @Override
    public void preRun(BlockConfig eConfig, Configuration config, boolean startup) {
        Property property = config.get(
            eConfig.getHolderType()
                .getCategory(),
            eConfig.getNamedId(),
            eConfig.isEnabled());
        property.setRequiresMcRestart(true);
        property.comment = eConfig.getComment();

        if (startup) {
            eConfig.setEnabled(property.getBoolean(true));
        }
    }

    @Override
    public void postRun(BlockConfig eConfig, Configuration config) {
        eConfig.save();

        Block block = eConfig.getInstance();
        block.setBlockName(eConfig.getUnlocalizedName());
        if (block.textureName == null) {
            block.setBlockTextureName(
                eConfig.getMod()
                    .getModId() + ":"
                    + eConfig.getNamedId());
        }

        register(block, eConfig.getItemBlockClass(), eConfig, eConfig.getTargetTab());

        if (eConfig.getHolderType()
            .equals(ConfigurableType.BLOCKCONTAINER)) {
            BlockTile container = (BlockTile) block;
            GameRegistry.registerTileEntityWithAlternatives(
                container.getTileEntity(),
                eConfig.getMod()
                    .getModId() + ":"
                    + eConfig.getSubUniqueName(),
                eConfig.getSubUniqueName());
        }

        if (block instanceof IBlockStateNative provider) {
            BlockStateContainer container = provider.okcore$getStateContainer();
            for (IListedProperty<?> prop : container.getProperties()) {
                if (prop instanceof BlockProperty<?>blockProperty) {
                    BlockStateHelpers.registerGTNHProperty(container.getBlock(), blockProperty);
                }
            }
            for (IUnlistedProperty<?> prop : container.getUnlistedProperties()) {
                if (prop instanceof BlockProperty<?>blockProperty) {
                    BlockStateHelpers.registerGTNHProperty(container.getBlock(), blockProperty);
                }
            }
        }

        if (block instanceof IBlockPropertyProvider provider) {
            provider.registerProperties();
        }

        if (eConfig.getOreDictionaryId() != null) {
            OreDictionary.registerOre(eConfig.getOreDictionaryId(), new ItemStack(block));
        }
    }
}
