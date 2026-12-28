
package com.thingsandspells.handler;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "thingsandspells")
public class TectonicLeapHandler {

    private static final Map<UUID, LeapData> ACTIVE_LEAPS =
            new ConcurrentHashMap<>();

    private static class LeapData {
        private final int level;
        private boolean airborne;

        private LeapData(int level) {
            this.level = level;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        LeapData data = ACTIVE_LEAPS.get(player.getUUID());

        if (data == null) {
            return;
        }

        player.resetFallDistance();

        if (!player.onGround()) {
            data.airborne = true;
        }

        if (!data.airborne) {
            return;
        }

        boolean landed = player.onGround();
        boolean hitWall = player.horizontalCollision;
        boolean hitCeiling = player.verticalCollision && !landed;

        if (landed || hitWall || hitCeiling) {
            finishLeap(player, data, hitWall, hitCeiling);
        }
    }

    public static void startLeap(ServerPlayer player, int level) {
        ACTIVE_LEAPS.put(
                player.getUUID(),
                new LeapData(level)
        );
    }

    private static void finishLeap(
            ServerPlayer player,
            LeapData data,
            boolean hitWall,
            boolean hitCeiling
    ) {
        // Remove the leap before creating the explosion.
        ACTIVE_LEAPS.remove(player.getUUID());

        // Explosion power depends on Tectonic Leap level.
        float explosionPower =
                1.0F + (data.level - 1) * 1.1F;

        // Check for the vanilla Strength effect.
        boolean canDestroyBlocks = player.hasEffect(
                BuiltInRegistries.MOB_EFFECT.getHolder(
                        ResourceLocation.withDefaultNamespace("strength")
                ).orElseThrow()
        );

        // Strength allows the explosion to destroy blocks.
        Level.ExplosionInteraction interaction =
                canDestroyBlocks
                        ? Level.ExplosionInteraction.TNT
                        : Level.ExplosionInteraction.NONE;

        // Protect the player from their own explosion.
        boolean wasInvulnerable = player.isInvulnerable();
        player.setInvulnerable(true);

        try {
            player.serverLevel().explode(
                    player,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    explosionPower,
                    interaction
            );
        } finally {
            player.setInvulnerable(wasInvulnerable);
        }

        player.resetFallDistance();

        // Level I: small impact sound and particles.
        if (data.level == 1) {
            ServerLevel level = player.serverLevel();

            level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.PLAYER_SMALL_FALL,
                    SoundSource.PLAYERS,
                    0.45F,
                    1.25F
            );

            level.sendParticles(
                    ParticleTypes.CLOUD,
                    player.getX(),
                    player.getY() + 0.1D,
                    player.getZ(),
                    5,
                    0.2D,
                    0.08D,
                    0.2D,
                    0.015D
            );
        }

        // Reduce remaining velocity after wall or ceiling impact.
        if (hitWall || hitCeiling) {
            player.setDeltaMovement(
                    player.getDeltaMovement().scale(0.5D)
            );

            player.hurtMarked = true;
        }
    }
}
