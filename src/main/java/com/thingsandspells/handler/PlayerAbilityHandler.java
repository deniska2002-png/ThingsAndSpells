package com.thingsandspells.handler;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = ThingsAndSpells.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class PlayerAbilityHandler {
    private static final ResourceLocation SCALE_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "size_scale");
    private static final ResourceLocation SPEED_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "size_speed");
    private static final ResourceLocation MINING_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "small_mining_speed");
    private static final Map<UUID, PhaseState> PHASING = new HashMap<>();
    private static final ThreadLocal<Boolean> EXTRA_BLOCK_BREAK = ThreadLocal.withInitial(() -> false);

    private PlayerAbilityHandler() {}

    private static final class PhaseState {
        private Vec3 lastInsideStone;
        private boolean enteredStone;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            updateNoPhysics(player);
            return;
        }

        updateSizeAttributes(player);
        updateStoneMeld(player);

        if (player.tickCount % 10 == 0 && player.hasEffect(ModEffects.SIZE_SHIFT)
                && player.getEffect(ModEffects.SIZE_SHIFT).getAmplifier() == 1) {
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64.0D))) {
                if (mob.getTarget() == player) {
                    double reducedRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE) * 0.30D;
                    if (mob.distanceToSqr(player) > reducedRange * reducedRange) {
                        mob.setTarget(null);
                    }
                }
            }
        }
    }

    private static void updateNoPhysics(Player player) {
        // The client must mirror the no-clip state too, otherwise local movement
        // still collides with stone even though the server allows phasing.
        player.setNoPhysics(player.hasEffect(ModEffects.STONE_MERGE));
    }

    private static void updateSizeAttributes(Player player) {
        MobEffectInstance effect = player.getEffect(ModEffects.SIZE_SHIFT);
        int mode = effect == null ? -1 : effect.getAmplifier();
        applyModifier(player.getAttribute(Attributes.SCALE), SCALE_MODIFIER,
                mode == 0 ? 1.0D : mode == 1 ? -0.5D : 0.0D);
        applyModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MODIFIER,
                mode == 0 ? 0.40D : mode == 1 ? -0.20D : 0.0D);
        applyModifier(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), MINING_MODIFIER,
                mode == 1 ? -0.30D : 0.0D);
    }

    private static void applyModifier(AttributeInstance attribute, ResourceLocation id, double amount) {
        if (attribute == null) return;
        attribute.removeModifier(id);
        if (amount != 0.0D) {
            attribute.addTransientModifier(new AttributeModifier(id, amount,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void updateStoneMeld(Player player) {
        UUID id = player.getUUID();
        if (!player.hasEffect(ModEffects.STONE_MERGE)) {
            PhaseState ended = PHASING.remove(id);
            if (ended != null) {
                player.setNoPhysics(false);
                Vec3 safe = findSafeExit(player, player.position());
                player.teleportTo(safe.x, safe.y, safe.z);
                player.setDeltaMovement(Vec3.ZERO);
            }
            return;
        }

        player.setNoPhysics(true);
        PhaseState state = PHASING.computeIfAbsent(id, ignored -> new PhaseState());
        if (intersectsStone(player)) {
            state.enteredStone = true;
            state.lastInsideStone = player.position();
        } else if (state.enteredStone && state.lastInsideStone != null) {
            Vec3 last = state.lastInsideStone;
            player.teleportTo(last.x, last.y, last.z);
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static boolean intersectsStone(Player player) {
        AABB box = player.getBoundingBox().inflate(-0.02D);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = player.level().getBlockState(pos);
            if (state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                    || state.is(net.minecraft.world.level.block.Blocks.COBBLESTONE)
                    || state.is(net.minecraft.world.level.block.Blocks.STONE_BRICKS)
                    || state.is(net.minecraft.world.level.block.Blocks.NETHERRACK)
                    || state.is(net.minecraft.world.level.block.Blocks.END_STONE)) {
                if (!state.getCollisionShape(player.level(), pos).isEmpty()) return true;
            }
        }
        return false;
    }

    private static Vec3 findSafeExit(Player player, Vec3 origin) {
        BlockPos center = BlockPos.containing(origin);
        for (int radius = 0; radius <= 10; radius++) {
            for (int dy = -4; dy <= 6; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        BlockPos feet = center.offset(dx, dy, dz);
                        BlockPos floor = feet.below();
                        if (!player.level().getBlockState(floor).isFaceSturdy(player.level(), floor, Direction.UP)) continue;
                        Vec3 candidate = new Vec3(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
                        AABB moved = player.getBoundingBox().move(candidate.subtract(player.position()));
                        if (player.level().noCollision(player, moved)) return candidate;
                    }
                }
            }
        }
        return origin;
    }

    @SubscribeEvent
    public static void onMobChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        Entity target = event.getNewAboutToBeSetTarget();
        if (!(target instanceof Player player)) return;
        MobEffectInstance size = player.getEffect(ModEffects.SIZE_SHIFT);
        if (size == null || size.getAmplifier() != 1) return;
        double reducedRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE) * 0.30D;
        if (mob.distanceToSqr(player) > reducedRange * reducedRange) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (EXTRA_BLOCK_BREAK.get() || event.isCanceled()) return;
        Player player = event.getPlayer();
        if (!player.hasEffect(ModEffects.SIZE_SHIFT) || player.getEffect(ModEffects.SIZE_SHIFT).getAmplifier() != 0) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BlockState original = event.getState();
        if (!player.hasCorrectToolForDrops(original, level, event.getPos())) return;

        BlockPos origin = event.getPos();
        int broken = 0;
        try {
            EXTRA_BLOCK_BREAK.set(true);
            for (BlockPos candidate : BlockPos.withinManhattan(origin, 1, 1, 1)) {
                if (candidate.equals(origin) || broken >= 3) continue;
                BlockState state = level.getBlockState(candidate);
                if (state.isAir() || !state.is(original.getBlock())) continue;
                if (!player.hasCorrectToolForDrops(state, level, candidate)) continue;
                if (!level.getBlockState(candidate).getFluidState().isEmpty()) continue;
                if (level.destroyBlock(candidate, true, player)) broken++;
            }
        } finally {
            EXTRA_BLOCK_BREAK.set(false);
        }
    }
}
