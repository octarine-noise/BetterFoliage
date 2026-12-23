package mods.betterfoliage.config;

import com.google.common.collect.ImmutableList;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

public final class MiscDefaults {

    public static final List<Biome.BiomeCategory> SALTWATER_BIOMES = ImmutableList.of(
            Biome.BiomeCategory.BEACH,
            Biome.BiomeCategory.OCEAN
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