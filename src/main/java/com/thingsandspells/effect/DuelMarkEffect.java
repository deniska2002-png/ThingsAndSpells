package com.thingsandspells.effect;

import io.redspace.ironsspellbooks.effect.ISyncedMobEffect;
import io.redspace.ironsspellbooks.effect.MagicMobEffect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public class DuelMarkEffect extends MagicMobEffect implements ISyncedMobEffect {
    public DuelMarkEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public void clientTick(LivingEntity entity, MobEffectInstance instance) {
        if (entity.tickCount % 4 != 0) return;

        double x = entity.getRandomX(0.35D);
        double y = entity.getBoundingBox().maxY + 0.18D + entity.getRandom().nextDouble() * 0.18D;
        double z = entity.getRandomZ(0.35D);
        entity.level().addParticle(ParticleTypes.ANGRY_VILLAGER,
                x, y, z, 0.0D, 0.025D, 0.0D);
    }
}
