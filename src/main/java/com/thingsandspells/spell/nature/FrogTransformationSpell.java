package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.util.SpellTargeting;
import com.thingsandspells.util.SpellVisuals;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public class FrogTransformationSpell extends AbstractSpell {
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "frog_transformation");
    private final DefaultConfig config = new DefaultConfig().setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE).setMaxLevel(1).setCooldownSeconds(300).build();

    public FrogTransformationSpell() { this.castTime = 20; this.manaCostPerLevel = 10; this.baseManaCost = 50; }
    @Override public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(Component.translatable("spell.thingsandspells.frog_transformation.range", 32));
    }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.EVOKER_CAST_SPELL); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.ITEM_PICKUP); }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity caster, MagicData data) {
        return SpellTargeting.getLookTarget(level, caster, 32.0) != null;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = SpellTargeting.getLookTarget(level, caster, 32.0);
        if (target == null) return;

        Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
        SpellVisuals.burst(serverLevel, pos, SpellVisuals.natureColor(), 1.5f);
        SpellVisuals.cloud(serverLevel, pos, ParticleTypes.POOF, 30, 0.35, 0.5, 0.35, 0.02);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ITEM_PICKUP,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1.0f);

        if (target instanceof Player || (!(target.getType() == EntityType.FROG) && target.getHealth() > 35.0f)) {
            serverLevel.explode(caster, target.getX(), target.getY(), target.getZ(),
                    1.5f, Level.ExplosionInteraction.TNT);
            return;
        }

        EntityType<? extends LivingEntity> result = EntityType.FROG;
        if (target.getType() == EntityType.FROG) {
            int roll = ThreadLocalRandom.current().nextInt(100);
            result = roll < 30 ? EntityType.VILLAGER : roll < 90 ? EntityType.WITCH : EntityType.VINDICATOR;
        }
        LivingEntity transformed = result.create(serverLevel);
        if (transformed == null) return;
        transformed.moveTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
        if (serverLevel.addFreshEntity(transformed)) target.discard();
        super.onCast(level, spellLevel, caster, source, data);
    }
}
