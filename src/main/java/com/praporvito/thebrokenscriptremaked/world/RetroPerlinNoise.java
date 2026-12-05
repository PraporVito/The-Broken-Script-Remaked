package com.praporvito.thebrokenscriptremaked.world;

import net.minecraft.util.RandomSource;

public class RetroPerlinNoise {
    private final int[] permutations = new int[512];
    public double xo, yo, zo;

    public RetroPerlinNoise(RandomSource random) {
        this.xo = random.nextDouble() * 256.0;
        this.yo = random.nextDouble() * 256.0;
        this.zo = random.nextDouble() * 256.0;

        int[] source = new int[256];
        for (int i = 0; i < 256; i++) source[i] = i;

        for (int i = 0; i < 256; i++) {
            int j = random.nextInt(256 - i) + i;
            int temp = source[i];
            source[i] = source[j];
            source[j] = temp;
        }

        for (int i = 0; i < 256; i++) {
            permutations[i] = permutations[i + 256] = source[i];
        }
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private static double grad(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    public double getValue(double x, double y, double z) {
        x += this.xo; y += this.yo; z += this.zo;
        int ix = (int) Math.floor(x) & 255;
        int iy = (int) Math.floor(y) & 255;
        int iz = (int) Math.floor(z) & 255;
        x -= Math.floor(x); y -= Math.floor(y); z -= Math.floor(z);
        double u = fade(x), v = fade(y), w = fade(z);

        int A = permutations[ix] + iy, AA = permutations[A] + iz, AB = permutations[A + 1] + iz;
        int B = permutations[ix + 1] + iy, BA = permutations[B] + iz, BB = permutations[B + 1] + iz;

        return lerp(w, lerp(v, lerp(u, grad(permutations[AA], x, y, z),
                                grad(permutations[BA], x - 1, y, z)),
                        lerp(u, grad(permutations[AB], x, y - 1, z),
                                grad(permutations[BB], x - 1, y - 1, z))),
                lerp(v, lerp(u, grad(permutations[AA + 1], x, y, z - 1),
                                grad(permutations[BA + 1], x - 1, y, z - 1)),
                        lerp(u, grad(permutations[AB + 1], x, y - 1, z - 1),
                                grad(permutations[BB + 1], x - 1, y - 1, z - 1))));
    }
}