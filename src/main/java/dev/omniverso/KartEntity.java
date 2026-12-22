package dev.omniverso;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Vehículo: clic para subir, W/S y ratón para conducir, golpe agachado para recogerlo. */
public class KartEntity extends PathAwareEntity {
    public static final String[] COLORS = {"rojo", "azul", "verde", "dorado"};
    private static final TrackedData<Integer> COLOR = DataTracker.registerData(KartEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public KartEntity(EntityType<? extends KartEntity> type, World world) {
        super(type, world);
        setStepHeight(1.0f);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.45);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(COLOR, 0);
    }

    public int color() { return Math.floorMod(dataTracker.get(COLOR), COLORS.length); }
    public void setColor(int c) { dataTracker.set(COLOR, c); }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hasPassengers() || player.isSneaking()) return ActionResult.PASS;
        if (!getWorld().isClient) player.startRiding(this);
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof PlayerEntity p ? p : null;
    }

    @Override
    protected void tickControlled(PlayerEntity driver, Vec3d input) {
        super.tickControlled(driver, input);
        setRotation(driver.getYaw(), 0);
        prevYaw = bodyYaw = headYaw = getYaw();
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity driver, Vec3d input) {
        return new Vec3d(0, 0, driver.forwardSpeed > 0 ? 1 : driver.forwardSpeed < 0 ? -0.4 : 0);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity driver) {
        float speed = (float) getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        return driver.hasStatusEffect(Content.TURBO) ? speed * 1.5f : speed;
    }

    @Override
    public double getMountedHeightOffset() { return 0.3; }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof PlayerEntity p && p.isSneaking() && !hasPassengers()) {
            if (!getWorld().isClient && isAlive()) {
                dropStack(new ItemStack(Content.ITEMS.get("kart_" + COLORS[color()])));
                discard();
            }
            return true;
        }
        return super.damage(source, amount);
    }

    @Override
    public boolean handleFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) { super.writeCustomDataToNbt(nbt); nbt.putInt("Color", color()); }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) { super.readCustomDataFromNbt(nbt); setColor(nbt.getInt("Color")); }
}
