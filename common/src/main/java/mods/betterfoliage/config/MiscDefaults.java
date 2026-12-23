package mods.betterfoliage.config;

import com.google.common.collect.ImmutableList;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class MiscDefaults {

    /** Sound types of wood and plant stem blocks, these replace the WOOD material of older versions */
    public static final List<SoundType> ACCEPTED_ROUND_LOG_SOUNDS = ImmutableList.of(
            SoundType.WOOD,
            SoundType.STEM,
            SoundType.NETHER_WOOD,
            SoundType.CHERRY_WOOD,
            SoundType.BAMBOO_WOOD,
            SoundType.GRASS
    );

    private MiscDefaults() {
    }

    public static boolean isSaltwaterBiome(Holder<Biome> biome) {
        return biome != null && (biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_OCEAN));
    }

    public static boolean isSnow(BlockState state) {
        return state.is(BlockTags.SNOW);
    }

    public static boolean isWater(BlockState state) {
        return state.is(Blocks.WATER) || state.is(Blocks.BUBBLE_COLUMN);
    }

    @SuppressWarnings("deprecation")
    public static boolean isAcceptedRoundLog(BlockState state) {
        return state.is(BlockTags.LOGS) || ACCEPTED_ROUND_LOG_SOUNDS.contains(state.getSoundType());
    }
}
