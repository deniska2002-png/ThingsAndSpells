
package com.thingsandspells.spell.holy;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.handler.SpellVisuals;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class HolyLightSpell extends AbstractSpell {

    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            ThingsAndSpells.MOD_ID,
            "holy_light"
    );

    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(600)
            .build();

    public HolyLightSpell() {
        this.castTime = 40;
        this.manaCostPerLevel = 50;
        this.baseManaCost = 50;
    }

    private int radius(int level) {
        return 5 * Math.max(1, Math.min(5, level));
    }

    private int maxHealth(int level) {
        return 25 + (Math.max(1, Math.min(5, level)) - 1) * 10;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(
            int spellLevel,
            @Nullable LivingEntity caster
    ) {
        return List.of(
                Component.translatable(
                        "spell.thingsandspells.holy_light.radius",
                        radius(spellLevel)
                ),
                Component.translatable(
                        "spell.thingsandspells.holy_light.max_hp",
                        maxHealth(spellLevel)
                )
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return config;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return id;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.BEACON_ACTIVATE);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.LIGHTNING_BOLT_THUNDER);
    }

    @Override
    public void onCast(
            Level level,
            int spellLevel,
            LivingEntity caster,
            CastSource source,
            MagicData data
    ) {
        if (!(level instanceof ServerLevel serverLevel)
                || !(caster instanceof Player)) {
            return;
        }

        int radius = radius(spellLevel);
        int hpLimit = maxHealth(spellLevel);

        Vec3 center = caster.position().add(0, 1, 0);

        AABB area = new AABB(
                caster.getX() - radius,
                caster.getY() - radius,
                caster.getZ() - radius,
                caster.getX() + radius,
                caster.getY() + radius,
                caster.getZ() + radius
        );

        DamageSource damage = caster.damageSources().magic();

        // Find and damage undead creatures.
        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class,
                area,
                entity -> entity.isAlive()
                        && !entity.isSpectator()
                        && entity.getType().is(EntityTypeTags.UNDEAD)
                        && entity.getMaxHealth() <= hpLimit
        )) {
            target.hurt(damage, 100.0F);
        }

        // Holy magical burst.
        SpellVisuals.burst(
                serverLevel,
                center,
                SpellVisuals.holyColor(),
                radius * 1.5f
        );

        // Golden light particles.
        SpellVisuals.cloud(
                serverLevel,
                center,
                ParticleTypes.END_ROD,
                110,
                radius * 0.7,
                0.6,
                radius * 0.7,
                0.06
        );

        // Magical glow.
        SpellVisuals.cloud(
                serverLevel,
                center,
                ParticleTypes.GLOW,
                90,
                radius * 0.8,
                0.8,
                radius * 0.8,
                0.02
        );

        // Divine energy.
        SpellVisuals.cloud(
                serverLevel,
                center,
                ParticleTypes.TOTEM_OF_UNDYING,
                65,
                radius * 0.65,
                0.8,
                radius * 0.65,
                0.08
        );

        super.onCast(level, spellLevel, caster, source, data);
    }
}
