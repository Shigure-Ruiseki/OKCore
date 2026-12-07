package ruiseki.okcore.block.state;

import java.io.IOException;
import java.nio.ByteBuffer;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import org.apache.logging.log4j.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.falsepattern.chunk.api.DataManager;
import com.falsepattern.chunk.api.DataManager.BlockPacketDataManager;
import com.falsepattern.chunk.api.DataManager.CubicPacketDataManager;
import com.falsepattern.chunk.api.DataManager.PacketDataManager;
import com.falsepattern.chunk.api.DataManager.SubChunkDataManager;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import ruiseki.okcore.OKCore;
import ruiseki.okcore.Reference;
import ruiseki.okcore.helper.EBSHelpers;
import ruiseki.okcore.network.ExtendedBuffer;

@SuppressWarnings({ "resource", "UnstableApiUsage" })
public class BSSDataManager
    implements DataManager, PacketDataManager, CubicPacketDataManager, BlockPacketDataManager, SubChunkDataManager {

    public static final int MAX_BYTES_PER_STATE = 1024;

    private static final int MAX_ENTRY_SIZE = MAX_BYTES_PER_STATE + 5;
    private static final int MAX_STATES_PER_SUBCHUNK = 4096;

    private static final ThreadLocal<ExtendedBuffer> STATE_BUFFERS = ThreadLocal
        .withInitial(() -> new ExtendedBuffer(Unpooled.buffer(MAX_BYTES_PER_STATE, MAX_BYTES_PER_STATE)));

    private static int readEntryLength(ExtendedBuffer buffer) {
        int length = buffer.readVarIntFromBuffer();

        if (length < 4 || length > MAX_BYTES_PER_STATE || length > buffer.readableBytes()) {
            throw new IllegalStateException("Invalid block state entry length: " + length);
        }

        return length;
    }

    private static int readStateCount(ExtendedBuffer buffer) {
        int count = buffer.readVarIntFromBuffer();

        if (count < 0 || count > MAX_STATES_PER_SUBCHUNK) {
            throw new IllegalStateException("Invalid block state count: " + count);
        }

        return count;
    }

    private static boolean isValidLocation(short loc) {
        return loc >= 0 && loc <= 0xFFF;
    }

    private static void clearStorage(ExtendedBlockStorage ebs) {
        if (ebs != null && BlockStateStorage.getStorage(ebs, false) != null) {
            BlockStateStorage.removeStorage(ebs);
        }
    }

    private static void finishBuffer(ByteBuffer buffer, ExtendedBuffer packet) {
        buffer.position(buffer.position() + packet.readerIndex());
    }

    private static void logLoadFailure(Chunk chunk, ExtendedBlockStorage ebs, int rx, int ry, int rz,
        IBlockStateNative block, Throwable error) {
        OKCore.okLog(
            Level.ERROR,
            "Failed to load BlockState (World={}, X={}, Y={}, Z={}, Block={})",
            chunk.worldObj,
            (chunk.xPosition << 4) + rx,
            ebs.getYLocation() + ry,
            (chunk.zPosition << 4) + rz,
            block,
            error);
    }

    @Override
    public void writeBlockToPacket(Chunk chunk, int x, int y, int z, S23PacketBlockChange packet) {
        // Server world -> S23

        if (!(packet instanceof IBlockStateS23 stateS23)) return;

        // Never retain data from a previously reused packet.
        stateS23.okcore$setState(null);

        if (!(packet.field_148883_d instanceof IBlockStateNative)) return;

        ExtendedBlockStorage ebs = EBSHelpers.getEBS(chunk, y >> 4);
        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, false);

        if (storage == null) return;

        IBlockState state = storage.getBlockState(x & 0xF, y & 0xF, z & 0xF);
        if (state == null) return;

        if (state.getBlock() != packet.field_148883_d) {
            OKCore.okLog(Level.ERROR, "Stored BlockState does not match packet block: {}", state);
            return;
        }

        try {
            stateS23.okcore$setState(state.serialize());
        } catch (Exception e) {
            OKCore.okLog(Level.ERROR, "Failed to serialize BlockState for block packet: {}", state, e);
        }
    }

    @Override
    public void writeBlockPacketToBuffer(S23PacketBlockChange packet, PacketBuffer buffer) throws IOException {
        // S23 -> buffer

        if (!(packet.field_148883_d instanceof IBlockStateNative)) return;
        if (!(packet instanceof IBlockStateS23 stateS23)) return;

        buffer.writeNBTTagCompoundToBuffer(stateS23.okcore$getState());
    }

    @Override
    public void readBlockPacketFromBuffer(S23PacketBlockChange packet, PacketBuffer buffer) throws IOException {
        // Buffer -> S23

        if (!(packet.field_148883_d instanceof IBlockStateNative)) return;
        if (!(packet instanceof IBlockStateS23 stateS23)) return;

        stateS23.okcore$setState(buffer.readNBTTagCompoundFromBuffer());
    }

    @Override
    public void readBlockFromPacket(Chunk chunk, int x, int y, int z, S23PacketBlockChange packet) {
        // S23 -> client world

        if (!(packet instanceof IBlockStateS23 stateS23)) return;

        int rx = x & 0xF;
        int ry = y & 0xF;
        int rz = z & 0xF;

        ExtendedBlockStorage ebs = EBSHelpers.getEBS(chunk, y >> 4);
        if (ebs == null) return;

        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, false);

        if (!(packet.field_148883_d instanceof IBlockStateNative nativeBlock)) {
            if (storage != null && storage.hasState(rx, ry, rz)) {
                storage.setBlockState(rx, ry, rz, null);
                if (storage.isEmpty()) {
                    BlockStateStorage.removeStorage(ebs);
                }
            }
            return;
        }

        try {
            IBlockState blockState = nativeBlock.getInitialState(packet.func_148880_c(), packet.func_148881_g())
                .deserialize(stateS23.okcore$getState());

            if (blockState.getBlock() != nativeBlock.getBlockFromState(blockState)) {
                throw new IllegalStateException("Deserialized BlockState does not match its native block");
            }

            if (storage == null) {
                storage = BlockStateStorage.getStorage(ebs, true);
            }

            if (storage == null) {
                throw new IllegalStateException("Unable to create BlockStateStorage");
            }

            storage.setBlockState(rx, ry, rz, blockState);

            if (storage.isEmpty()) {
                BlockStateStorage.removeStorage(ebs);
            }

            chunk.func_150807_a(
                rx,
                y,
                rz,
                nativeBlock.getBlockFromState(blockState),
                nativeBlock.getMetaFromState(blockState));

            chunk.worldObj.markBlockForUpdate((chunk.xPosition << 4) + rx, y, (chunk.zPosition << 4) + rz);

        } catch (Exception e) {
            OKCore.okLog(Level.ERROR, "Failed to deserialize BlockState from block packet: {}", nativeBlock, e);
        }
    }

    @Override
    public int maxPacketSizeCubic() {
        return 5 + MAX_STATES_PER_SUBCHUNK * MAX_ENTRY_SIZE;
    }

    @Override
    public int maxPacketSize() {
        return 16 * maxPacketSizeCubic();
    }

    @Override
    public void writeToBuffer(Chunk chunk, ExtendedBlockStorage ebs, ByteBuffer buffer) {
        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, false);

        ExtendedBuffer packet = new ExtendedBuffer(Unpooled.wrappedBuffer(buffer));
        packet.clear();

        if (storage == null) {
            packet.writeVarIntToBuffer(0);
            buffer.position(buffer.position() + packet.writerIndex());
            return;
        }

        Short2ObjectOpenHashMap<IBlockState> states = storage.getBlockStates();
        ExtendedBuffer stateBuffer = STATE_BUFFERS.get();

        // Count entries that will actually be written.
        int stateCount = 0;
        for (IBlockState state : states.values()) {
            if (state != null) {
                stateCount++;
            }
        }
        packet.writeVarIntToBuffer(stateCount);

        states.forEach((loc, state) -> {
            if (state == null) return;

            stateBuffer.clear();

            try {
                stateBuffer.writeShort(loc);
                stateBuffer.writeNBTTagCompound(state.serialize());

                int stateLen = stateBuffer.writerIndex();

                if (stateLen > MAX_BYTES_PER_STATE) {
                    OKCore.okLog(
                        Level.ERROR,
                        "Block state tried to sync too many bytes: "
                            + "reduce the serialized state size or increase MAX_BYTES_PER_STATE. "
                            + "(Bytes used={}, State={})",
                        stateLen,
                        state);

                    // Keep the entry structure valid.
                    stateBuffer.clear();
                    stateBuffer.writeShort(loc);
                    stateBuffer.writeNBTTagCompound(null);

                    stateLen = stateBuffer.writerIndex();
                }

                packet.writeVarIntToBuffer(stateLen);
                packet.writeBytes(stateBuffer, 0, stateLen);

            } catch (Exception e) {
                OKCore.okLog(Level.ERROR, "Failed to serialize BlockState for packet: {}", state, e);

                // Preserve packet entry count and structure.
                stateBuffer.clear();
                stateBuffer.writeShort(loc);
                stateBuffer.writeNBTTagCompound(null);

                int stateLen = stateBuffer.writerIndex();

                packet.writeVarIntToBuffer(stateLen);
                packet.writeBytes(stateBuffer, 0, stateLen);
            }
        });

        buffer.position(buffer.position() + packet.writerIndex());
    }

    @Override
    public void readFromBuffer(Chunk chunk, ExtendedBlockStorage ebs, ByteBuffer buffer) {
        ExtendedBuffer packet = new ExtendedBuffer(Unpooled.wrappedBuffer(buffer));
        packet.writerIndex(buffer.remaining())
            .readerIndex(0);

        int stateCount = readStateCount(packet);
        if (stateCount == 0) {
            clearStorage(ebs);
            finishBuffer(buffer, packet);
            return;
        }

        ExtendedBuffer stateBuffer = STATE_BUFFERS.get();
        Short2ObjectOpenHashMap<IBlockState> loadedStates = new Short2ObjectOpenHashMap<>();
        ShortOpenHashSet seenLocations = new ShortOpenHashSet();
        for (int i = 0; i < stateCount; i++) {
            int stateLen = readEntryLength(packet);
            stateBuffer.clear();

            packet.readBytes(stateBuffer, 0, stateLen);
            stateBuffer.readerIndex(0)
                .writerIndex(stateLen);

            short loc = stateBuffer.readShort();
            if (!isValidLocation(loc)) {
                throw new IllegalStateException("Invalid block state location: " + loc);
            }

            if (!seenLocations.add(loc)) {
                throw new IllegalStateException("Duplicate block state location: " + loc);
            }

            NBTTagCompound stateNBT = stateBuffer.readNBTTagCompound();

            if (stateBuffer.isReadable()) {
                throw new IllegalStateException("Trailing bytes in block state entry: " + loc);
            }

            int rx = BlockStateStorage.unpackX(loc);
            int ry = BlockStateStorage.unpackY(loc);
            int rz = BlockStateStorage.unpackZ(loc);

            if (!(ebs.getBlockByExtId(rx, ry, rz) instanceof IBlockStateNative stateNative)) {
                continue;
            }

            try {
                IBlockState state = stateNative.getDefaultState()
                    .deserialize(stateNBT);
                if (state != null) {
                    loadedStates.put(loc, state);
                }
            } catch (Exception e) {
                logLoadFailure(chunk, ebs, rx, ry, rz, stateNative, e);
            }
        }

        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, true);
        if (storage == null) {
            finishBuffer(buffer, packet);
            return;
        }

        storage.clear();
        loadedStates.forEach((loc, state) -> {
            storage.setBlockState(
                BlockStateStorage.unpackX(loc),
                BlockStateStorage.unpackY(loc),
                BlockStateStorage.unpackZ(loc),
                state);
        });

        // Remove storage if no valid states were loaded.
        if (storage.isEmpty()) {
            BlockStateStorage.removeStorage(ebs);
        }

        finishBuffer(buffer, packet);
    }

    @Override
    public void writeToBuffer(Chunk chunk, int subChunkMask, boolean forceUpdate, ByteBuffer buffer) {
        ExtendedBlockStorage[] ebses = chunk.getBlockStorageArray();
        for (int i = 0; i < ebses.length; i++) {
            if ((subChunkMask & 1 << i) == 0) continue;

            ExtendedBlockStorage ebs = ebses[i];

            writeToBuffer(chunk, ebs, buffer);
        }
    }

    @Override
    public void readFromBuffer(Chunk chunk, int subChunkMask, boolean forceUpdate, ByteBuffer buffer) {
        ExtendedBlockStorage[] ebses = chunk.getBlockStorageArray();

        for (int i = 0; i < ebses.length; i++) {
            if ((subChunkMask & 1 << i) == 0) continue;

            ExtendedBlockStorage ebs = ebses[i];

            readFromBuffer(chunk, ebs, buffer);
        }
    }

    @Override
    public void writeSubChunkToNBT(Chunk chunk, ExtendedBlockStorage ebs, NBTTagCompound nbt) {
        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, false);
        if (storage == null || storage.isEmpty()) {
            nbt.removeTag("states");
            return;
        }

        Short2ObjectOpenHashMap<IBlockState> states = storage.getBlockStates();

        ExtendedBuffer stateBuffer = STATE_BUFFERS.get();
        NBTTagList list = new NBTTagList();

        states.forEach((loc, state) -> {
            if (state == null) return;

            try {
                if (!isValidLocation(loc)) {
                    throw new IllegalStateException("Invalid block state location: " + loc);
                }

                stateBuffer.clear();
                stateBuffer.writeNBTTagCompound(state.serialize());

                int len = stateBuffer.writerIndex();
                if (len + 2 > MAX_BYTES_PER_STATE) {
                    throw new IllegalStateException("BlockState exceeds maximum serialized size: " + (len + 2));
                }

                byte[] data = new byte[len];
                stateBuffer.getBytes(0, data);

                NBTTagCompound entry = new NBTTagCompound();
                entry.setShort("loc", loc);
                entry.setByteArray("data", data);

                list.appendTag(entry);
            } catch (Exception e) {
                OKCore.okLog(
                    Level.ERROR,
                    "Failed to save BlockState " + "(World={}, X={}, Y={}, Z={}, State={})",
                    chunk.worldObj,
                    (chunk.xPosition << 4) + BlockStateStorage.unpackX(loc),
                    ebs.getYLocation() + BlockStateStorage.unpackY(loc),
                    (chunk.zPosition << 4) + BlockStateStorage.unpackZ(loc),
                    state,
                    e);
            }
        });

        if (list.tagCount() > 0) {
            nbt.setTag("states", list);
        } else {
            nbt.removeTag("states");
        }
    }

    @Override
    public void readSubChunkFromNBT(Chunk chunk, ExtendedBlockStorage ebs, NBTTagCompound nbt) {
        // Missing NBT means an empty/default storage.
        if (nbt == null || !nbt.hasKey("states")) {
            clearStorage(ebs);
            return;
        }

        if (!nbt.hasKey("states", 9)) {
            OKCore.okLog(Level.ERROR, "Invalid NBT type for block states");
            return;
        }

        NBTTagList list = nbt.getTagList("states", 10);
        if (list.tagCount() > MAX_STATES_PER_SUBCHUNK) {
            OKCore.okLog(Level.ERROR, "Too many block states in NBT: {}", list.tagCount());
            return;
        }

        if (list.tagCount() == 0) {
            clearStorage(ebs);
            return;
        }

        ExtendedBuffer stateBuffer = STATE_BUFFERS.get();
        Short2ObjectOpenHashMap<IBlockState> loadedStates = new Short2ObjectOpenHashMap<>();
        ShortOpenHashSet seenLocations = new ShortOpenHashSet();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);

            short loc = entry.getShort("loc");
            if (!isValidLocation(loc)) {
                OKCore.okLog(Level.ERROR, "Invalid block state location in NBT: {}", loc);
                continue;
            }

            if (!seenLocations.add(loc)) {
                OKCore.okLog(Level.ERROR, "Duplicate block state location in NBT: {}", loc);
                continue;
            }

            byte[] data = entry.getByteArray("data");
            if (data.length < 2 || data.length + 2 > MAX_BYTES_PER_STATE) {
                OKCore.okLog(Level.ERROR, "Invalid serialized BlockState size in NBT: {}", data.length);
                continue;
            }

            int rx = BlockStateStorage.unpackX(loc);
            int ry = BlockStateStorage.unpackY(loc);
            int rz = BlockStateStorage.unpackZ(loc);

            if (!(ebs.getBlockByExtId(rx, ry, rz) instanceof IBlockStateNative stateNative)) {
                continue;
            }

            try {
                stateBuffer.clear();
                stateBuffer.writeBytes(data);
                stateBuffer.readerIndex(0);

                NBTTagCompound stateNBT = stateBuffer.readNBTTagCompound();

                if (stateBuffer.isReadable()) {
                    throw new IllegalStateException("Trailing bytes in saved BlockState: " + loc);
                }

                IBlockState state = stateNative.getDefaultState()
                    .deserialize(stateNBT);

                if (state != null) {
                    loadedStates.put(loc, state);
                }
            } catch (Exception e) {
                logLoadFailure(chunk, ebs, rx, ry, rz, stateNative, e);
            }
        }

        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, true);
        if (storage == null) return;

        storage.clear();
        loadedStates.forEach((loc, state) -> {
            storage.setBlockState(
                BlockStateStorage.unpackX(loc),
                BlockStateStorage.unpackY(loc),
                BlockStateStorage.unpackZ(loc),
                state);
        });

        if (storage.isEmpty()) {
            BlockStateStorage.removeStorage(ebs);
        }
    }

    @Override
    public void cloneSubChunk(Chunk fromChunk, ExtendedBlockStorage from, ExtendedBlockStorage to) {
        if (!(to instanceof IBlockStateEBS toExt)) return;

        BlockStateStorage storage = BlockStateStorage.getStorage(from, false);

        toExt.okcore$setBlockStateStorage(storage == null ? null : storage.copy());
    }

    @Override
    public @NotNull String version() {
        return "1.0.0";
    }

    @Override
    public @Nullable String newInstallDescription() {
        return "OKCore native block state storage. This allows mods to emulate modern's BlockStates without metadata shims.";
    }

    @Override
    public @NotNull String uninstallMessage() {
        return "OKCore's native block state storage has been uninstalled. Any blocks that use this will be corrupted.";
    }

    @Override
    public @Nullable String versionChangeMessage(String priorVersion) {
        return null;
    }

    @Override
    public String domain() {
        return "blockstate";
    }

    @Override
    public String id() {
        return Reference.MOD_ID;
    }
}
