package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.registry.ModEffects;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class EnlargeReduceSpell extends AbstractSpell {
    private static final int DURATION_TICKS = 200;
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "enlarge_reduce");
    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(30)
            .build();

    public EnlargeReduceSpell() {
        this.castTime = 0;
        this.baseManaCost = 40;
        this.manaCostPerLevel = 0;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(Component.translatable("spell.thingsandspells.enlarge_reduce.duration", DURATION_TICKS / 20));
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.ILLUSIONER_CAST_SPELL); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.PLAYER_LEVELUP); }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(caster instanceof Player player)) return;

        boolean shrinking = player.isShiftKeyDown();
        player.removeEffect(ModEffects.SIZE_SHIFT);
        player.addEffect(new MobEffectInstance(
                ModEffects.SIZE_SHIFT, DURATION_TICKS, shrinking ? 1 : 0, false, false, true));

        if (level instanceof ServerLevel serverLevel) {
            Vec3 pos = player.position().add(0, player.getBbHeight() * 0.5D, 0);
            SpellVisuals.burst(serverLevel, pos,
                    shrinking ? new Vector3f(0.48F, 0.78F, 0.84F) : new Vector3f(0.84F, 0.62F, 0.32F),
                    shrinking ? 1.2F : 2.2F);
            SpellVisuals.cloud(serverLevel, pos,
                    shrinking ? ParticleTypes.END_ROD : ParticleTypes.CRIT,
                    36, shrinking ? 0.45D : 0.9D, 0.8D, shrinking ? 0.45D : 0.9D, 0.025D);
        }

        super.onCast(level, spellLevel, caster, source, data);
    }
}
