package mods.betterfoliage.client.integration;

import mods.octarinecore.metaprog.Reflection;
import net.minecraft.block.Block;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * TerraFirmaCraft 1.12 uses {@code net.dries007.tfc} classes. Dirt, grass, and
 * sand share {@code BlockRockVariant}, so matching is done by rock type.
 */
@SideOnly(Side.CLIENT)
public final class TFCIntegration {

    private static final Reflection.ClassRef BlockRockVariant =
        new Reflection.ClassRef("net.dries007.tfc.objects.blocks.stone.BlockRockVariant");
    private static final Reflection.MethodRef getType =
        new Reflection.MethodRef(BlockRockVariant, "getType", new Reflection.ClassRef("net.dries007.tfc.api.types.Rock$Type"));
    private static final Reflection.ClassRef BiomeTFC =
        new Reflection.ClassRef("net.dries007.tfc.world.classic.biomes.BiomeTFC");
    private static final Reflection.ClassRef BiomesTFC =
        new Reflection.ClassRef("net.dries007.tfc.world.classic.biomes.BiomesTFC");
    private static final Reflection.ClassRef BiomeRef =
        new Reflection.ClassRef("net.minecraft.world.biome.Biome");
    private static final Reflection.MethodRef isOceanicBiome =
        new Reflection.MethodRef(BiomesTFC, "isOceanicBiome", Reflection.ClassRef.boolean_, BiomeRef);

    private static boolean resolved;
    private static boolean available;

    private TFCIntegration() {}

    public static boolean isAvailable() {
        resolve();
        return available;
    }

    public static boolean isDirt(Block block) {
        return "DIRT".equals(rockType(block));
    }

    public static boolean isReedBiome(int biomeId) {
        resolve();
        if (!available) return false;
        Biome biome = Biome.getBiome(biomeId);
        if (!BiomeTFC.isInstance(biome)) return false;
        Object oceanic = isOceanicBiome.invokeStatic(biome);
        return !Boolean.TRUE.equals(oceanic);
    }

    private static String rockType(Block block) {
        resolve();
        if (!available || !BlockRockVariant.isInstance(block)) return null;
        Object type = getType.invoke(block);
        return type != null ? type.toString() : null;
    }

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        available = Loader.isModLoaded("tfc") && Reflection.allAvailable(BlockRockVariant, getType, BiomeTFC);
    }
}
