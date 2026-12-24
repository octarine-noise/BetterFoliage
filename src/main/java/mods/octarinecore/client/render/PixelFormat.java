package mods.octarinecore.client.render;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;

public final class PixelFormat {
    private PixelFormat() {}

    public static List<Integer> brightnessComponents = Arrays.asList(20, 4);

    public static int brMul(int self, float f) {
        int weight = (int) (f * 256.0f);
        int result = 0;
        for (int shift : brightnessComponents) {
            int raw = (self >> shift) & 15;
            int weighted = raw * weight / 256;
            result = result | (weighted << shift);
        }
        return result;
    }

    public static int colorMul(int self, float f) {
        int weight = (int) (f * 256.0f);
        int red = ((self >> 16) & 255) * weight / 256;
        int green = ((self >> 8) & 255) * weight / 256;
        int blue = (self & 255) * weight / 256;
        return (red << 16) | (green << 8) | blue;
    }

    public static int brSum(Float multiplier, int... brightness) {
        int[] sum = new int[brightnessComponents.size()];
        for (int idx = 0; idx < brightnessComponents.size(); idx++) {
            int shift = brightnessComponents.get(idx);
            for (int br : brightness) {
                int comp = (br >> shift) & 15;
                sum[idx] += comp;
            }
        }
        int result = 0;
        for (int idx = 0; idx < brightnessComponents.size(); idx++) {
            int shift = brightnessComponents.get(idx);
            int comp = multiplier == null
                ? (sum[idx] << shift)
                : (((int) (sum[idx] * multiplier)) << shift);
            result = result | comp;
        }
        return result;
    }

    public static int brWeighted(int br1, float weight1, int br2, float weight2) {
        int w1int = (int) (weight1 * 256.0f + 0.5f);
        int w2int = (int) (weight2 * 256.0f + 0.5f);
        int result = 0;
        for (int idx = 0; idx < brightnessComponents.size(); idx++) {
            int shift = brightnessComponents.get(idx);
            int comp1 = (br1 >> shift) & 15;
            int comp2 = (br2 >> shift) & 15;
            int compWeighted = (comp1 * w1int + comp2 * w2int) / 256;
            result = result | ((compWeighted & 15) << shift);
        }
        return result;
    }

    public static class HSB {
        public float hue;
        public float saturation;
        public float brightness;

        public HSB(float hue, float saturation, float brightness) {
            this.hue = hue;
            this.saturation = saturation;
            this.brightness = brightness;
        }

        public static HSB fromColor(int color) {
            float[] hsbVals = Color.RGBtoHSB((color >> 16) & 255, (color >> 8) & 255, color & 255, null);
            return new HSB(hsbVals[0], hsbVals[1], hsbVals[2]);
        }

        public int asColor() {
            return Color.HSBtoRGB(hue, saturation, brightness);
        }

        public HSB copy(float brightness) {
            return new HSB(hue, saturation, brightness);
        }
    }
}
