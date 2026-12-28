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
import net.minecraft.world.entity.EquipmentSlot;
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
    private static final Map<UUID, Double> CURRENT_SCALE = new HashMap<>();
    private static final ResourceLocation BLOCK_REACH_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "enlarge_block_reach");
    private static final ResourceLocation ENTITY_REACH_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "enlarge_entity_reach");
    private static final ResourceLocation STEP_HEIGHT_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "enlarge_step_height");
    private static final ThreadLocal<Boolean> EXTRA_BLOCK_BREAK = ThreadLocal.withInitial(() -> false);

    private PlayerAbilityHandler() {}

    private static final class PhaseState {
        private final Vec3 safeStartingPosition;
        private Vec3 lastInsideStone;
        private boolean enteredStone;

        private PhaseState(Vec3 safeStartingPosition) {
            this.safeStartingPosition = safeStartingPosition;
        }
    }

    /**
     * Called by MeldIntoStoneSpell on the server. The slight downward movement
     * puts the player's bounding box into the stone floor immediately.
     */
    public static void beginStonePhase(Player player) {
        if (player.level().isClientSide()) return;
        Vec3 safeStart = player.position();
        PhaseState state = new PhaseState(safeStart);
        PHASING.put(player.getUUID(), state);
        player.noPhysics = true;
        player.teleportTo(safeStart.x, safeStart.y - 0.15D, safeStart.z);
        if (intersectsStone(player)) {
            state.enteredStone = true;
            state.lastInsideStone = player.position();
        }
    }

    /**
     * Apply phase collision state before vanilla movement and collision handling.
     * Doing this in Post is too late: the client can resolve block collisions
     * for one tick and then be snapped back, which appears as camera jitter.
     */
    @SubscribeEvent
    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        player.noPhysics = player.hasEffect(ModEffects.STONE_MERGE);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            updateSizeAttributes(player);
            return;
        }

        updateSizeAttributes(player);
        updateStoneMeld(player);

        if (player.tickCount % 5 == 0 && player.hasEffect(ModEffects.SIZE_SHIFT)
                && player.getEffect(ModEffects.SIZE_SHIFT).getAmplifier() == 1) {
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(128.0D))) {
                if (mob.getTarget() == player && outsideReducedDetectionRange(mob, player)) {
                    mob.setTarget(null);
                }
            }
        }
    }

    private static boolean outsideReducedDetectionRange(Mob mob, Player player) {
        double reducedRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE) * 0.30D;
        return mob.distanceToSqr(player) > reducedRange * reducedRange;
    }

    private static void updateSizeAttributes(Player player) {
        MobEffectInstance effect = player.getEffect(ModEffects.SIZE_SHIFT);
        int mode = effect == null ? -1 : effect.getAmplifier();

        // Smoothly interpolate the scale modifier instead of changing size instantly.
        // +1.0 means 2x size; -0.75 means 0.25x size (4 times smaller).
        double targetScale = mode == 0 ? 1.0D : mode == 1 ? -0.75D : 0.0D;
        double currentScale = CURRENT_SCALE.getOrDefault(player.getUUID(), 0.0D);
        currentScale += (targetScale - currentScale) * 0.16D;
        if (Math.abs(targetScale - currentScale) < 0.001D) currentScale = targetScale;
        if (currentScale == 0.0D && mode == -1) CURRENT_SCALE.remove(player.getUUID());
        else CURRENT_SCALE.put(player.getUUID(), currentScale);
        applyModifier(player.getAttribute(Attributes.SCALE), SCALE_MODIFIER, currentScale);

        applyModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MODIFIER,
                mode == 0 ? 0.40D : mode == 1 ? -0.20D : 0.0D);
        applyModifier(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), MINING_MODIFIER,
                mode == 1 ? -0.30D : 0.0D);
        // Enlarged players can reach blocks and entities two blocks farther away.
        applyModifier(player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), BLOCK_REACH_MODIFIER,
                mode == 0 ? 2.0D : 0.0D);
        applyModifier(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), ENTITY_REACH_MODIFIER,
                mode == 0 ? 2.0D : 0.0D);
        // The default step height is 0.6 blocks; +0.4 lets enlarged players step up 1 block.
        applyModifier(player.getAttribute(Attributes.STEP_HEIGHT), STEP_HEIGHT_MODIFIER,
                mode == 0 ? 0.4D : 0.0D);
    }

    private static void applyModifier(AttributeInstance attribute, ResourceLocation id, double amount) {
        if (attribute == null) return;
        attribute.removeModifier(id);
        if (amount != 0.0D) {
            attribute.addTransientModifier(new AttributeModifier(id, amount,
                    id.equals(BLOCK_REACH_MODIFIER) || id.equals(ENTITY_REACH_MODIFIER)
                            || id.equals(STEP_HEIGHT_MODIFIER)
                            ? AttributeModifier.Operation.ADD_VALUE
                            : AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void updateStoneMeld(Player player) {
        UUID id = player.getUUID();
        if (!player.hasEffect(ModEffects.STONE_MERGE)) {
            PhaseState ended = PHASING.remove(id);
            if (ended != null) {
                player.noPhysics = false;
                Vec3 safe = findSafeExit(player, player.position());
                if (safe == null) safe = findSafeExit(player, ended.safeStartingPosition);
                if (safe == null) safe = ended.safeStartingPosition;
                player.teleportTo(safe.x, safe.y, safe.z);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0;
            } else {
                player.noPhysics = false;
            }
            return;
        }

        player.noPhysics = true;
        PhaseState state = PHASING.computeIfAbsent(id, ignored -> new PhaseState(player.position()));
        boolean insideStone = intersectsStone(player);
        boolean insideForbiddenSolid = intersectsForbiddenSolid(player);
        if (insideStone && !insideForbiddenSolid) {
            state.enteredStone = true;
            state.lastInsideStone = player.position();
        } else if (state.enteredStone && state.lastInsideStone != null) {
            // noPhysics is needed to move through stone, so explicitly reject
            // positions intersecting any other solid block.
            Vec3 last = state.lastInsideStone;
            player.teleportTo(last.x, last.y, last.z);
            player.setDeltaMovement(Vec3.ZERO);
        } else {
            // If the player has not entered the stone yet, keep them embedded
            // in the original stone floor rather than allowing an early escape.
            Vec3 start = state.safeStartingPosition;
            player.teleportTo(start.x, start.y - 0.15D, start.z);
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static boolean isPhaseStone(BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                || state.is(net.minecraft.tags.BlockTags.BASE_STONE_NETHER)
                || state.is(net.minecraft.world.level.block.Blocks.COBBLESTONE)
                || state.is(net.minecraft.world.level.block.Blocks.STONE_BRICKS)
                || state.is(net.minecraft.world.level.block.Blocks.NETHERRACK)
                || state.is(net.minecraft.world.level.block.Blocks.END_STONE);
    }

    private static boolean intersectsStone(Player player) {
        AABB box = player.getBoundingBox().inflate(-0.02D);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = player.level().getBlockState(pos);
            if (!isPhaseStone(state)) continue;
            for (AABB shape : state.getCollisionShape(player.level(), pos).toAabbs()) {
                if (shape.move(pos.getX(), pos.getY(), pos.getZ()).intersects(box)) return true;
            }
        }
        return false;
    }

    private static boolean intersectsForbiddenSolid(Player player) {
        AABB box = player.getBoundingBox().inflate(-0.02D);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = player.level().getBlockState(pos);
            if (state.isAir() || isPhaseStone(state)) continue;
            for (AABB shape : state.getCollisionShape(player.level(), pos).toAabbs()) {
                if (shape.move(pos.getX(), pos.getY(), pos.getZ()).intersects(box)) return true;
            }
        }
        return false;
    }

    /**
     * Search outward in expanding horizontal rings and vertical layers.
     * A valid exit needs solid ground and enough collision-free room for the
     * player's current (possibly scaled) hitbox.
     */
    @org.jetbrains.annotations.Nullable
    private static Vec3 findSafeExit(Player player, Vec3 origin) {
        BlockPos center = BlockPos.containing(origin);
        for (int radius = 0; radius <= 32; radius++) {
            for (int dy = -16; dy <= 24; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        BlockPos feet = center.offset(dx, dy, dz);
                        BlockPos floor = feet.below();
                        if (!player.level().getBlockState(floor)
                                .isFaceSturdy(player.level(), floor, Direction.UP)) continue;
                        Vec3 candidate = new Vec3(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
                        AABB moved = player.getBoundingBox().move(candidate.subtract(player.position()));
                        if (player.level().noCollision(player, moved)) return candidate;
                    }
                }
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onMobChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        Entity target = event.getNewAboutToBeSetTarget();
        if (!(target instanceof Player player)) return;
        MobEffectInstance size = player.getEffect(ModEffects.SIZE_SHIFT);
        if (size == null || size.getAmplifier() != 1) return;
        if (outsideReducedDetectionRange(mob, player)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (EXTRA_BLOCK_BREAK.get() || event.isCanceled()) return;
        Player player = event.getPlayer();
        MobEffectInstance size = player.getEffect(ModEffects.SIZE_SHIFT);
        if (size == null || size.getAmplifier() != 0) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BlockState original = event.getState();
        BlockPos origin = event.getPos();
        if (!player.hasCorrectToolForDrops(original, level, origin)) return;

        int extraBroken = 0;
        try {
            EXTRA_BLOCK_BREAK.set(true);
            for (BlockPos candidate : BlockPos.withinManhattan(origin, 1, 1, 1)) {
                if (candidate.equals(origin) || extraBroken >= 3) continue;

                BlockState candidateState = level.getBlockState(candidate);
                if (candidateState.isAir() || candidateState.getBlock() != original.getBlock()) continue;
                if (candidateState.hasBlockEntity()) continue;
                if (!player.hasCorrectToolForDrops(candidateState, level, candidate)) continue;

                // Destroy with normal drops, and apply durability for each
                // additional block just as if it had been mined with the tool.
                if (level.destroyBlock(candidate, true, player)) {
                    extraBroken++;
                    player.getMainHandItem().hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                }
            }
        } finally {
            EXTRA_BLOCK_BREAK.set(false);
        }
    }
}
