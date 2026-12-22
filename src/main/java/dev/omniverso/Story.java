package dev.omniverso;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import java.util.*;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** Historia, misiones, crisis, eventos y finales. El progreso se guarda por jugador. */
public final class Story {
    private static final int QUESTS_PER_FRAGMENT = 3;
    private static final String[] CHAPTERS = {
            "La primera grieta se abrió bajo una alfombra: la cuerda del mundo se estaba acabando.",
            "Los corredores dicen que la meta se mueve. Alguien está doblando los caminos.",
            "Las islas se separan: sin calma, el archipiélago se deshace.",
            "Una vela se apagó y con ella un nombre. Hay que recordarlo.",
            "Un engranaje olvidado vuelve a girar. El Vacío también lo oyó.",
            "El arrecife susurra coordenadas de un lugar que no existe todavía.",
            "Los clanes juran junto a las piedras no volver a pelear solos.",
            "Fuego y agua sostienen juntos la presa que contiene la grieta.",
            "Las pesadillas confiesan: ellas también tienen miedo del Vacío.",
            "El último conjuro necesita quince voces.",
            "Ser héroe aquí significa sostener la puerta para los demás.",
            "La receta del origen lleva un ingrediente de cada mundo.",
            "Desde abajo, la grieta se ve como una costura. Se puede coser.",
            "El cristal de salto apunta al centro de todo.",
            "La expedición termina donde empezó: en casa."};

    static final class Progress {
        final int[] quests = new int[32];
        int reputation, type = -1, world, target, need, done;
        String ending = "";
    }

    static final class State extends PersistentState {
        final Map<UUID, Progress> players = new HashMap<>();

        static State read(NbtCompound nbt) {
            State s = new State();
            NbtCompound all = nbt.getCompound("players");
            for (String key : all.getKeys()) {
                NbtCompound n = all.getCompound(key);
                Progress p = new Progress();
                int[] q = n.getIntArray("quests");
                System.arraycopy(q, 0, p.quests, 0, Math.min(q.length, p.quests.length));
                p.reputation = n.getInt("rep"); p.type = n.getInt("type"); p.world = n.getInt("world");
                p.target = n.getInt("target"); p.need = n.getInt("need"); p.done = n.getInt("done");
                p.ending = n.getString("ending");
                s.players.put(UUID.fromString(key), p);
            }
            return s;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt) {
            NbtCompound all = new NbtCompound();
            players.forEach((id, p) -> {
                NbtCompound n = new NbtCompound();
                n.putIntArray("quests", p.quests);
                n.putInt("rep", p.reputation); n.putInt("type", p.type); n.putInt("world", p.world);
                n.putInt("target", p.target); n.putInt("need", p.need); n.putInt("done", p.done);
                n.putString("ending", p.ending);
                all.put(id.toString(), n);
            });
            nbt.put("players", all);
            return nbt;
        }
    }

    private record Crisis(CitizenEntity boss, ServerBossBar bar, UUID player, long deadline) {}
    private static final List<Crisis> CRISES = new ArrayList<>();
    private static final Map<UUID, Long> LAST_HEARD = new HashMap<>();

    private static State state(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(State::read, State::new, "omniverso_story");
    }

    private static Progress progress(ServerPlayerEntity player) {
        State s = state(player.getServer());
        s.markDirty();
        return s.players.computeIfAbsent(player.getUuid(), k -> new Progress());
    }

    /** Limita las charlas de NPC a una cada 10 s por jugador. */
    static boolean mayHear(ServerPlayerEntity p) {
        long now = p.getServerWorld().getTime();
        Long last = LAST_HEARD.get(p.getUuid());
        if (last != null && now - last < 200 && now >= last) return false;
        LAST_HEARD.put(p.getUuid(), now);
        return true;
    }

    private static Text msg(String text, Formatting color) { return Text.literal(text).formatted(color); }
    private static String worldName(int i) { return Worlds.ALL.get(i).name(); }

    private static int fragments(Progress p) {
        int n = 0;
        for (int i = 0; i < Worlds.ALL.size(); i++) if (p.quests[i] >= QUESTS_PER_FRAGMENT) n++;
        return n;
    }

    private static String describe(Progress p) {
        return switch (p.type) {
            case 0 -> "Derrota villanos de " + worldName(p.target) + " (" + p.done + "/" + p.need + ")";
            case 1 -> "Trae " + p.need + " de comida de " + worldName(p.target) + " (búscala en cofres, habitantes o mercaderes)";
            case 2 -> "Visita " + worldName(p.target) + " (usa /omniverso localizar " + Worlds.ALL.get(p.target).id() + ")";
            default -> "Sin misión: habla con un Guía";
        };
    }

    /** Clic en un guía: entrega la misión activa o genera una nueva. */
    static void quest(ServerPlayerEntity player, int guideWorld) {
        Progress p = progress(player);
        if (p.type == 1) {
            var food = Content.ITEMS.get(Worlds.ALL.get(p.target).id() + "_comida");
            if (player.getInventory().count(food) >= p.need) {
                player.getInventory().remove(s -> s.isOf(food), p.need, player.playerScreenHandler.getCraftingInput());
                complete(player, p);
                return;
            }
        }
        if (p.type >= 0) {
            player.sendMessage(msg("Misión en curso: " + describe(p), Formatting.YELLOW));
            return;
        }
        var random = player.getRandom();
        p.type = random.nextInt(3);
        p.world = guideWorld;
        p.target = p.type == 2 ? (guideWorld + 1 + random.nextInt(Worlds.ALL.size() - 1)) % Worlds.ALL.size() : guideWorld;
        p.need = p.type == 0 ? 2 + random.nextInt(3) : p.type == 1 ? 2 : 1;
        p.done = 0;
        player.sendMessage(msg("Nueva misión de " + worldName(guideWorld) + ": " + describe(p), Formatting.GREEN));
    }

    private static void complete(ServerPlayerEntity player, Progress p) {
        int world = p.world;
        p.type = -1;
        p.quests[world]++;
        p.reputation += 5;
        player.giveItemStack(new ItemStack(Content.FICHA, 4));
        player.sendMessage(msg("Misión cumplida. +4 fichas, reputación " + p.reputation, Formatting.GOLD));
        if (p.quests[world] == QUESTS_PER_FRAGMENT) {
            player.giveItemStack(new ItemStack(Content.ITEMS.get(Worlds.ALL.get(world).id() + "_reliquia")));
            player.sendMessage(msg("Fragmento de " + worldName(world) + " (" + fragments(p) + "/15): " + CHAPTERS[world % CHAPTERS.length], Formatting.LIGHT_PURPLE));
        }
    }

    static void onKill(ServerPlayerEntity player, CitizenEntity victim) {
        Progress p = progress(player);
        boolean villain = victim.role() == CitizenEntity.Role.VILLANO;
        p.reputation += villain ? 1 : -5;
        if (villain && p.type == 0 && victim.worldIndex() == p.target && ++p.done >= p.need) complete(player, p);
        CRISES.removeIf(c -> {
            if (c.boss() != victim) return false;
            c.bar().clearPlayers();
            p.reputation += 10;
            player.giveItemStack(new ItemStack(Content.FICHA, 16));
            player.giveItemStack(new ItemStack(Content.ITEMS.get(Worlds.ALL.get(victim.worldIndex()).id() + "_poder")));
            player.sendMessage(msg("Crisis omniversal sellada.", Formatting.GOLD));
            return true;
        });
    }

    static void showStatus(ServerPlayerEntity player) {
        Progress p = progress(player);
        player.sendMessage(msg("== Códice del Omniverso ==", Formatting.DARK_PURPLE));
        player.sendMessage(Text.literal("Fragmentos: " + fragments(p) + "/15 · Reputación: " + p.reputation));
        player.sendMessage(Text.literal(describe(p)));
        if (!p.ending.isEmpty()) player.sendMessage(msg("Final alcanzado: " + p.ending, Formatting.GOLD));
        player.sendMessage(msg("Finales (/omniverso final <nombre>): sellar (12 fragmentos), unir (12 y reputación 50), "
                + "sombra (5 y reputación -30), reiniciar (15)", Formatting.GRAY));
    }

    private static void ending(ServerPlayerEntity player, String name) {
        Progress p = progress(player);
        int f = fragments(p);
        String text = switch (name) {
            case "sellar" -> f >= 12 ? "Coses la grieta. Cada mundo sigue su camino, a salvo." : null;
            case "unir" -> f >= 12 && p.reputation >= 50 ? "Los quince mundos forman una sola ciudad de puentes." : null;
            case "sombra" -> f >= 5 && p.reputation <= -30 ? "El Vacío te acepta como su heraldo." : null;
            case "reiniciar" -> f >= 15 ? "Das cuerda al universo. Todo vuelve a empezar, contigo dentro." : null;
            default -> null;
        };
        if (text == null) {
            player.sendMessage(msg("Todavía no cumples las condiciones de ese final.", Formatting.RED));
            return;
        }
        player.sendMessage(msg("FINAL " + name.toUpperCase(Locale.ROOT) + ": " + text, Formatting.GOLD));
        p.ending = name;
        if (name.equals("reiniciar")) { Arrays.fill(p.quests, 0); p.type = -1; p.reputation = 0; }
    }

    private static CitizenEntity spawnVillain(ServerWorld world, BlockPos around, int wi) {
        int x = around.getX() + world.random.nextBetween(8, 16) * (world.random.nextBoolean() ? 1 : -1);
        int z = around.getZ() + world.random.nextBetween(8, 16) * (world.random.nextBoolean() ? 1 : -1);
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        BlockPos pos = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return Content.CITIZEN_TYPES.get(Worlds.ALL.get(wi).id() + "_villano").spawn(world, pos, SpawnReason.EVENT);
    }

    static boolean startEvent(ServerPlayerEntity player, int kind) {
        ServerWorld world = player.getServerWorld();
        int wi = world.getBiome(player.getBlockPos()).getKey().map(k -> Worlds.ofBiome(k.getValue())).orElse(-1);
        if (wi < 0) wi = world.random.nextInt(Worlds.ALL.size());
        switch (kind) {
            case 0 -> {
                player.sendMessage(msg("Evento: ¡invasión en " + worldName(wi) + "!", Formatting.RED));
                for (int i = 0; i < 4; i++) spawnVillain(world, player.getBlockPos(), wi);
            }
            case 1 -> {
                player.sendMessage(msg("Evento: lluvia de fichas.", Formatting.YELLOW));
                for (int i = 0; i < 6; i++) player.dropStack(new ItemStack(Content.FICHA), 2.5f);
            }
            case 2 -> {
                player.sendMessage(msg("Evento: día de carreras. Turbo durante 2 minutos.", Formatting.AQUA));
                player.addStatusEffect(new StatusEffectInstance(Content.TURBO, 2400, 0));
            }
            default -> {
                CitizenEntity boss = spawnVillain(world, player.getBlockPos(), wi);
                if (boss == null) return false;
                boss.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(120);
                boss.setHealth(120);
                boss.setPersistent();
                boss.setCustomName(Text.literal("Devorador del Vacío"));
                boss.setCustomNameVisible(true);
                boss.setTarget(player);
                ServerBossBar bar = new ServerBossBar(Text.literal("Crisis omniversal"), BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);
                bar.addPlayer(player);
                CRISES.add(new Crisis(boss, bar, player.getUuid(), world.getTime() + 6000));
                player.sendMessage(msg("CRISIS OMNIVERSAL: derrota al Devorador en 5 minutos.", Formatting.DARK_PURPLE));
            }
        }
        return true;
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) return;
        CRISES.removeIf(c -> {
            c.bar().setPercent(Math.max(0, c.boss().getHealth() / c.boss().getMaxHealth()));
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(c.player());
            boolean expired = player == null || c.boss().getWorld().getTime() > c.deadline();
            if (!expired && c.boss().isAlive() && !c.boss().isRemoved()) return false;
            if (expired && player != null) {
                progress(player).reputation -= 5;
                player.sendMessage(msg("El Devorador escapó. Reputación -5.", Formatting.RED));
            }
            if (expired) c.boss().discard();
            c.bar().clearPlayers();
            return true;
        });
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            Progress p = state(server).players.get(player.getUuid());
            if (p != null && p.type == 2 && player.getWorld().getRegistryKey() == World.OVERWORLD) {
                int wi = player.getWorld().getBiome(player.getBlockPos()).getKey().map(k -> Worlds.ofBiome(k.getValue())).orElse(-1);
                if (wi == p.target) complete(player, progress(player));
            }
            if (server.getTicks() % (Config.eventMinutes * 1200) == 0 && !player.isSpectator()
                    && player.getWorld().getRegistryKey() == World.OVERWORLD) {
                startEvent(player, player.getRandom().nextInt(4));
            }
        }
    }

    private static int locate(ServerCommandSource source, String id, boolean teleport) {
        int wi = Worlds.indexOf(id);
        if (wi < 0) { source.sendError(Text.literal("Mundo desconocido: " + id)); return 0; }
        var found = source.getServer().getOverworld().locateBiome(
                e -> e.getKey().map(k -> Worlds.ofBiome(k.getValue()) == wi).orElse(false),
                BlockPos.ofFloored(source.getPosition()), 6400, 64, 64);
        if (found == null) { source.sendError(Text.literal("No hay regiones de ese mundo a menos de 6400 bloques.")); return 0; }
        BlockPos pos = found.getFirst();
        source.sendFeedback(() -> Text.literal(worldName(wi) + " en x=" + pos.getX() + " z=" + pos.getZ()), false);
        ServerPlayerEntity player = source.getPlayer();
        if (teleport && player != null) {
            ServerWorld world = source.getServer().getOverworld();
            world.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, pos.getX(), pos.getZ());
            player.teleport(world, pos.getX() + 0.5, y + 1, pos.getZ() + 0.5, player.getYaw(), player.getPitch());
        }
        return 1;
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Story::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { CRISES.clear(); LAST_HEARD.clear(); });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            var worldArg = argument("mundo", StringArgumentType.word())
                    .suggests((c, b) -> CommandSource.suggestMatching(Worlds.ALL.stream().map(Worlds.World::id), b));
            var tpArg = argument("mundo", StringArgumentType.word())
                    .suggests((c, b) -> CommandSource.suggestMatching(Worlds.ALL.stream().map(Worlds.World::id), b));
            dispatcher.register(literal("omniverso")
                    .then(literal("estado").executes(c -> { showStatus(c.getSource().getPlayerOrThrow()); return 1; }))
                    .then(literal("localizar").then(worldArg.executes(c ->
                            locate(c.getSource(), StringArgumentType.getString(c, "mundo"), false))))
                    .then(literal("viajar").requires(s -> s.hasPermissionLevel(2)).then(tpArg.executes(c ->
                            locate(c.getSource(), StringArgumentType.getString(c, "mundo"), true))))
                    .then(literal("crisis").requires(s -> s.hasPermissionLevel(2)).executes(c ->
                            startEvent(c.getSource().getPlayerOrThrow(), 3) ? 1 : 0))
                    .then(literal("final").then(argument("nombre", StringArgumentType.word())
                            .suggests((c, b) -> CommandSource.suggestMatching(List.of("sellar", "unir", "sombra", "reiniciar"), b))
                            .executes(c -> { ending(c.getSource().getPlayerOrThrow(), StringArgumentType.getString(c, "nombre")); return 1; }))));
        });
    }
}
