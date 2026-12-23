package mods.betterfoliage.util;

import net.minecraft.core.BlockPos;

public final class Random {

    private Random() {}

    public static java.util.Random random = new java.util.Random(System.nanoTime());

    public static boolean randomB() {
        return random.nextBoolean();
    }

    public static int randomI(int min, int max) {
        return min + random.nextInt(max - min);
    }

    public static int randomI() {
        return randomI(0, Integer.MAX_VALUE);
    }

    public static float randomF(float min, float max) {
        return randomF(random, min, max);
    }

    public static float randomF() {
        return randomF(0.0f, 1.0f);
    }

    public static double randomD(double min, double max) {
        return randomD(random, min, max);
    }

    public static double randomD() {
        return randomD(0.0, 1.0);
    }

    public static int randomI(net.minecraft.util.RandomSource rng, int min, int max) {
        return min + rng.nextInt(max - min);
    }

    public static float randomF(net.minecraft.util.RandomSource rng, double min, double max) {
        return (float) (min + (max - min) * rng.nextDouble());
    }

    public static double randomD(net.minecraft.util.RandomSource rng, double min, double max) {
        return min + (max - min) * rng.nextDouble();
    }

    public static int randomI(java.util.Random rng, int min, int max) {
        return min + rng.nextInt(max - min);
    }

    public static double randomD(java.util.Random rng) {
        return randomD(rng, 0.0, 1.0);
    }

    public static float randomF(java.util.Random rng, float min, float max) {
        return rng.nextFloat() * (max - min) + min;
    }

    public static float randomF(java.util.Random rng, double min, double max) {
        return randomF(rng, (float) min, (float) max);
    }

    public static double randomD(java.util.Random rng, double min, double max) {
        return rng.nextDouble() * (max - min) + min;
    }

    public static int semiRandom(int x, int y, int z, int seed) {
        int value = (x * x + y * y + z * z + x * y + y * z + z * x + (seed * seed));
        value = (3 * x * value + 5 * y * value + 7 * z * value + (11 * seed));
        return value >> 4;
    }

    public static int semiRandom(BlockPos pos, int seed) {
        return semiRandom(pos.getX(), pos.getY(), pos.getZ(), seed);
    }
}