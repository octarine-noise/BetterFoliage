package mods.betterfoliage.client.chunk;

import mods.betterfoliage.client.Client;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Overlay {

    private Overlay() {}

    public interface ChunkOverlayLayer<T> {
        T calculate(IBlockAccess world, BlockPos pos);
        void onBlockUpdate(IBlockAccess world, BlockPos pos);
    }

    public static class ChunkOverlayManager implements IBlockUpdateListener {
        public static final ChunkOverlayManager INSTANCE = new ChunkOverlayManager();

        public final Map<ChunkPos, ChunkOverlayData> chunkData = new HashMap<ChunkPos, ChunkOverlayData>();
        public final List<ChunkOverlayLayer<?>> layers = new ArrayList<ChunkOverlayLayer<?>>();

        private ChunkOverlayManager() {
            Client.log(Level.INFO, "Initializing client overlay manager");
            MinecraftForge.EVENT_BUS.register(this);
        }

        @SuppressWarnings("unchecked")
        public <T> T get(ChunkOverlayLayer<T> layer, IBlockAccess world, BlockPos pos) {
            ChunkOverlayData data = chunkData.get(new ChunkPos(pos));
            if (data == null) return null;
            Object value = data.get(layer, pos);
            if (value != ChunkOverlayData.UNCALCULATED) return (T) value;
            T newValue = layer.calculate(world, pos);
            data.set(layer, pos, newValue);
            return newValue;
        }

        public <T> void clear(ChunkOverlayLayer<T> layer, BlockPos pos) {
            ChunkOverlayData data = chunkData.get(new ChunkPos(pos));
            if (data != null) data.clear(layer, pos);
        }

        @Override
        public void notifyBlockUpdate(World world, BlockPos pos, IBlockState oldState, IBlockState newState, int flags) {
            if (oldState == newState) return;
            if (oldState != null && oldState.equals(newState)) return;
            if (chunkData.containsKey(new ChunkPos(pos))) {
                for (ChunkOverlayLayer<?> layer : layers) layer.onBlockUpdate(world, pos);
            }
        }

        @SubscribeEvent
        public void handleLoadWorld(WorldEvent.Load event) {
            if (event.getWorld() instanceof WorldClient) {
                event.getWorld().addEventListener(this);
            }
        }

        @SubscribeEvent
        public void handleLoadChunk(ChunkEvent.Load event) {
            Chunk chunk = event.getChunk();
            if (event.getWorld() instanceof WorldClient && !(chunk instanceof EmptyChunk)) {
                chunkData.put(chunk.getPos(), new ChunkOverlayData(layers));
            }
        }

        @SubscribeEvent
        public void handleUnloadChunk(ChunkEvent.Unload event) {
            if (event.getWorld() instanceof WorldClient) {
                chunkData.remove(event.getChunk().getPos());
            }
        }
    }

    public static class ChunkOverlayData {
        public static final Object UNCALCULATED = new Object();
        public final Map<ChunkOverlayLayer<?>, Object[][][]> rawData = new HashMap<ChunkOverlayLayer<?>, Object[][][]>();

        public ChunkOverlayData(List<ChunkOverlayLayer<?>> layers) {
            for (ChunkOverlayLayer<?> layer : layers) rawData.put(layer, emptyOverlay());
        }

        public static boolean isValid(BlockPos pos) {
            return pos.getY() >= 0 && pos.getY() < 256;
        }

        public static Object[][][] emptyOverlay() {
            return new Object[16][16][256];
        }

        public Object get(ChunkOverlayLayer<?> layer, BlockPos pos) {
            if (!isValid(pos)) return null;
            Object[][][] data = rawData.get(layer);
            if (data == null) return null;
            Object value = data[pos.getX() & 15][pos.getZ() & 15][pos.getY()];
            return value == null ? UNCALCULATED : value;
        }

        public void set(ChunkOverlayLayer<?> layer, BlockPos pos, Object data) {
            if (!isValid(pos)) return;
            Object[][][] overlay = rawData.get(layer);
            if (overlay != null) overlay[pos.getX() & 15][pos.getZ() & 15][pos.getY()] = data;
        }

        public void clear(ChunkOverlayLayer<?> layer, BlockPos pos) {
            set(layer, pos, UNCALCULATED);
        }
    }

    public interface IBlockUpdateListener extends IWorldEventListener {
        @Override default void playSoundToAllNearExcept(EntityPlayer player, SoundEvent soundIn, SoundCategory category, double x, double y, double z, float volume, float pitch) {}
        @Override default void onEntityAdded(Entity entityIn) {}
        @Override default void broadcastSound(int soundID, BlockPos pos, int data) {}
        @Override default void playEvent(EntityPlayer player, int type, BlockPos blockPosIn, int data) {}
        @Override default void onEntityRemoved(Entity entityIn) {}
        @Override default void notifyLightSet(BlockPos pos) {}
        @Override default void spawnParticle(int particleID, boolean ignoreRange, double xCoord, double yCoord, double zCoord, double xSpeed, double ySpeed, double zSpeed, int... parameters) {}
        @Override default void spawnParticle(int id, boolean ignoreRange, boolean minimiseParticleLevel, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, int... parameters) {}
        @Override default void playRecord(@Nullable SoundEvent soundIn, BlockPos pos) {}
        @Override default void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress) {}
        @Override default void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {}
    }
}
