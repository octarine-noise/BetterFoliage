package mods.betterfoliage.config;

import com.google.common.collect.ImmutableList;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class MiscDefaults {

    /** Sound sets of wood and plant stem blocks, these replace the WOOD material of older versions */
    public static final List<ResourceKey<BlockSoundSet>> ACCEPTED_ROUND_LOG_SOUNDS = ImmutableList.of(
            BlockSoundSets.WOOD,
            BlockSoundSets.STEM,
            BlockSoundSets.NETHER_WOOD,
            BlockSoundSets.CHERRY_WOOD,
            BlockSoundSets.BAMBOO_WOOD,
            BlockSoundSets.GRASS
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
        return state.is(BlockTags.LOGS) || state.getSounds().map(ACCEPTED_ROUND_LOG_SOUNDS::contains).orElse(false);
    }
}
