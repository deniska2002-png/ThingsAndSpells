
package com.thingsandspells.mixin;

import com.thingsandspells.handler.TectonicLeapHandler;
import com.thingsandspells.registry.ModEffects;

import net.funkpla.staminafortweakers.Exhaustible;
import net.funkpla.staminafortweakers.platform.Services;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerJumpMixin {

    @Inject(
            method = "jumpFromGround",
            at = @At("HEAD"),
            cancellable = true
    )
    private void thingsandspells$tectonicLeap(CallbackInfo ci) {
        Player player = (Player) (Object) this;

        if (player.level().isClientSide()) {
            return;
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        var effect = player.getEffect(ModEffects.TECTONIC_LEAP);

        if (effect == null) {
            return;
        }

        ci.cancel();

        Vec3 look = player.getLookAngle();

        if (look.y <= 0.0D) {
            return;
        }

        if (!(player instanceof Exhaustible exhaustible)) {
            return;
        }

        int level = effect.getAmplifier() + 1;

        float staminaCost =
                30.0F + (level - 1) * 10.0F;

        AttributeInstance staminaAttribute =
                player.getAttribute(
                        Services.REGISTRY.getStaminaAttribute()
                );

        if (staminaAttribute == null
                || staminaAttribute.getValue() < staminaCost) {
            return;
        }

        exhaustible.depleteStamina(staminaCost);

        double horizontalStrength =
                1.2D + (level - 1) * 0.3D;

        double verticalStrength =
                0.65D + (level - 1) * 0.15D;

        Vec3 launch = look.normalize().scale(horizontalStrength);

        player.setDeltaMovement(
                launch.x,
                Math.max(verticalStrength, launch.y),
                launch.z
        );

        player.hurtMarked = true;
        player.resetFallDistance();

        TectonicLeapHandler.startLeap(serverPlayer, level);
    }
}
