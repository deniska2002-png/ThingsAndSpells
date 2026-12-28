package com.thingsandspells.spell.holy;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.handler.SpellVisuals;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Optional;

public class PriestLuminarySpell extends AbstractSpell {
    private static final ResourceLocation GUIDING_GLOW_ID = ResourceLocation.fromNamespaceAndPath("dwarfs_tyranny", "guiding_glow");
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "priest_luminary");
    private final DefaultConfig config = new DefaultConfig().setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE).setMaxLevel(5).setCooldownSeconds(90).build();

    public PriestLuminarySpell() { this.castTime = 20; this.manaCostPerLevel = 10; this.baseManaCost = 5; }

    private int durationTicks(int level) {
        int clamped = Math.max(1, Math.min(5, level));
        return (int)(1800 * Math.pow(1.5, clamped - 1));
    }
    private String formatDuration(int ticks) {
        int seconds = ticks / 20;
        return (seconds / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
    }
    @Override public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(Component.translatable("spell.thingsandspells.priest_luminary.duration",
                formatDuration(durationTicks(spellLevel))));
    }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.BEACON_POWER_SELECT); }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        var glowEffect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, GUIDING_GLOW_ID));
        boolean hasGuiding = glowEffect.isPresent() && caster.hasEffect(glowEffect.get());
        boolean hasVanillaGlow = caster.hasEffect(MobEffects.GLOWING);

        if (hasGuiding || hasVanillaGlow) {
            glowEffect.ifPresent(caster::removeEffect);
            caster.removeEffect(MobEffects.GLOWING);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.8f);
                SpellVisuals.burst(serverLevel, caster.position().add(0, 1, 0), SpellVisuals.holyColor(), 1.2f);
            }
            super.onCast(level, spellLevel, caster, source, data);
            return;
        }

        int duration = durationTicks(spellLevel);
        glowEffect.ifPresent(holder -> caster.addEffect(new MobEffectInstance(holder, duration, 0, false, false, false)));
        caster.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration, 0, false, false, false));

        if (level instanceof ServerLevel serverLevel) {
            Vec3 pos = caster.position().add(0, 1, 0);
            SpellVisuals.burst(serverLevel, pos, SpellVisuals.holyColor(), 1.7f);
            SpellVisuals.cloud(serverLevel, pos, ParticleTypes.END_ROD, 35, 0.5, 0.8, 0.5, 0.04);
            SpellVisuals.cloud(serverLevel, pos, ParticleTypes.WAX_ON, 18, 0.45, 0.7, 0.45, 0.02);
            serverLevel.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.2f);
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
