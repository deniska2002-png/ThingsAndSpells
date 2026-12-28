package com.thingsandspells.handler;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SpellTargeting {
    private SpellTargeting() {}

    /** Returns the living entity intersected first by the caster's view ray. */
    public static LivingEntity getLookTarget(Level level, LivingEntity caster, double range) {
        Vec3 start = caster.getEyePosition();
        Vec3 end = start.add(caster.getLookAngle().scale(range));
        AABB search = caster.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0);

        LivingEntity best = null;
        double bestDistance = range * range;
        for (Entity entity : level.getEntities(caster, search,
                candidate -> candidate instanceof LivingEntity living
                        && living.isAlive() && candidate.isPickable())) {
            AABB box = entity.getBoundingBox().inflate(0.25);
            var hit = box.clip(start, end);
            if (hit.isEmpty()) continue;
            Vec3 hitPosition = hit.get();
            double distance = start.distanceToSqr(hitPosition);
            BlockHitResult blockHit = level.clip(new ClipContext(start, hitPosition,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            if (blockHit.getType() == HitResult.Type.BLOCK
                    && start.distanceToSqr(blockHit.getLocation()) + 0.01 < distance) {
                continue;
            }
            if (distance < bestDistance) {
                bestDistance = distance;
                best = (LivingEntity) entity;
            }
        }
        return best;
    }
}
