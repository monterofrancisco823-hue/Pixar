package dev.omniverso;

import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Omniverso implements ModInitializer {
    public static final String ID = "omniverso";
    public static final Logger LOG = LoggerFactory.getLogger(ID);

    public static Identifier id(String path) { return new Identifier(ID, path); }

    @Override
    public void onInitialize() {
        Config.load();
        Worlds.load();
        Content.register();
        Story.register();
        VanillaReplacer.register();
        LOG.info("Omniverso Infinito: {} mundos, {} habitantes", Worlds.ALL.size(), Content.CITIZENS.size());
    }
}
