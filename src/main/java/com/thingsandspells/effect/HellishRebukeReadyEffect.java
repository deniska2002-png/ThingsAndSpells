package com.thingsandspells.effect;

import io.redspace.ironsspellbooks.effect.ISyncedMobEffect;
import io.redspace.ironsspellbooks.effect.MagicMobEffect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public class HellishRebukeReadyEffect extends MagicMobEffect implements ISyncedMobEffect {
    public HellishRebukeReadyEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public void clientTick(LivingEntity entity, MobEffectInstance instance) {
        var random = entity.getRandom();
        for (int i = 0; i < 2; i++) {
            double x = entity.getRandomX(0.42D);
            double y = entity.getRandomY();
            double z = entity.getRandomZ(0.42D);
            double vx = (random.nextDouble() - 0.5D) * 0.035D;
            double vy = 0.025D + random.nextDouble() * 0.035D;
            double vz = (random.nextDouble() - 0.5D) * 0.035D;
            entity.level().addParticle(ParticleTypes.FLAME, x, y, z, vx, vy, vz);
        }

        if (entity.tickCount % 5 == 0) {
            entity.level().addParticle(ParticleTypes.SMOKE,
                    entity.getRandomX(0.3D), entity.getY() + entity.getBbHeight() * 0.7D,
                    entity.getRandomZ(0.3D), 0.0D, 0.025D, 0.0D);
        }
    }
}
