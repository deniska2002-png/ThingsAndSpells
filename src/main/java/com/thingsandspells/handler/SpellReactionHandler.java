package com.thingsandspells.handler;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.registry.ModEffects;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.particle.SparkParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = ThingsAndSpells.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class SpellReactionHandler {
    private static final ThreadLocal<Boolean> REBUKE_DAMAGE = ThreadLocal.withInitial(() -> false);

    private SpellReactionHandler() {}

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;

        // Any real hit breaks the stone meld and restores normal movement.
        if (victim.hasEffect(ModEffects.STONE_MERGE)) {
            victim.removeEffect(ModEffects.STONE_MERGE);
            victim.removeEffect(MobEffects.INVISIBILITY);
            victim.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            victim.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            Vec3 exit = victim.position().add(0, victim.getBbHeight() * 0.5D, 0);
            MagicManager.spawnParticles(level,
                    new BlastwaveParticleOptions(0.48F, 0.50F, 0.54F, 1.2F),
                    exit.x, exit.y, exit.z, 1, 0, 0, 0, 0, true);
        }

        if (REBUKE_DAMAGE.get()) return;
        MobEffectInstance ready = victim.getEffect(ModEffects.HELLISH_REBUKE_READY);
        if (ready == null) return;

        Entity sourceEntity = event.getSource().getEntity();
        if (!(sourceEntity instanceof LivingEntity attacker)
                || attacker == victim
                || !attacker.isAlive()
                || victim.distanceToSqr(attacker) > 60.0D * 60.0D
                || !victim.hasLineOfSight(attacker)) {
            return;
        }

        // Consume the reaction before dealing damage to prevent recursive chains.
        victim.removeEffect(ModEffects.HELLISH_REBUKE_READY);
        float damage = 11.0F + ready.getAmplifier() * 2.0F;
        Vec3 center = attacker.getBoundingBox().getCenter();

        MagicManager.spawnParticles(level,
                new BlastwaveParticleOptions(0.20F, 0.92F, 0.28F, 1.8F),
                center.x, center.y, center.z, 1, 0, 0, 0, 0, true);
        MagicManager.spawnParticles(level,
                new SparkParticleOptions(0.20F, 0.92F, 0.28F),
                center.x, center.y, center.z, 38, 0.55D, 0.7D, 0.55D, 0.08D, true);

        REBUKE_DAMAGE.set(true);
        try {
            attacker.hurt(victim.damageSources().magic(), damage);
            attacker.igniteForSeconds(4.0F);
        } finally {
            REBUKE_DAMAGE.set(false);
        }

        level.playSound(null, attacker.blockPosition(), SoundRegistry.FIRE_IMPACT.get(),
                SoundSource.PLAYERS, 1.0F, 0.9F);
    }
}
