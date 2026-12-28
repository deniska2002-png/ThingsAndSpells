package com.thingsandspells.spell.nature;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.handler.SpellTaskHandler;
import com.thingsandspells.util.SpellVisuals;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Optional;

public class NatureGrowthSpell extends AbstractSpell {
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "nature_growth");
    private final DefaultConfig config = new DefaultConfig().setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE).setMaxLevel(5).setCooldownSeconds(10).build();

    public NatureGrowthSpell() { this.castTime = 40; this.manaCostPerLevel = 10; this.baseManaCost = 5; }

    private int radius(int level) {
        return switch (Math.max(1, Math.min(5, level))) {
            case 1 -> 3; case 2 -> 6; case 3 -> 10; case 4 -> 15; default -> 21;
        };
    }
    @Override public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(Component.translatable("spell.thingsandspells.nature_growth.radius", radius(spellLevel)));
    }
    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.AZALEA_LEAVES_PLACE); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME); }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(level instanceof ServerLevel serverLevel) || !(caster instanceof Player player)) return;
        BlockPos center = player.blockPosition().immutable();
        int maxRadius = radius(spellLevel);
        ItemStack bonemeal = new ItemStack(Items.BONE_MEAL);
        for (int r = 1; r <= maxRadius; r++) {
            final int ring = r;
            SpellTaskHandler.schedule(serverLevel, r * 2, () -> {
                if (!serverLevel.hasChunkAt(center)) return;
                for (int x = -ring; x <= ring; x++) {
                    for (int z = -ring; z <= ring; z++) {
                        int distance = x * x + z * z;
                        if (distance > ring * ring || distance <= (ring - 1) * (ring - 1)) continue;
                        for (int y = -2; y <= 2; y++) {
                            BlockPos pos = center.offset(x, y, z);
                            if (serverLevel.hasChunkAt(pos)) {
                                BoneMealItem.applyBonemeal(bonemeal.copy(), serverLevel, pos, player);
                            }
                        }
                    }
                }
                Vec3 wavePos = Vec3.atCenterOf(center).add(0, 0.35, 0);
                SpellVisuals.cloud(serverLevel, wavePos, ParticleTypes.HAPPY_VILLAGER,
                        Math.max(12, ring * 7), ring * 0.5, 0.5, ring * 0.5, 0.02);
                SpellVisuals.cloud(serverLevel, wavePos, ParticleTypes.COMPOSTER,
                        Math.max(8, ring * 4), ring * 0.45, 0.3, ring * 0.45, 0.02);
                serverLevel.playSound(null, center, SoundEvents.MOSS_PLACE,
                        SoundSource.BLOCKS, 0.5f, 0.8f + ring * 0.04f);
            });
        }
        SpellTaskHandler.schedule(serverLevel, maxRadius * 2 + 2, () ->
                serverLevel.playSound(null, center, SoundEvents.AMETHYST_BLOCK_RESONATE,
                        SoundSource.BLOCKS, 1.0f, 1.2f));
        super.onCast(level, spellLevel, caster, source, data);
    }
}
