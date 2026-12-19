package ruiseki.okcore.mixins.early.blockstate;

import net.minecraft.block.Block;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import ruiseki.okcore.block.state.BlockStateStorage;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.BlockStateHelpers;
import ruiseki.okcore.helper.EBSHelpers;

/**
 * Integrates OKCore's native blockstate system into Minecraft's Chunk block
 * placement process.
 *
 * <p>
 * Minecraft 1.7.10 stores a block using its Block instance and metadata.
 * OKCore extends this representation with IBlockState, allowing blocks to
 * maintain additional listed and unlisted properties.
 * </p>
 *
 * <p>
 * Listed properties are persisted in BlockStateStorage, attached to the
 * corresponding ExtendedBlockStorage. Unlisted properties are resolved and
 * handled separately by the blockstate system.
 * </p>
 *
 * <h2>Placement lifecycle</h2>
 *
 * <ol>
 * <li>{@link #okcore$checkMetaChanged} resolves the incoming blockstate
 * and determines the actual Block and metadata to write.</li>
 * <li>{@link #okcore$onBlockChanged} removes the outgoing blockstate and
 * installs the incoming blockstate when the logical block changes.</li>
 * <li>{@link #okcore$resetTempState} clears the temporary state after
 * Chunk finishes processing the placement.</li>
 * </ol>
 *
 * <p>
 * The temporary state bridges the first and second injection points because
 * the state resolved before the block is written must be available when the
 * old state is removed and the new state is installed.
 * </p>
 */
@Mixin(Chunk.class)
@SuppressWarnings({ "UnusedMethod", "UnusedVariable" }) // Injection handlers and @Local parameters are consumed by
                                                        // Mixin at runtime.
public class MixinChunk {

    /**
     * Temporarily holds the incoming blockstate between the block/meta
     * resolution and the block-change handling injection points.
     *
     * <p>
     * This is primarily used when transitioning between different logical
     * blocks. The state is initialized in {@code okcore$checkMetaChanged}
     * and consumed by {@code okcore$onBlockChanged}.
     * </p>
     *
     * <p>
     * It is cleared after consumption or when the Chunk method returns.
     * </p>
     */
    @Unique
    private IBlockState okcore$tempState;

    /**
     * Intercepts the incoming block and metadata before Chunk writes them.
     *
     * <p>
     * This injection is responsible for resolving the IBlockState and
     * translating it back into the Block and metadata representation expected
     * by Minecraft.
     * </p>
     *
     * <h3>Step 1: Check whether the incoming block supports native blockstates</h3>
     *
     * <p>
     * Ordinary blocks are left untouched. Only blocks implementing
     * IBlockStateNative participate in this conversion.
     * </p>
     *
     * <h3>Step 2: Determine whether this is a logical block transition</h3>
     *
     * <p>
     * There are two possible cases:
     * </p>
     *
     * <ul>
     * <li><b>Same logical block:</b> The old and incoming blocks represent
     * the same logical block, such as an unlit furnace becoming a lit
     * furnace. The existing state is preserved and passed to
     * {@code onBlockChanged()} so the implementation can update properties
     * according to the transition.</li>
     * <li><b>Different logical blocks:</b> The incoming block represents
     * a different logical block. A fresh state is initialized from the
     * incoming block and metadata, then cached for
     * {@code okcore$onBlockChanged}.</li>
     * </ul>
     *
     * <h3>Step 3: Persist the updated state when necessary</h3>
     *
     * <p>
     * For same-logical-block transitions, the updated state is written to
     * the existing storage. If no storage exists, it is created only when
     * the state contains listed properties.
     * </p>
     *
     * <h3>Step 4: Translate the state back into Minecraft's representation</h3>
     *
     * <p>
     * The block and metadata references are replaced with the values
     * returned by {@code getBlockFromState()} and {@code getMetaFromState()}.
     * These values are subsequently used by Chunk when writing the block.
     * </p>
     *
     * <p>
     * <b>Example:</b> A furnace changes from unlit to lit. The state
     * implementation can update its {@code lit} property to {@code true},
     * causing the lit furnace block and its corresponding metadata to be
     * written.
     * </p>
     *
     * <p>
     * <b>Important:</b> This behavior changes the usual Chunk set/get
     * assumption. The actual block written may differ from the block
     * originally supplied by the caller. Implementations must therefore
     * ensure that state transitions produce the correct block and metadata.
     * </p>
     */
    @Inject(
        method = "func_150807_a",
        at = @At(
            value = "INVOKE_ASSIGN",
            target = "Lnet/minecraft/world/chunk/Chunk;getBlockMetadata(III)I",
            shift = At.Shift.AFTER,
            ordinal = 0))
    private void okcore$checkMetaChanged(int x, int y, int z, Block newBlock, int newMeta,
        CallbackInfoReturnable<Boolean> cir, @Local(name = "block1") Block oldBlock,
        @Local(type = int.class, name = "k1") int oldMeta,
        @Local(type = Block.class, argsOnly = true, name = "p_150807_4_") LocalRef<Block> newBlockRef,
        @Local(type = int.class, argsOnly = true, name = "p_150807_5_") LocalIntRef newMetaRef) {
        boolean oldAware = oldBlock instanceof IBlockStateNative;
        if (!(newBlock instanceof IBlockStateNative newNative)) return;

        Chunk self = (Chunk) (Object) this;
        BlockPos pos = new BlockPos(self, x, y, z);

        ExtendedBlockStorage ebs = EBSHelpers.getEBS(self, y >> 4);
        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, false);

        IBlockState state;

        if (oldAware && ((IBlockStateNative) oldBlock).okcore$isSameBlock(newBlock)) {
            // Preserve the current state when switching between physical blocks that represent the same logical block.
            state = BlockStateHelpers.getBlockState(self.worldObj, pos);

            // Allow the native blockstate implementation to react to changes in the underlying block or metadata.
            IBlockState newState = newNative.okcore$onBlockChanged(state, oldBlock, newBlock, oldMeta, newMeta);
            if (newState != null) {
                state = newState;
            }

            // Create storage only when the resulting state has listed properties that need to be persisted.
            if (storage == null && BlockStateStorage.shouldStore(state)) {
                storage = BlockStateStorage.getStorage(ebs, true);
            }

            if (storage != null) {
                storage.setBlockState(pos, state);
                if (storage.isEmpty()) {
                    BlockStateStorage.removeStorage(ebs);
                }
            }
        } else {
            // A different logical block must not inherit the outgoing block's
            // state. If the caller already wrote a state for the incoming
            // logical block (for example BlockStateHelpers.setBlockState
            // before setBlock), keep that state instead of replacing it with
            // getInitialState().
            IBlockState existing = storage != null ? storage.getBlockState(pos) : null;
            if (existing != null && existing.getBlock() instanceof IBlockStateNative existingNative
                && existingNative.okcore$isSameBlock(newBlock)) {
                state = existing;
            } else {
                state = newNative.okcore$getInitialState(newBlock, newMeta);
            }

            okcore$tempState = state;
        }

        // Replace the incoming values with the physical representation described by the resolved state.
        newBlockRef.set(newNative.okcore$getBlockFromState(state));
        newMetaRef.set(newNative.okcore$getMetaFromState(state));
    }

    /**
     * Clears the temporary state when Chunk finishes processing a block
     * placement.
     *
     * <p>
     * This prevents a state from one placement from accidentally being
     * reused by a subsequent placement.
     * </p>
     */
    @Inject(method = "func_150807_a", at = @At(value = "RETURN"))
    private void okcore$resetTempState(int x, int y, int z, Block newBlock, int newMeta,
        CallbackInfoReturnable<Boolean> cir) {
        okcore$tempState = null;
    }

    /**
     * Handles state cleanup and initialization when the logical block changes.
     *
     * <p>
     * This injection runs immediately before the incoming block's
     * {@code onBlockAdded()} callback.
     * </p>
     *
     * <h3>Step 1: Ignore transitions unrelated to native blockstates</h3>
     *
     * <p>
     * If neither block implements IBlockStateNative, no additional state
     * handling is required.
     * </p>
     *
     * <h3>Step 2: Preserve state for the same logical block</h3>
     *
     * <p>
     * When both blocks represent the same logical block, the existing
     * state has already been processed by {@code okcore$checkMetaChanged}.
     * No cleanup or reinitialization is needed.
     * </p>
     *
     * <h3>Step 3: Remove the outgoing block's state</h3>
     *
     * <p>
     * When the logical block changes, its previous state must not be
     * inherited by the incoming block. The old entry is removed from
     * BlockStateStorage.
     * </p>
     *
     * <p>
     * If the storage becomes empty, it is detached from the
     * ExtendedBlockStorage to avoid retaining an unnecessary container.
     * </p>
     *
     * <h3>Step 4: Initialize the incoming block's state</h3>
     *
     * <p>
     * The state cached by {@code okcore$checkMetaChanged} is consumed
     * when available. If the block was placed directly without passing
     * through that state initialization path, a new initial state is
     * reconstructed from the incoming block and metadata.
     * </p>
     *
     * <h3>Step 5: Persist only listed properties</h3>
     *
     * <p>
     * States without listed properties do not need an entry in
     * BlockStateStorage. Storage is created lazily only when the incoming
     * state requires persistence.
     * </p>
     *
     * <p>
     * <b>Example:</b> A custom machine block is replaced with a different
     * custom block. The old machine's state is removed first. The new
     * machine then receives its own initial state, rather than inheriting
     * the old machine's properties.
     * </p>
     */
    @Inject(
        method = "func_150807_a",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/Block;onBlockAdded(Lnet/minecraft/world/World;III)V",
            shift = Shift.BEFORE))
    private void okcore$onBlockChanged(int x, int y, int z, Block newBlock, int newMeta,
        CallbackInfoReturnable<Boolean> cir, @Local(name = "block1") Block oldBlock) {
        Chunk self = (Chunk) (Object) this;
        BlockPos pos = new BlockPos(self, x, y, z);

        boolean oldAware = oldBlock instanceof IBlockStateNative;
        boolean newAware = newBlock instanceof IBlockStateNative;

        // Neither block uses native blockstates.
        if (!oldAware && !newAware) return;

        // Same logical block: state is handled by okcore$checkMetaChanged.
        if (oldAware && newAware && ((IBlockStateNative) oldBlock).okcore$isSameBlock(newBlock)) return;

        ExtendedBlockStorage ebs = EBSHelpers.getEBS(self, y >> 4);
        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, false);

        // Remove the outgoing block's state.
        if (oldAware && storage != null) {
            storage.setBlockState(pos, null);

            // Incoming block is not Aware — remove storage if now empty
            if (storage.isEmpty()) {
                BlockStateStorage.removeStorage(ebs);
                storage = null;
            }
        }

        // No incoming native blockstate.
        if (!(newBlock instanceof IBlockStateNative newNative)) return;

        // Consume the state prepared by okcore$checkMetaChanged.
        IBlockState state = okcore$tempState;
        okcore$tempState = null;

        // Direct placement without a cached state.
        if (state == null) {
            state = newNative.okcore$getInitialState(newBlock, newMeta);
        }

        // Only listed properties require persistent storage.
        if (!BlockStateStorage.shouldStore(state)) return;

        if (storage == null) {
            storage = BlockStateStorage.getStorage(ebs, true);
        }

        if (storage != null) {
            storage.setBlockState(pos, state);
        }
    }
}
