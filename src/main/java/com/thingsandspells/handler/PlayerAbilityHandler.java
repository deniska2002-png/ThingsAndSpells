package com.thingsandspells.handler;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.registry.ModEffects;
import net.minecraft.core.BlockPos;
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
    private static final Map<UUID, Double> CURRENT_SCALE = new HashMap<>();
    private static final ResourceLocation BLOCK_REACH_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "enlarge_block_reach");
    private static final ResourceLocation ENTITY_REACH_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "enlarge_entity_reach");
    private static final ResourceLocation STEP_HEIGHT_MODIFIER = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "enlarge_step_height");
    private static final ThreadLocal<Boolean> EXTRA_BLOCK_BREAK = ThreadLocal.withInitial(() -> false);

    private PlayerAbilityHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            updateSizeAttributes(player);
            return;
        }

        updateSizeAttributes(player);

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
                if (candidate.equals(origin) || extraBroken >= 4) continue;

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
