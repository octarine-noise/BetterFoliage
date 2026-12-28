package mods.betterfoliage.client.texture;

public final class Utils {

    private Utils() {}

    public static int blendRGB(int rgb1, int rgb2, int weight1, int weight2) {
        int r = ((((rgb1 >> 16) & 255) * weight1 + ((rgb2 >> 16) & 255) * weight2) / (weight1 + weight2));
        int g = ((((rgb1 >> 8) & 255) * weight1 + ((rgb2 >> 8) & 255) * weight2) / (weight1 + weight2));
        int b = (((rgb1 & 255) * weight1 + (rgb2 & 255) * weight2) / (weight1 + weight2));
        int a = (rgb1 >> 24) & 255;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
