package dev.omniverso;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** config/omniverso.properties */
public final class Config {
    public static boolean replaceVanillaMobs = true;
    public static boolean citizensBuild = true;
    public static boolean citizensTalk = true;
    public static int eventMinutes = 20;

    static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("omniverso.properties");
        Properties p = new Properties();
        try {
            if (Files.exists(file)) {
                try (var in = Files.newBufferedReader(file)) { p.load(in); }
            } else {
                Files.writeString(file, "replaceVanillaMobs=true\ncitizensBuild=true\ncitizensTalk=true\neventMinutes=20\n");
            }
            replaceVanillaMobs = Boolean.parseBoolean(p.getProperty("replaceVanillaMobs", "true"));
            citizensBuild = Boolean.parseBoolean(p.getProperty("citizensBuild", "true"));
            citizensTalk = Boolean.parseBoolean(p.getProperty("citizensTalk", "true"));
            eventMinutes = Math.max(1, Integer.parseInt(p.getProperty("eventMinutes", "20").trim()));
        } catch (IOException | NumberFormatException e) {
            Omniverso.LOG.warn("Config no válida, uso valores por defecto", e);
        }
    }
}
