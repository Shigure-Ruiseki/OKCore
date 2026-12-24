package ruiseki.okcore.block.state;

/**
 * Codec for listed blockstate values using the loaded world's stable numbering table.
 */
public final class BlockStateCodec {

    private BlockStateCodec() {}

    public static int[] encodePersistent(IBlockState state) {
        return SavedValueNumbers.numberSavedValues(state);
    }

    public static IBlockState decodePersistent(IBlockState initialState, int[] values) {
        return SavedValueNumbers.readSavedValues(initialState, values);
    }
}
