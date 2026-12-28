
package com.thingsandspells.spell.holy;

import com.thingsandspells.ThingsAndSpells;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class BlazingSmiteSpell extends AbstractSpell {
    private final ResourceLocation spellId =
            ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "blazing_smite");

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(15)
            .build();

    public BlazingSmiteSpell() {
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 3;
        this.castTime = 16;
        this.baseManaCost = 30;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable(
                "ui.irons_spellbooks.damage",
                getDamageText(spellLevel, caster)
        ));
    }

    @Override
    public boolean canBeInterrupted(Player player) {
        return false;
    }

    @Override
    public int getEffectiveCastTime(int spellLevel, @Nullable LivingEntity entity) {
        return getCastTime(spellLevel);
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return spellId;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundRegistry.DIVINE_SMITE_WINDUP.get());
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundRegistry.DIVINE_SMITE_CAST.get());
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity,
                       CastSource castSource, MagicData playerMagicData) {
        float radius = 2.2f;
        float range = 1.7f;

        Vec3 smiteLocation = Utils.raycastForBlock(
                level,
                entity.getEyePosition(),
                entity.getEyePosition().add(entity.getForward().multiply(range, 0, range)),
                ClipContext.Fluid.NONE
        ).getLocation();

        Vec3 particleLocation = level.clip(new ClipContext(
                smiteLocation,
                smiteLocation.add(0, -2, 0),
                ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE,
                CollisionContext.empty()
        )).getLocation().add(0, 0.1, 0);

        // Holy impact effect
        MagicManager.spawnParticles(
                level,
                new BlastwaveParticleOptions(SchoolRegistry.FIRE.get().getTargetingColor(), radius * 2),
                particleLocation.x, particleLocation.y, particleLocation.z,
                1, 0, 0, 0, 0, true
        );

        // Small fire burst at the impact point
        MagicManager.spawnParticles(
                level, ParticleTypes.FLAME,
                particleLocation.x, particleLocation.y + 0.15, particleLocation.z,
                18, 0.35, 0.15, 0.35, 0.025, false
        );

        // Fire particles spreading from the caster to both sides
        Vec3 look = entity.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-look.z, 0, look.x);

        Vec3 center = entity.position().add(0, entity.getBbHeight() * 0.55, 0);
        Vec3 left = center.add(side.scale(0.45));
        Vec3 right = center.add(side.scale(-0.45));

        MagicManager.spawnParticles(
                level, ParticleTypes.FLAME,
                left.x, left.y, left.z,
                7, 0.12, 0.12, 0.12, 0.035, false
        );

        MagicManager.spawnParticles(
                level, ParticleTypes.FLAME,
                right.x, right.y, right.z,
                7, 0.12, 0.12, 0.12, 0.035, false
        );

        var entities = level.getEntities(
                entity,
                AABB.ofSize(smiteLocation, radius * 2, radius * 4, radius * 2)
        );

        var damageSource = this.getDamageSource(entity);

        for (Entity targetEntity : entities) {
            if (targetEntity.isAlive()
                    && targetEntity.isPickable()
                    && Utils.hasLineOfSight(
                            level,
                            smiteLocation.add(0, 1, 0),
                            targetEntity.getBoundingBox().getCenter(),
                            true
                    )) {

                if (DamageSources.applyDamage(
                        targetEntity,
                        getDamage(spellLevel, entity),
                        damageSource
                )) {
                    // Ignite targets hit by the spell
targetEntity.igniteForSeconds(5.0F);

                    if (level instanceof ServerLevel serverLevel) {
                        EnchantmentHelper.doPostAttackEffects(
                                serverLevel, targetEntity, damageSource
                        );
                    }
                }
            }
        }

        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    private float getDamage(int spellLevel, LivingEntity entity) {
        return (getSpellPower(spellLevel, entity) + getAdditionalDamage(entity)) * 0.5f;
    }

    private float getAdditionalDamage(LivingEntity entity) {
        if (entity == null) {
            return 0;
        }

        float weaponDamage = Utils.getWeaponDamage(entity);
        var weaponItem = entity.getWeaponItem();

        if (!weaponItem.isEmpty() && weaponItem.has(DataComponents.ENCHANTMENTS)) {
            weaponDamage += Utils.processEnchantment(
                    entity.level(),
                    Enchantments.SMITE,
                    EnchantmentEffectComponents.DAMAGE,
                    weaponItem.get(DataComponents.ENCHANTMENTS)
            );
        }

        return weaponDamage;
    }

    private String getDamageText(int spellLevel, LivingEntity entity) {
        if (entity != null) {
            float weaponDamage = getAdditionalDamage(entity);
            String plus = "";

            if (weaponDamage > 0) {
                plus = String.format(
                        " (+%s)",
                        Utils.stringTruncation(weaponDamage * 0.5f, 1)
                );
            }

            String damage = Utils.stringTruncation(
                    getDamage(spellLevel, entity), 1
            );

            return damage + plus;
        }

        return "" + getSpellPower(spellLevel, entity) * 0.5f;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.OVERHEAD_MELEE_SWING_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return AnimationHolder.pass();
    }
}
