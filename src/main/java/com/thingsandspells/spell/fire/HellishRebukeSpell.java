package com.thingsandspells.spell.fire;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.registry.ModEffects;
import com.thingsandspells.util.SpellVisuals;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class HellishRebukeSpell extends AbstractSpell {
    private static final int READY_TICKS = 100;
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "hellish_rebuke");
    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.FIRE_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(12)
            .build();

    public HellishRebukeSpell() {
        this.castTime = 0;
        this.baseManaCost = 25;
        this.manaCostPerLevel = 5;
    }

    private float damage(int spellLevel) {
        return 11.0F + (Math.max(1, Math.min(5, spellLevel)) - 1) * 2.0F;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", damage(spellLevel)),
                Component.translatable("spell.thingsandspells.hellish_rebuke.duration", READY_TICKS / 20)
        );
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundRegistry.FIRE_IMPACT.get()); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundRegistry.ARCANE_IMPACT.get()); }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        caster.addEffect(new MobEffectInstance(ModEffects.HELLISH_REBUKE_READY,
                READY_TICKS, Math.max(0, Math.min(4, spellLevel - 1)), false, false, true));

        if (level instanceof ServerLevel serverLevel) {
            Vec3 center = caster.position().add(0, caster.getBbHeight() * 0.55D, 0);
            MagicManager.spawnParticles(serverLevel,
                    new BlastwaveParticleOptions(0.20F, 0.92F, 0.28F, 1.35F),
                    center.x, center.y, center.z, 1, 0, 0, 0, 0, true);
            MagicManager.spawnParticles(serverLevel,
                    new SparkParticleOptions(0.20F, 0.92F, 0.28F),
                    center.x, center.y, center.z, 28, 0.45D, 0.55D, 0.45D, 0.08D, true);
            serverLevel.playSound(null, caster.blockPosition(), SoundRegistry.FIRE_IMPACT.get(),
                    SoundSource.PLAYERS, 0.9F, 0.85F);
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
