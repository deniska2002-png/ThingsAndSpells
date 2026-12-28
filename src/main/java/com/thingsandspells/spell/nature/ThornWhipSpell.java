package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.util.SpellTargeting;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.particle.TraceParticleOptions;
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
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ThornWhipSpell extends AbstractSpell {
    private static final int BASE_DAMAGE = 6;
    private static final int MAX_LEVEL = 5;
    private static final double RANGE = 30.0D;
    private static final int TRACE_PARTICLES_PER_BLOCK = 3;
    private static final double TRACE_TRAVEL_TICKS = 6.0D;

    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "thorn_whip");
    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(MAX_LEVEL)
            .setCooldownSeconds(1)
            .build();

    public ThornWhipSpell() {
        this.castTime = 0;
        this.baseManaCost = 0;
        this.manaCostPerLevel = 0;
        this.baseSpellPower = BASE_DAMAGE;
    }

    private float bonusDamage(int spellLevel) {
        return (Math.max(1, Math.min(MAX_LEVEL, spellLevel)) - 1) * 1.5F;
    }

    private double pullStrength(int spellLevel) {
        return 0.95D + (Math.max(1, Math.min(MAX_LEVEL, spellLevel)) - 1) * 0.25D;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        float damage = caster == null
                ? BASE_DAMAGE + bonusDamage(spellLevel)
                : getSpellPower(spellLevel, caster) + bonusDamage(spellLevel);
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", damage),
                Component.translatable("spell.thingsandspells.thorn_whip.pull",
                        String.format(Locale.ROOT, "%.2f", pullStrength(spellLevel)))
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

    private void spawnWhipTrail(ServerLevel level, Vec3 start, Vec3 end) {
        Vec3 ray = end.subtract(start);
        double distance = ray.length();
        if (distance < 0.05D) return;

        Vec3 forward = ray.normalize();
        Vec3 side = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 1.0E-4D) {
            side = forward.cross(new Vec3(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();

        Vector3f destination = new Vector3f((float) end.x, (float) end.y, (float) end.z);
        Vector3f vineGreen = new Vector3f(0.20F, 1.0F, 0.12F);

        // ISB Trace particles are moving textured sprites, not static dots.
        // Distribute them along one curved path and give each particle enough
        // travel speed to visibly sweep toward the target.
        int count = Math.max(18, Math.min(90, (int) Math.ceil(distance * TRACE_PARTICLES_PER_BLOCK)));
        for (int i = 0; i < count; i++) {
            double t = i / (double) (count - 1);
            double curve = Math.sin(t * Math.PI * 3.0D) * 0.10D;
            Vec3 particleStart = start.add(ray.scale(t)).add(side.scale(curve));
            double remainingDistance = Math.max(0.35D, distance * (1.0D - t));
            double speed = remainingDistance / TRACE_TRAVEL_TICKS;

            MagicManager.spawnParticles(level,
                    new TraceParticleOptions(destination, vineGreen),
                    particleStart.x, particleStart.y, particleStart.z,
                    1, 0.0D, 0.0D, 0.0D, speed, true);
        }
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = SpellTargeting.getLookTarget(level, caster, RANGE);
        if (target == null) return;

        Vec3 start = caster.getEyePosition();
        Vec3 end = target.getBoundingBox().getCenter();

        spawnWhipTrail(serverLevel, start, end);

        float damage = getSpellPower(spellLevel, caster) + bonusDamage(spellLevel);
        if (target.hurt(caster.damageSources().magic(), damage)) {
            if (target.getBbWidth() <= 1.5F && target.getBbHeight() <= 2.5F) {
                Vec3 pull = new Vec3(caster.getX() - target.getX(), 0.0D,
                        caster.getZ() - target.getZ()).normalize();
                double strength = pullStrength(spellLevel);
                target.push(pull.x * strength, 0.16D + (spellLevel - 1) * 0.035D,
                        pull.z * strength);
            }
        }

        // ISB's nature-colored trace remains the main lash; use the mod's
        // impact particle as a clear visual cue where the whip connects.
        serverLevel.playSound(null, target.blockPosition(), SoundRegistry.FORCE_IMPACT.get(),
                SoundSource.PLAYERS, 0.8F, 1.25F - (spellLevel - 1) * 0.04F);
        super.onCast(level, spellLevel, caster, source, data);
    }
}
