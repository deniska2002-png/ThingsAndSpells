package com.thingsandspells.handler;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class SpellVisuals {
    private SpellVisuals() {}

    public static void burst(ServerLevel level, Vec3 pos, Vector3f color, float size) {
        MagicManager.spawnParticles(level,
                new BlastwaveParticleOptions(color, size),
                pos.x, pos.y, pos.z, 1, 0, 0, 0, 0, true);
        MagicManager.spawnParticles(level, ParticleTypes.END_ROD,
                pos.x, pos.y + 0.15, pos.z, 18, size * 0.22, size * 0.12,
                size * 0.22, 0.025, true);
    }

    public static void ring(ServerLevel level, Vec3 pos, Vector3f color, float radius) {
        MagicManager.spawnParticles(level,
                new BlastwaveParticleOptions(color, radius * 2.0f),
                pos.x, pos.y, pos.z, 1, 0, 0, 0, 0, true);
        MagicManager.spawnParticles(level, ParticleTypes.ELECTRIC_SPARK,
                pos.x, pos.y + 0.1, pos.z,
                Math.max(8, (int)(radius * 7)), radius * 0.65, 0.18,
                radius * 0.65, 0.035, true);
    }

    public static void cloud(ServerLevel level, Vec3 pos, ParticleOptions particle,
                             int count, double dx, double dy, double dz, double speed) {
        MagicManager.spawnParticles(level, particle, pos.x, pos.y, pos.z,
                count, dx, dy, dz, speed, true);
    }

    public static Vector3f bloodColor() {
        return SchoolRegistry.BLOOD.get().getTargetingColor();
    }

    public static Vector3f natureColor() {
        return SchoolRegistry.NATURE.get().getTargetingColor();
    }

    public static Vector3f holyColor() {
        return SchoolRegistry.HOLY.get().getTargetingColor();
    }
}
