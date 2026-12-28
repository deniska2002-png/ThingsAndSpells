package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class ThornWhipSpell extends AbstractSpell {
    private static final float BASE_DAMAGE = 6.0F;
    private static final double RANGE = 30.0D;
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "thorn_whip");
    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(1)
            .build();

    public ThornWhipSpell() {
        this.castTime = 0;
        this.baseManaCost = 0;
        this.manaCostPerLevel = 0;
        this.baseSpellPower = BASE_DAMAGE;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage",
                        caster == null ? BASE_DAMAGE : getSpellPower(spellLevel, caster)),
                Component.translatable("spell.thingsandspells.thorn_whip.pull", 3)
        );
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundRegistry.ROOT_EMERGE.get()); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundRegistry.FORCE_IMPACT.get()); }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity caster, MagicData data) {
        return SpellTargeting.getLookTarget(level, caster, RANGE) != null;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = SpellTargeting.getLookTarget(level, caster, RANGE);
        if (target == null) return;

        Vec3 start = caster.getEyePosition();
        Vec3 end = target.getBoundingBox().getCenter();
        SparkParticleOptions thornSpark = new SparkParticleOptions(0.30F, 0.82F, 0.24F);
        for (int i = 0; i <= 16; i++) {
            Vec3 point = start.lerp(end, i / 16.0D);
            MagicManager.spawnParticles(serverLevel, thornSpark,
                    point.x, point.y, point.z, 1, 0, 0, 0, 0, true);
        }

        float damage = getSpellPower(spellLevel, caster);
        if (target.hurt(caster.damageSources().magic(), damage)) {
            // Large creatures are too heavy for the vine to pull.
            if (target.getBbWidth() <= 1.5F && target.getBbHeight() <= 2.5F) {
                Vec3 pull = new Vec3(caster.getX() - target.getX(), 0.0D,
                        caster.getZ() - target.getZ()).normalize();
                target.push(pull.x * 0.95D, 0.16D, pull.z * 0.95D);
            }
            Vec3 impact = target.getBoundingBox().getCenter();
            MagicManager.spawnParticles(serverLevel,
                    new BlastwaveParticleOptions(0.30F, 0.82F, 0.24F, 1.1F),
                    impact.x, impact.y, impact.z, 1, 0, 0, 0, 0, true);
        }

        serverLevel.playSound(null, target.blockPosition(), SoundRegistry.FORCE_IMPACT.get(),
                SoundSource.PLAYERS, 0.8F, 1.25F);
        super.onCast(level, spellLevel, caster, source, data);
    }
}
