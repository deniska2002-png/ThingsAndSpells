package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.util.SpellTargeting;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ThornWhipSpell extends AbstractSpell {
    private static final int BASE_DAMAGE = 6;
    private static final int MAX_LEVEL = 5;
    private static final double RANGE = 30.0D;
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

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = SpellTargeting.getLookTarget(level, caster, RANGE);
        if (target == null) return;

        Vec3 start = caster.getEyePosition();
        Vec3 end = target.getBoundingBox().getCenter();

        // Draw a bright, continuous vine-like lash with a thick luminous core,
        // a darker edge and small alternating thorn barbs. All points follow
        // the same caster-to-target curve instead of scattering in random directions.
        Vec3 direction = end.subtract(start);
        double distance = direction.length();
        Vec3 forward = direction.normalize();
        Vec3 side = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 1.0E-4D) {
            side = forward.cross(new Vec3(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();
        DustParticleOptions brightVine = new DustParticleOptions(new Vector3f(0.18F, 1.0F, 0.08F), 1.65F);
        DustParticleOptions darkVine = new DustParticleOptions(new Vector3f(0.025F, 0.34F, 0.035F), 1.25F);
        DustParticleOptions thorn = new DustParticleOptions(new Vector3f(0.42F, 1.0F, 0.12F), 1.15F);

        int segments = Math.max(12, (int) (distance / 0.11D));
        for (int i = 0; i <= segments; i++) {
            double t = i / (double) segments;
            Vec3 point = start.add(direction.scale(t))
                    .add(side.scale(Math.sin(t * Math.PI * 7.0D) * 0.055D));
            serverLevel.sendParticles(brightVine, point.x, point.y, point.z,
                    2, 0.018D, 0.018D, 0.018D, 0.0D);
            Vec3 edge = point.add(side.scale(0.055D));
            serverLevel.sendParticles(darkVine, edge.x, edge.y, edge.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);

            // Alternating barbs make the trail read as a thorny whip, not a beam.
            if (i % Math.max(3, segments / Math.max(4, (int) (distance * 1.5D))) == 0 && i > 1) {
                double barbSide = (i / 3) % 2 == 0 ? 1.0D : -1.0D;
                Vec3 barb = point.add(side.scale(barbSide * 0.16D)).add(forward.scale(0.08D));
                serverLevel.sendParticles(thorn, barb.x, barb.y, barb.z,
                        2, 0.015D, 0.015D, 0.015D, 0.0D);
            }
        }
        // A bright impact flare makes the endpoint easy to read at range.
        serverLevel.sendParticles(brightVine, end.x, end.y, end.z,
                18, 0.18D, 0.18D, 0.18D, 0.015D);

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

        serverLevel.playSound(null, target.blockPosition(), SoundRegistry.FORCE_IMPACT.get(),
                SoundSource.PLAYERS, 0.8F, 1.25F - (spellLevel - 1) * 0.04F);
        super.onCast(level, spellLevel, caster, source, data);
    }
}
