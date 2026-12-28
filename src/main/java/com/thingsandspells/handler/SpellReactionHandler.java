package com.thingsandspells.handler;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.registry.ModEffects;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.particle.SparkParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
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

        victim.removeEffect(ModEffects.HELLISH_REBUKE_READY);
        float damage = 11.0F + ready.getAmplifier() * 2.0F;
        Vec3 center = attacker.getBoundingBox().getCenter();

        MagicManager.spawnParticles(level,
                new BlastwaveParticleOptions(1.0F, 0.22F, 0.025F, 1.8F),
                center.x, center.y, center.z, 1, 0, 0, 0, 0, true);
        MagicManager.spawnParticles(level, ParticleTypes.FLAME,
                center.x, center.y, center.z, 42, 0.55D, 0.65D, 0.55D, 0.09D, true);
        MagicManager.spawnParticles(level, ParticleTypes.LAVA,
                center.x, center.y, center.z, 8, 0.35D, 0.45D, 0.35D, 0.02D, true);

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
