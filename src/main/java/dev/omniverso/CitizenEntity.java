package dev.omniverso;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

/** Habitante de un mundo. El mundo y el rol salen de su tipo de entidad. */
public class CitizenEntity extends PathAwareEntity {
    public enum Role { GUIA, MERCADER, CONSTRUCTOR, GUARDIAN, EXPLORADOR, HABITANTE, VILLANO }

    private int talkCooldown = 200 + random.nextInt(800);
    private BlockPos buildSite;
    private int buildStep;
    private boolean built;

    public CitizenEntity(EntityType<? extends CitizenEntity> type, World world) {
        super(type, world);
    }

    // initGoals se llama desde el constructor de MobEntity: se deriva del tipo, que ya existe.
    public Content.Kind kind() { return Content.CITIZENS.get(getType()); }
    public Role role() { return kind().role(); }
    public int worldIndex() { return kind().world(); }

    public static DefaultAttributeContainer.Builder attributes(Role role) {
        boolean tough = role == Role.GUARDIAN || role == Role.VILLANO;
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, tough ? 28 : 20)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, role == Role.EXPLORADOR ? 0.3 : 0.25)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, role == Role.GUARDIAN ? 5 : 3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 20);
    }

    @Override
    protected void initGoals() {
        Role role = role();
        goalSelector.add(0, new SwimGoal(this));
        if (role == Role.GUARDIAN || role == Role.VILLANO) {
            goalSelector.add(2, new MeleeAttackGoal(this, 1.1, true));
            targetSelector.add(1, new RevengeGoal(this));
        } else {
            goalSelector.add(2, new EscapeDangerGoal(this, 1.4));
        }
        if (role == Role.VILLANO) {
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
            targetSelector.add(3, new ActiveTargetGoal<>(this, CitizenEntity.class, 20, true, false,
                    e -> e instanceof CitizenEntity c && c.role() != Role.VILLANO && c.worldIndex() != worldIndex()));
        } else if (role == Role.GUARDIAN) {
            targetSelector.add(2, new ActiveTargetGoal<>(this, CitizenEntity.class, 10, true, false,
                    e -> e instanceof CitizenEntity c && c.role() == Role.VILLANO));
        }
        goalSelector.add(5, new WanderAroundFarGoal(this, role == Role.EXPLORADOR ? 1.1 : 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8));
        goalSelector.add(7, new LookAroundGoal(this));
    }

    @Override
    protected boolean isDisallowedInPeaceful() { return role() == Role.VILLANO; }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) { return role() == Role.VILLANO; }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (--talkCooldown <= 0) {
            talkCooldown = 600 + random.nextInt(900);
            if (Config.citizensTalk) talk();
        }
        if (role() == Role.CONSTRUCTOR && !built && age % 20 == 0 && Config.citizensBuild) buildTick();
    }

    private static final String[] FRIENDLY = {"¿Viste la grieta de anoche?", "Hoy hay buen ambiente por aquí.",
            "Guardo fichas por si hay crisis.", "Dicen que el Códice lo cuenta todo.", "¿Construimos algo juntos?"};
    private static final String[] RIVAL = {"Este no es tu mundo.", "Nuestra facción llegó primero.",
            "Tregua... por ahora.", "No toques nuestros fragmentos."};

    private void talk() {
        var near = getWorld().getEntitiesByClass(CitizenEntity.class, getBoundingBox().expand(8), c -> c != this);
        if (near.isEmpty()) return;
        CitizenEntity other = near.get(random.nextInt(near.size()));
        getLookControl().lookAt(other, 30, 30);
        String[] lines = other.worldIndex() == worldIndex() ? FRIENDLY : RIVAL;
        Text msg = Text.empty().append(getDisplayName().copy().formatted(Formatting.AQUA))
                .append(" a ").append(other.getDisplayName()).append(": " + lines[random.nextInt(lines.length)]);
        for (PlayerEntity p : getWorld().getPlayers()) {
            if (p.squaredDistanceTo(this) < 100 && p instanceof ServerPlayerEntity sp && Story.mayHear(sp)) sp.sendMessage(msg, true);
        }
    }

    /** Refugio 5x5 puesto bloque a bloque; solo ocupa huecos. */
    private void buildTick() {
        if (!getWorld().getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return;
        if (buildSite == null) {
            if (random.nextInt(60) != 0 || !isOnGround()) return;
            buildSite = getBlockPos().add(3, 0, 3);
        }
        var block = Content.BLOCKS.get(Worlds.ALL.get(worldIndex()).id() + "_ladrillo").getDefaultState();
        int i = 0;
        for (int y = 0; y < 4; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean wall = y < 3 && (Math.abs(x) == 2 || Math.abs(z) == 2) && !(x == 0 && z == 2 && y < 2);
            if (!(wall || y == 3)) continue;
            if (i++ < buildStep) continue;
            BlockPos pos = buildSite.add(x, y, z);
            buildStep++;
            if (getWorld().getBlockState(pos).isAir() && getWorld().getOtherEntities(null, new net.minecraft.util.math.Box(pos)).isEmpty()) {
                getWorld().setBlockState(pos, block);
                swingHand(Hand.MAIN_HAND);
                return;
            }
        }
        built = true;
        if (getWorld().getBlockState(buildSite).isAir()) getWorld().setBlockState(buildSite, Blocks.LANTERN.getDefaultState());
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || role() == Role.VILLANO) return super.interactMob(player, hand);
        if (player.getStackInHand(hand).getItem() instanceof net.minecraft.item.SpawnEggItem) return super.interactMob(player, hand);
        if (player instanceof ServerPlayerEntity sp) {
            switch (role()) {
                case GUIA -> Story.quest(sp, worldIndex());
                case MERCADER -> trade(sp);
                default -> say(sp, FRIENDLY[random.nextInt(FRIENDLY.length)]);
            }
        }
        return ActionResult.success(getWorld().isClient);
    }

    private void say(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.empty().append(getDisplayName().copy().formatted(Formatting.GOLD)).append(": " + text));
    }

    private void trade(ServerPlayerEntity player) {
        ItemStack held = player.getMainHandStack();
        if (!held.isOf(Content.FICHA)) {
            say(player, "Ofréceme fichas en la mano: 1-9 compra comida, 10-15 un arma, 16 o más un emblema de poder.");
            return;
        }
        String world = Worlds.ALL.get(worldIndex()).id();
        int cost = held.getCount() >= 16 ? 16 : held.getCount() >= 10 ? 10 : 1;
        String item = cost == 16 ? "_poder" : cost == 10 ? "_arma" : "_comida";
        held.decrement(cost);
        player.giveItemStack(new ItemStack(Content.ITEMS.get(world + item)));
        say(player, "Trato hecho.");
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getWorld() instanceof ServerWorld && source.getAttacker() instanceof ServerPlayerEntity player) {
            Story.onKill(player, this);
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        if (!causedByPlayer) return;
        if (role() == Role.VILLANO) dropStack(new ItemStack(Content.FICHA, 1 + random.nextInt(3)));
        if (random.nextInt(4) == 0) dropItem(Content.ITEMS.get(Worlds.ALL.get(worldIndex()).id() + "_comida"));
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Built", built);
        nbt.putInt("BuildStep", buildStep);
        if (buildSite != null) nbt.putLong("BuildSite", buildSite.asLong());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        built = nbt.getBoolean("Built");
        buildStep = nbt.getInt("BuildStep");
        if (nbt.contains("BuildSite")) buildSite = BlockPos.fromLong(nbt.getLong("BuildSite"));
    }
}
