package dev.omniverso;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Content {
    public record Kind(int world, CitizenEntity.Role role) {}

    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static final Map<EntityType<?>, Kind> CITIZENS = new LinkedHashMap<>();
    public static final Map<String, EntityType<CitizenEntity>> CITIZEN_TYPES = new LinkedHashMap<>();
    public static EntityType<KartEntity> KART;
    public static Item FICHA;

    private static class Effect extends StatusEffect {
        Effect(int color) { super(StatusEffectCategory.BENEFICIAL, color); }
    }
    public static final StatusEffect TURBO = new Effect(0xff5a1f).addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED,
            "7b0a3d0e-59a4-4d55-9c5a-6a0c3c9a1f10", 0.3, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
    public static final StatusEffect CHISPA = new Effect(0xffd93b).addAttributeModifier(EntityAttributes.GENERIC_ATTACK_SPEED,
            "0c2f3a6e-1b7a-4f57-8a55-3d8a2b0f4e21", 0.25, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);

    private static Item item(String name, Item item) {
        ITEMS.put(name, item);
        return Registry.register(Registries.ITEM, Omniverso.id(name), item);
    }

    static void register() {
        Registry.register(Registries.BIOME_SOURCE, Omniverso.id("regiones"), RegionBiomeSource.CODEC);
        Registry.register(Registries.FEATURE, Omniverso.id("estructura"), new StructureFeature());
        Registry.register(Registries.STATUS_EFFECT, Omniverso.id("turbo"), TURBO);
        Registry.register(Registries.STATUS_EFFECT, Omniverso.id("chispa"), CHISPA);

        FICHA = item("ficha", new Item(new Item.Settings()));
        item("codice", new Items.Codex());
        KART = Registry.register(Registries.ENTITY_TYPE, Omniverso.id("kart"),
                FabricEntityTypeBuilder.<KartEntity>create(SpawnGroup.MISC, KartEntity::new)
                        .dimensions(EntityDimensions.fixed(1.3f, 0.8f)).trackRangeChunks(8).build());
        FabricDefaultAttributeRegistry.register(KART, KartEntity.attributes());
        for (int i = 0; i < KartEntity.COLORS.length; i++) item("kart_" + KartEntity.COLORS[i], new Items.Kart(i));

        for (int wi = 0; wi < Worlds.ALL.size(); wi++) {
            Worlds.World w = Worlds.ALL.get(wi);
            SoundEvent music = SoundEvent.of(Omniverso.id("music." + w.id()));
            Registry.register(Registries.SOUND_EVENT, music.getId(), music);
            for (String suffix : new String[]{"suelo", "ladrillo"}) {
                String name = w.id() + "_" + suffix;
                Block block = Registry.register(Registries.BLOCK, Omniverso.id(name),
                        new Block(FabricBlockSettings.copyOf(suffix.equals("suelo") ? Blocks.TERRACOTTA : Blocks.BRICKS)
                                .hardness(1.0f).requiresTool().luminance(0)));
                BLOCKS.put(name, block);
                item(name, new BlockItem(block, new Item.Settings()));
            }
            item(w.id() + "_arma", new Items.Weapon(wi));
            item(w.id() + "_comida", new Item(new Item.Settings().food(new FoodComponent.Builder()
                    .hunger(4 + wi % 4).saturationModifier(0.6f).alwaysEdible().build())));
            item(w.id() + "_reliquia", new Item(new Item.Settings().maxCount(16).rarity(net.minecraft.util.Rarity.RARE)));
            item(w.id() + "_poder", new PowerItem(w.power()));
            for (CitizenEntity.Role role : CitizenEntity.Role.values()) citizen(wi, w, role);
        }

        Registry.register(Registries.ITEM_GROUP, Omniverso.id("main"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.omniverso"))
                .icon(() -> new ItemStack(FICHA))
                .entries((ctx, entries) -> ITEMS.values().forEach(entries::add))
                .build());
    }

    private static void citizen(int wi, Worlds.World w, CitizenEntity.Role role) {
        String name = w.id() + "_" + role.name().toLowerCase(java.util.Locale.ROOT);
        float width = w.body().equals("car") ? 1.0f : 0.7f;
        float height = switch (w.body()) { case "biped", "robot" -> 1.9f; case "blob" -> 1.3f; default -> 0.9f; };
        boolean villain = role == CitizenEntity.Role.VILLANO;
        EntityType<CitizenEntity> type = Registry.register(Registries.ENTITY_TYPE, Omniverso.id(name),
                FabricEntityTypeBuilder.createMob()
                        .spawnGroup(villain ? SpawnGroup.MONSTER : SpawnGroup.CREATURE)
                        .<CitizenEntity>entityFactory(CitizenEntity::new)
                        .dimensions(EntityDimensions.changing(width, height))
                        .defaultAttributes(() -> CitizenEntity.attributes(role))
                        .spawnRestriction(SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                                (t, world, reason, pos, random) -> !world.getBlockState(pos.down()).isAir()
                                        && (!villain || reason != SpawnReason.NATURAL && reason != SpawnReason.CHUNK_GENERATION
                                        || world.getDifficulty() != Difficulty.PEACEFUL && world.getLightLevel(pos) <= 7))
                        .build());
        CITIZENS.put(type, new Kind(wi, role));
        CITIZEN_TYPES.put(name, type);
        item(name + "_huevo", new SpawnEggItem(type, 0xffffff, 0xffffff, new Item.Settings()));
    }
}
