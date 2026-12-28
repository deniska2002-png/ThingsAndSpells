package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Optional;

public class NatureWeatherSpell extends AbstractSpell {
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "nature_weather");
    private final DefaultConfig config = new DefaultConfig().setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE).setMaxLevel(1).setCooldownSeconds(180).build();

    public NatureWeatherSpell() { this.castTime = 120; this.manaCostPerLevel = 120; this.baseManaCost = 85; }
    @Override public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(Component.translatable("spell.thingsandspells.nature_weather.description"));
    }
    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.BEACON_ACTIVATE); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.CONDUIT_ACTIVATE); }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(caster instanceof Player player) || player.getServer() == null) return;
        ServerLevel overworld = player.getServer().overworld();
        boolean clear = player.isShiftKeyDown();
        if (clear) overworld.setWeatherParameters(12000, 0, false, false);
        else overworld.setWeatherParameters(0, 12000, true, false);

        Vec3 pos = player.position().add(0, 1, 0);
        if (level instanceof ServerLevel serverLevel) {
            SpellVisuals.burst(serverLevel, pos, SpellVisuals.natureColor(), 2.5f);
            SpellVisuals.cloud(serverLevel, pos, clear ? ParticleTypes.FALLING_WATER : ParticleTypes.FALLING_WATER,
                    45, 1.2, 0.8, 1.2, 0.04);
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
