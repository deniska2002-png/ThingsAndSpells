package com.thingsandspells.registry;

import com.thingsandspells.ThingsAndSpells;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(
                    BuiltInRegistries.MOB_EFFECT,
                    ThingsAndSpells.MOD_ID
            );

    public static final DeferredHolder<MobEffect, MobEffect> TECTONIC_LEAP =
            MOB_EFFECTS.register(
                    "tectonic_leap",
                    () -> new MobEffect(
                            MobEffectCategory.BENEFICIAL,
                            0x9B6B42
                    ) {}
            );
}