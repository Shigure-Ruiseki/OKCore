package ruiseki.okcore.block.state;

import org.jetbrains.annotations.Nullable;

public interface IBlockStateS23 {

    void okcore$setState(@Nullable int[] stateValues);

    @Nullable
    int[] okcore$getState();
}
