package com.praporvito.thebrokenscriptremaked.world;

import net.minecraft.util.RandomSource;

public class RetroOctaveNoise {
    private final RetroPerlinNoise[] generatorCollection;
    private final int octaves;

    public RetroOctaveNoise(RandomSource random, int octaves) {
        this.octaves = octaves;
        this.generatorCollection = new RetroPerlinNoise[octaves];
        for (int i = 0; i < octaves; i++) {
            this.generatorCollection[i] = new RetroPerlinNoise(random);
        }
    }

    public double getValue(double x, double y, double z) {
        double total = 0.0;
        double frequency = 1.0;
        double amplitude = 1.0;

        for (int i = 0; i < this.octaves; i++) {
            total += this.generatorCollection[i].getValue(x * frequency, y * frequency, z * frequency) * amplitude;
            frequency *= 2.0;
            amplitude /= 2.0;
        }
        return total;
    }
}