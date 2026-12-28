package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.handler.PlayerAbilityHandler;
import com.thingsandspells.registry.ModEffects;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class MeldIntoStoneSpell extends AbstractSpell {
    private static final int DURATION_TICKS = 160;
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "meld_into_stone");
    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(45)
            .build();

    public MeldIntoStoneSpell() {
        this.castTime = 30;
        this.baseManaCost = 45;
        this.manaCostPerLevel = 0;
    }

    private boolean standingOnStone(Level level, LivingEntity caster) {
        if (!caster.onGround()) return false;
        BlockPos floorPos = caster.blockPosition().below();
        BlockState floor = level.getBlockState(floorPos);
        return floor.is(BlockTags.BASE_STONE_OVERWORLD)
                || floor.is(BlockTags.BASE_STONE_NETHER)
                || floor.is(Blocks.COBBLESTONE)
                || floor.is(Blocks.STONE_BRICKS)
                || floor.is(Blocks.NETHERRACK)
                || floor.is(Blocks.END_STONE);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(Component.translatable(
                "spell.thingsandspells.meld_into_stone.duration", DURATION_TICKS / 20));
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundRegistry.ROOT_EMERGE.get()); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundRegistry.ARCANE_IMPACT.get()); }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity caster, MagicData data) {
        return caster instanceof Player && standingOnStone(level, caster);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(caster instanceof Player player) || !standingOnStone(level, caster)) return;

        caster.addEffect(new MobEffectInstance(ModEffects.STONE_MERGE,
                DURATION_TICKS, 0, false, false, true));
        caster.addEffect(new MobEffectInstance(MobEffectRegistry.TRUE_INVISIBILITY,
                DURATION_TICKS, 0, false, false, true));
        // Resistance VI is displayed while merged; the first hit is also reduced before the effect breaks.
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                DURATION_TICKS, 5, false, false, false));
        PlayerAbilityHandler.beginStonePhase(player);

        if (level instanceof ServerLevel serverLevel) {
            Vec3 feet = caster.position().add(0, 0.05D, 0);
            BlockState stone = level.getBlockState(caster.blockPosition().below());
            MagicManager.spawnParticles(serverLevel,
                    new BlockParticleOption(ParticleTypes.BLOCK, stone),
                    feet.x, feet.y, feet.z, 36, 0.38D, 0.18D, 0.38D, 0.08D, true);
            MagicManager.spawnParticles(serverLevel, ParticleTypes.POOF,
                    feet.x, feet.y + 0.2D, feet.z, 12, 0.28D, 0.35D, 0.28D, 0.035D, true);
            serverLevel.playSound(null, caster.blockPosition(), SoundRegistry.ROOT_EMERGE.get(),
                    SoundSource.PLAYERS, 0.8F, 0.65F);
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
