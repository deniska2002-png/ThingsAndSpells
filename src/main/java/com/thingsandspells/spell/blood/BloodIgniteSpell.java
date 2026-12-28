package com.thingsandspells.spell.blood;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.handler.SpellTaskHandler;
import com.thingsandspells.util.SpellVisuals;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.api.util.Utils;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Optional;

public class BloodIgniteSpell extends AbstractSpell {
    private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThingsAndSpells.MOD_ID, "blood_ignite");
    private final DefaultConfig config = new DefaultConfig().setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(SchoolRegistry.BLOOD_RESOURCE).setMaxLevel(5).setCooldownSeconds(8).build();

    public BloodIgniteSpell() {
        this.castTime = 10;
        this.manaCostPerLevel = 15;
        this.baseManaCost = 5;
    }

    private int radius(int level) {
        return switch (Math.max(1, Math.min(5, level))) {
            case 1 -> 1; case 2 -> 2; case 3 -> 4; case 4 -> 7; default -> 10;
        };
    }

    @Override public List<MutableComponent> getUniqueInfo(int spellLevel, @Nullable LivingEntity caster) {
        return List.of(Component.translatable("spell.thingsandspells.blood_ignite.radius", radius(spellLevel)));
    }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public ResourceLocation getSpellResource() { return id; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.FLINTANDSTEEL_USE); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.FIRECHARGE_USE); }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (!(level instanceof ServerLevel serverLevel) || !(caster instanceof Player)) return;
        Vec3 start = caster.getEyePosition();
        Vec3 end = start.add(caster.getLookAngle().scale(30.0));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK) return;

        BlockPos center = hit.getBlockPos().immutable();
        int maxRadius = radius(spellLevel);
        for (int r = 1; r <= maxRadius; r++) {
            final int ring = r;
            SpellTaskHandler.schedule(serverLevel, r * 2, () -> {
                if (!serverLevel.hasChunkAt(center)) return;
                for (int x = -ring; x <= ring; x++) {
                    for (int z = -ring; z <= ring; z++) {
                        int distance = x * x + z * z;
                        if (distance > ring * ring || distance <= (ring - 1) * (ring - 1)) continue;
                        BlockPos firePos = center.offset(x, 1, z);
                        if (!serverLevel.hasChunkAt(firePos)) continue;
                        var fire = Blocks.FIRE.defaultBlockState();
                        if (serverLevel.isEmptyBlock(firePos) && fire.canSurvive(serverLevel, firePos)) {
                            serverLevel.setBlock(firePos, fire, 3);
                        }
                    }
                }
                Vec3 wavePos = Vec3.atCenterOf(center).add(0, 0.5, 0);
                SpellVisuals.ring(serverLevel, wavePos, SpellVisuals.bloodColor(), ring);
                SpellVisuals.cloud(serverLevel, wavePos, ParticleTypes.SOUL_FIRE_FLAME,
                        Math.max(10, ring * 8), ring * 0.45, 0.25, ring * 0.45, 0.025);
                serverLevel.playSound(null, center, SoundEvents.FIRECHARGE_USE,
                        SoundSource.BLOCKS, 0.4f, 0.8f + ring * 0.03f);
            });
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
