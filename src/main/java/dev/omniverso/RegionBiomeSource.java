package dev.omniverso;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import java.util.List;
import java.util.stream.Stream;

/**
 * Regiones infinitas tipo Voronoi. Cada grupo de 3x3 celdas comparte mundo y cada celda
 * elige una de sus 10 regiones. La semilla sale del ruido del terreno.
 */
public class RegionBiomeSource extends BiomeSource {
    public static final Codec<RegionBiomeSource> CODEC = RecordCodecBuilder.create(i -> i.group(
            Biome.REGISTRY_CODEC.listOf().fieldOf("biomes").forGetter(s -> s.biomes),
            Codec.intRange(64, 8192).fieldOf("region_size").forGetter(s -> s.regionSize)
    ).apply(i, RegionBiomeSource::new));

    private static final int VARIANTS = 10;
    private final List<RegistryEntry<Biome>> biomes;
    private final int regionSize;

    private record Salt(MultiNoiseUtil.MultiNoiseSampler sampler, long value) {}
    private volatile Salt salt;

    public RegionBiomeSource(List<RegistryEntry<Biome>> biomes, int regionSize) {
        this.biomes = biomes;
        this.regionSize = regionSize;
    }

    @Override
    protected Codec<? extends BiomeSource> getCodec() { return CODEC; }

    @Override
    protected Stream<RegistryEntry<Biome>> biomeStream() { return biomes.stream(); }

    private long salt(MultiNoiseUtil.MultiNoiseSampler sampler) {
        Salt s = salt;
        if (s == null || s.sampler() != sampler) {
            long v = 1;
            for (int i = 1; i <= 4; i++) {
                var p = sampler.sample(i * 977, 0, i * -613);
                v = mix(v * 31 + p.temperatureNoise() * 7 + p.humidityNoise() * 13 + p.continentalnessNoise());
            }
            salt = s = new Salt(sampler, v);
        }
        return s.value();
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    private static long hash(long seed, int x, int z) { return mix(seed + x * 341873128712L + z * 132897987541L); }

    @Override
    public RegistryEntry<Biome> getBiome(int x, int y, int z, MultiNoiseUtil.MultiNoiseSampler noise) {
        long seed = salt(noise);
        int size = regionSize >> 2; // coordenadas de bioma (bloques / 4)
        int cx = Math.floorDiv(x, size), cz = Math.floorDiv(z, size);
        int bestX = cx, bestZ = cz;
        double best = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(seed, cx + dx, cz + dz);
                double px = (cx + dx + 0.15 + 0.7 * ((h & 1023) / 1023.0)) * size;
                double pz = (cz + dz + 0.15 + 0.7 * (((h >>> 10) & 1023) / 1023.0)) * size;
                double d = (px - x) * (px - x) + (pz - z) * (pz - z);
                if (d < best) { best = d; bestX = cx + dx; bestZ = cz + dz; }
            }
        }
        int worlds = biomes.size() / VARIANTS;
        int world = (int) Math.floorMod(hash(seed ^ 0x5EED, Math.floorDiv(bestX, 3), Math.floorDiv(bestZ, 3)), (long) worlds);
        int variant = (int) Math.floorMod(hash(seed ^ 0xCAFE, bestX, bestZ), (long) VARIANTS);
        return biomes.get(world * VARIANTS + variant);
    }
}
