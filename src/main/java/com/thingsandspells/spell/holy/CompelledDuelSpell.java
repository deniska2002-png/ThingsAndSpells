package com.thingsandspells.spell.holy;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.registry.ModEffects;
import com.thingsandspells.util.SpellTargeting;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.particle.SparkParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class CompelledDuelSpell extends AbstractSpell {
    private static final int DURATION_TICKS = 200;
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "compelled_duel");
    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(18)
            .build();

    public CompelledDuelSpell() {
        this.castTime = 10;
        this.baseManaCost = 25;
        this.manaCostPerLevel = 0;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(
                Component.translatable("spell.thingsandspells.compelled_duel.duration", DURATION_TICKS / 20),
                Component.translatable("spell.thingsandspells.compelled_duel.range", 24)
        );
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundRegistry.ARCANE_IMPACT.get()); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundRegistry.FORCE_IMPACT.get()); }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity caster, MagicData data) {
        return SpellTargeting.getLookTarget(level, caster, 24.0D) != null;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        LivingEntity target = SpellTargeting.getLookTarget(level, caster, 24.0D);
        if (target == null || target == caster) return;

        target.addEffect(new MobEffectInstance(ModEffects.DUEL_MARK,
                DURATION_TICKS, 0, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,
                DURATION_TICKS, 0, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING,
                DURATION_TICKS, 0, false, false, false));

        // Mobs immediately recognize the caster as their opponent.
        if (target instanceof Mob mob) {
            mob.setTarget(caster);
        }

        if (level instanceof ServerLevel serverLevel) {
            Vec3 center = target.getBoundingBox().getCenter();
            MagicManager.spawnParticles(serverLevel,
                    new BlastwaveParticleOptions(0.95F, 0.72F, 0.24F, 1.25F),
                    center.x, center.y, center.z, 1, 0, 0, 0, 0, true);
            MagicManager.spawnParticles(serverLevel,
                    new SparkParticleOptions(0.95F, 0.72F, 0.24F),
                    center.x, center.y, center.z, 24, 0.4D, 0.6D, 0.4D, 0.06D, true);
            serverLevel.playSound(null, target.blockPosition(), SoundRegistry.FORCE_IMPACT.get(),
                    SoundSource.PLAYERS, 0.8F, 0.9F);
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
