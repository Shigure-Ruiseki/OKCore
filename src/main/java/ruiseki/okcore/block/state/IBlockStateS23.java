package ruiseki.okcore.block.state;

import net.minecraft.nbt.NBTTagCompound;

import org.jetbrains.annotations.Nullable;

public interface IBlockStateS23 {

    void okcore$setState(@Nullable NBTTagCompound stateId);

    @Nullable
    NBTTagCompound okcore$getState();
}
