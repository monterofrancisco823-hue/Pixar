package dev.omniverso;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Tabla de mundos generada por tools/generate.py. */
public final class Worlds {
    public record World(String id, String name, String body, String power, int color1, int color2) {}
    private record File(List<World> worlds, List<String> biomes) {}

    public static List<World> ALL;

    static void load() {
        try (var in = new InputStreamReader(Worlds.class.getResourceAsStream("/omniverso_worlds.json"), StandardCharsets.UTF_8)) {
            ALL = new Gson().fromJson(in, File.class).worlds();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer omniverso_worlds.json", e);
        }
    }

    public static int indexOf(String id) {
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).id().equals(id)) return i;
        return -1;
    }

    /** Mundo al que pertenece un bioma "mundo_region", o -1. */
    public static int ofBiome(net.minecraft.util.Identifier biome) {
        if (!biome.getNamespace().equals(Omniverso.ID)) return -1;
        return indexOf(biome.getPath().split("_", 2)[0]);
    }
}
