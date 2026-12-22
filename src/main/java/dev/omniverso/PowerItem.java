package dev.omniverso;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class PowerItem extends Item {
    private final String power;

    public PowerItem(String power) {
        super(new Settings().maxCount(1));
        this.power = power;
    }

    private static void effect(PlayerEntity p, StatusEffect e, int seconds, int level) {
        p.addStatusEffect(new StatusEffectInstance(e, seconds * 20, level));
    }

    private static void push(PlayerEntity p, Vec3d v) {
        p.addVelocity(v.x, v.y, v.z);
        p.velocityModified = true;
        p.fallDistance = 0;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity p, Hand hand) {
        ItemStack stack = p.getStackInHand(hand);
        if (world.isClient) return TypedActionResult.success(stack);
        Vec3d look = p.getRotationVector();
        switch (power) {
            case "jump" -> { push(p, new Vec3d(0, 1.1, 0)); effect(p, StatusEffects.SLOW_FALLING, 5, 0); }
            case "dash" -> { push(p, new Vec3d(look.x * 2.2, 0.3, look.z * 2.2)); effect(p, Content.TURBO, 8, 0); }
            case "heal" -> { p.heal(10); effect(p, Content.CHISPA, 20, 0); }
            case "night" -> effect(p, StatusEffects.NIGHT_VISION, 120, 0);
            case "magnet" -> world.getEntitiesByClass(ItemEntity.class, p.getBoundingBox().expand(16), e -> true)
                    .forEach(e -> e.refreshPositionAfterTeleport(p.getX(), p.getY(), p.getZ()));
            case "breath" -> { effect(p, StatusEffects.WATER_BREATHING, 120, 0); effect(p, StatusEffects.DOLPHINS_GRACE, 60, 0); }
            case "strength" -> effect(p, StatusEffects.STRENGTH, 30, 1);
            case "fire" -> { effect(p, StatusEffects.FIRE_RESISTANCE, 60, 0); p.getWorld().getOtherEntities(p, p.getBoundingBox().expand(5),
                    e -> e instanceof CitizenEntity c && c.role() == CitizenEntity.Role.VILLANO).forEach(e -> e.setOnFireFor(6)); }
            case "invisible" -> effect(p, StatusEffects.INVISIBILITY, 30, 0);
            case "spell" -> {
                HitResult hit = p.raycast(32, 0, false);
                if (hit.getType() == HitResult.Type.MISS) return TypedActionResult.fail(stack);
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                bolt.refreshPositionAfterTeleport(hit.getPos());
                world.spawnEntity(bolt);
            }
            case "elastic" -> {
                HitResult hit = p.raycast(32, 0, false);
                if (hit.getType() == HitResult.Type.MISS) return TypedActionResult.fail(stack);
                Vec3d d = hit.getPos().subtract(p.getPos());
                push(p, d.multiply(0.14).add(0, 0.35, 0));
                effect(p, StatusEffects.SLOW_FALLING, 4, 0);
            }
            case "speed" -> { effect(p, StatusEffects.SPEED, 30, 1); effect(p, StatusEffects.HASTE, 30, 1); }
            case "tiny" -> { effect(p, StatusEffects.SPEED, 20, 0); effect(p, StatusEffects.JUMP_BOOST, 20, 3); effect(p, StatusEffects.SLOW_FALLING, 20, 0); }
            case "float" -> { effect(p, StatusEffects.LEVITATION, 3, 1); effect(p, StatusEffects.SLOW_FALLING, 15, 0); }
            default -> { push(p, look.multiply(1.2).add(0, 0.6, 0)); effect(p, StatusEffects.SLOW_FALLING, 15, 0); }
        }
        ((ServerWorld) world).playSound(null, p.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.5f, 1.2f);
        p.getItemCooldownManager().set(this, 160);
        return TypedActionResult.success(stack);
    }
}
