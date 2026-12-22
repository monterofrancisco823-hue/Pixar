package dev.omniverso;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Items {
    public static class Weapon extends SwordItem {
        private final int world;
        public Weapon(int world) {
            super(ToolMaterials.IRON, 3 + world % 3, -2.6f + (world % 4) * 0.2f, new Item.Settings());
            this.world = world;
        }
        @Override
        public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            switch (world % 4) {
                case 0 -> target.takeKnockback(1.2, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
                case 1 -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
                case 2 -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 0));
                default -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100, 0));
            }
            return super.postHit(stack, target, attacker);
        }
    }

    public static class Kart extends Item {
        private final int color;
        public Kart(int color) { super(new Item.Settings().maxCount(1)); this.color = color; }
        @Override
        public ActionResult useOnBlock(ItemUsageContext ctx) {
            World world = ctx.getWorld();
            if (world.isClient) return ActionResult.SUCCESS;
            BlockPos pos = ctx.getBlockPos().offset(ctx.getSide());
            KartEntity kart = Content.KART.create(world);
            kart.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ctx.getPlayerYaw(), 0);
            if (!world.isSpaceEmpty(kart)) return ActionResult.FAIL;
            kart.setColor(color);
            world.spawnEntity(kart);
            ctx.getStack().decrement(1);
            return ActionResult.CONSUME;
        }
    }

    public static class Codex extends Item {
        public Codex() { super(new Item.Settings().maxCount(1)); }
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            if (user instanceof ServerPlayerEntity p) Story.showStatus(p);
            return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
        }
    }
}
