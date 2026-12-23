package mods.betterfoliage.resource.discovery;

import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class BlockTypeCache {
    public final Set<BlockState> leaf = new HashSet<>();
    public final Set<BlockState> grass = new HashSet<>();
    public final Set<BlockState> dirt = new HashSet<>();

    public final Map<BlockState, BakingLifecycle.ModelBakingKey> stateKeys = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <T> T getTypedOrNull(BlockState state, Class<T> type) {
        BakingLifecycle.ModelBakingKey key = stateKeys.get(state);
        if (key != null && type.isInstance(key)) {
            return (T) key;
        }
        return null;
    }

    public boolean hasTyped(BlockState state, Class<?> type) {
        return type.isInstance(stateKeys.get(state));
    }
}