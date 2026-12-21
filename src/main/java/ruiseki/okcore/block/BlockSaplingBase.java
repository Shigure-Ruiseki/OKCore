package ruiseki.okcore.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.BlockSapling;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.terraingen.TerrainGen;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import lombok.experimental.Delegate;
import ruiseki.okcore.block.property.BlockPropertyProviderComponent;
import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.unlisted.MetaProperty;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.BlockStateHelpers;
import ruiseki.okcore.item.IInformationProvider;
import ruiseki.okcore.world.gen.WorldGeneratorTree;

public class BlockSaplingBase extends BlockSapling
    implements IBlockPropertyProvider, IBlockGui, IBlockBehaviors, IInformationProvider {

    @Delegate
    protected IBlockPropertyProvider propertyProvider = new BlockPropertyProviderComponent(this);

    private final BlockStateContainer stateContainer;
    private IBlockState defaultBlockState;

    @SideOnly(Side.CLIENT)
    private IIcon saplingIcon;

    private WorldGeneratorTree treeGenerator;

    /**
     * Make a new blockState instance.
     *
     * @param treeGenerator The world generator of the tree.
     */
    public BlockSaplingBase(WorldGeneratorTree treeGenerator) {
        this.treeGenerator = treeGenerator;
        setStepSound(soundTypeGrass);

        BlockStateContainer.Builder builder = new BlockStateContainer.Builder(this);
        this.okcore$createBlockStateDefinition(builder);
        this.stateContainer = builder.build();
        this.okcore$registerDefaultState(this.stateContainer.getBaseState());
    }

    @Override
    public void okcore$createBlockStateDefinition(BlockStateContainer.Builder builder) {
        builder.add(MetaProperty.INSTANCE);
    }

    @Override
    public BlockStateContainer okcore$getStateContainer() {
        return this.stateContainer;
    }

    @Override
    public void okcore$registerDefaultState(IBlockState state) {
        this.defaultBlockState = state;
    }

    @Override
    public IBlockState okcore$getDefaultState() {
        return defaultBlockState;
    }

    /**
     * Final vanilla entry point. Preserve superclass behavior, then dispatch
     * to the native-state behavior hook.
     */
    @Override
    public final boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        IBlockState state = BlockStateHelpers.getBlockState(world, x, y, z);
        return this.onBlockActivated(
            state,
            world,
            new BlockPos(x, y, z),
            player,
            ForgeDirection.getOrientation(side),
            hitX,
            hitY,
            hitZ);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @Override
    public void func_149879_c(World world, int x, int y, int z, Random rand) {
        if (!TerrainGen.saplingGrowTree(world, rand, x, y, z)) return;
        if (world.isRemote) {
            return;
        }

        world.setBlockToAir(x, y, z);

        if (!treeGenerator.growTree(world, rand, x, y, z)) {
            world.setBlock(x, y, z, this, 0, 4);
        }
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.saplingIcon = reg.registerIcon(this.getTextureName());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return this.saplingIcon;
    }

    @Override
    public boolean onBlockActivated(IBlockState state, World world, BlockPos pos, EntityPlayer player,
        ForgeDirection side, float hitX, float hitY, float hitZ) {
        return super.onBlockActivated(
            world,
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            player,
            side.ordinal(),
            hitX,
            hitY,
            hitZ);
    }
}
