
package com.thingsandspells.spell.holy;

import com.thingsandspells.ThingsAndSpells;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.CameraShakeData;
import io.redspace.ironsspellbooks.api.util.CameraShakeManager;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.root.RootEntity;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ModTags;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

public class EntanglingSmiteSpell extends AbstractSpell {

    private final ResourceLocation spellId =
            ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "entangling_smite");

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(15)
            .build();

    public EntanglingSmiteSpell() {
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 3;
        this.castTime = 16;
        this.baseManaCost = 30;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage",
                        getDamageText(spellLevel, caster)),
                Component.translatable("ui.irons_spellbooks.effect_length",
                        Utils.timeFromTicks(getDuration(spellLevel, caster), 1))
        );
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
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.OVERHEAD_MELEE_SWING_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return AnimationHolder.pass();
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity,
                       CastSource castSource, MagicData playerMagicData) {

        if (level instanceof ServerLevel serverLevel) {

            float radius = 2.2f;
            float range = 1.7f;

            Vec3 smiteLocation = Utils.raycastForBlock(
                    level,
                    entity.getEyePosition(),
                    entity.getEyePosition().add(
                            entity.getForward().multiply(range, 0, range)),
                    ClipContext.Fluid.NONE
            ).getLocation();

            Vec3 particleLocation = level.clip(
                    new ClipContext(
                            smiteLocation,
                            smiteLocation.add(0, -2, 0),
                            ClipContext.Block.VISUAL,
                            ClipContext.Fluid.NONE,
                            CollisionContext.empty()
                    )
            ).getLocation().add(0, 0.1, 0);

            MagicManager.spawnParticles(
                    level,
                    new BlastwaveParticleOptions(
                            SchoolRegistry.NATURE.get().getTargetingColor(),
                            radius * 2
                    ),
                    particleLocation.x,
                    particleLocation.y,
                    particleLocation.z,
                    1, 0, 0, 0, 0, true
            );

            MagicManager.spawnParticles(
                    level,
                    ParticleTypes.ELECTRIC_SPARK,
                    particleLocation.x,
                    particleLocation.y,
                    particleLocation.z,
                    50, 0, 0, 0, 1, false
            );

            CameraShakeManager.addCameraShake(
                    new CameraShakeData(level, 20, particleLocation, 10)
            );

            var entities = level.getEntities(
                    entity,
                    AABB.ofSize(smiteLocation, radius * 2, radius * 4, radius * 2)
            );

            var damageSource = this.getDamageSource(entity);

            for (Entity targetEntity : entities) {

                if (!targetEntity.isAlive()
                        || !targetEntity.isPickable()
                        || !Utils.hasLineOfSight(
                                level,
                                smiteLocation.add(0, 1, 0),
                                targetEntity.getBoundingBox().getCenter(),
                                true
                        )) {
                    continue;
                }

                // Entangling Smite deals 50% of Divine Smite's damage.
                float damage = getDamage(spellLevel, entity);

                if (DamageSources.applyDamage(targetEntity, damage, damageSource)) {

                    EnchantmentHelper.doPostAttackEffects(
                            serverLevel,
                            targetEntity,
                            damageSource
                    );

                    // Only living entities can be trapped by roots.
                    if (targetEntity instanceof LivingEntity target
                            && target.isAlive()
                            && !target.getType().is(ModTags.CANT_ROOT)) {

                        RootEntity rootEntity = new RootEntity(level, entity);

                        rootEntity.setDuration(getDuration(spellLevel, entity));
                        rootEntity.setTarget(target);
                        rootEntity.moveTo(target.position());

                        float health = getRootHealth(spellLevel, entity);

                        rootEntity.getAttribute(Attributes.MAX_HEALTH)
                                .setBaseValue(health);

                        rootEntity.setHealth(health);

                        level.addFreshEntity(rootEntity);

                        target.stopRiding();
                        target.startRiding(rootEntity, true);
                    }
                }
            }
        }

        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    private float getDamage(int spellLevel, LivingEntity entity) {
        float divineSmiteDamage = getSpellPower(spellLevel, entity)
                + getAdditionalDamage(entity);

        return divineSmiteDamage * 0.5f;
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
            float weaponDamage = getAdditionalDamage(entity) * 0.5f;

            String plus = "";

            if (weaponDamage > 0) {
                plus = String.format(
                        " (+%s)",
                        Utils.stringTruncation(weaponDamage, 1)
                );
            }

            String damage = Utils.stringTruncation(
                    getDamage(spellLevel, entity),
                    1
            );

            return damage + plus;
        }

        return "" + (getSpellPower(spellLevel, null) * 0.5f);
    }

    private int getDuration(int spellLevel, LivingEntity caster) {
        return (int) (getSpellPower(spellLevel, caster) * 20);
    }

    private float getRootHealth(int spellLevel, LivingEntity entity) {
        return 40 * getEntityPowerMultiplier(entity);
    }
}
