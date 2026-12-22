package dev.omniverso;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import java.util.ArrayDeque;

/** Sustituye las criaturas vanilla por habitantes (excepto Dragón y Wither). */
public final class VanillaReplacer {
    private record Pending(Entity entity, ServerWorld world) {}
    private static final ArrayDeque<Pending> QUEUE = new ArrayDeque<>();

    static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (Config.replaceVanillaMobs && entity instanceof MobEntity && !(entity instanceof EnderDragonEntity)
                    && !(entity instanceof WitherEntity) && !((MobEntity) entity).hasCustomName()
                    && Registries.ENTITY_TYPE.getId(entity.getType()).getNamespace().equals("minecraft")) {
                QUEUE.add(new Pending(entity, world));
            }
        });
        // Máximo 20 sustituciones por tick
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (int i = 0; i < 20 && !QUEUE.isEmpty(); i++) replace(QUEUE.poll());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> QUEUE.clear());
    }

    private static void replace(Pending p) {
        Entity old = p.entity();
        if (old.isRemoved()) return;
        var pos = old.getBlockPos();
        old.discard();
        int wi = p.world().getBiome(pos).getKey().map(k -> Worlds.ofBiome(k.getValue())).orElse(-1);
        if (wi < 0) wi = p.world().random.nextInt(Worlds.ALL.size()); // Nether, End y mundos sin regiones
        if (p.world().getEntitiesByClass(CitizenEntity.class, old.getBoundingBox().expand(24), e -> true).size() >= 8) return;
        CitizenEntity.Role role = old instanceof Monster ? CitizenEntity.Role.VILLANO
                : p.world().random.nextBoolean() ? CitizenEntity.Role.HABITANTE
                : CitizenEntity.Role.values()[p.world().random.nextInt(6)];
        var type = Content.CITIZEN_TYPES.get(Worlds.ALL.get(wi).id() + "_" + role.name().toLowerCase(java.util.Locale.ROOT));
        CitizenEntity fresh = type.create(p.world());
        fresh.refreshPositionAndAngles(old.getX(), old.getY(), old.getZ(), old.getYaw(), 0);
        p.world().spawnEntity(fresh);
    }
}
