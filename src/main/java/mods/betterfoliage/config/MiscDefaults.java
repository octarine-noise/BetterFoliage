package mods.betterfoliage.config;

import com.google.common.collect.ImmutableList;
import net.minecraft.block.BlockState;
import net.minecraft.block.material.Material;
import net.minecraft.world.biome.Biome;

import java.util.List;

public final class MiscDefaults {

    public static final List<Biome.Category> SALTWATER_BIOMES = ImmutableList.of(
            Biome.Category.BEACH,
            Biome.Category.OCEAN
    );

    public static final List<Material> SNOW_MATERIALS = ImmutableList.of(
            Material.TOP_SNOW,
            Material.SNOW
    );

    public static final List<Material> ACCEPTED_ROUND_LOG_MATERIALS = ImmutableList.of(
            Material.WOOD,
            Material.GRASS
    );

    private MiscDefaults() {
    }

    public static boolean isSnow(BlockState state) {
        return SNOW_MATERIALS.contains(state.getMaterial());
    }
}