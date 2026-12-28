package com.thingsandspells.registry;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.effect.DuelMarkEffect;
import com.thingsandspells.effect.HellishRebukeReadyEffect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, ThingsAndSpells.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> TECTONIC_LEAP =
            MOB_EFFECTS.register("tectonic_leap",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x9B6B42) {});

    public static final DeferredHolder<MobEffect, MobEffect> HELLISH_REBUKE_READY =
            MOB_EFFECTS.register("hellish_rebuke_ready",
                    () -> new HellishRebukeReadyEffect(MobEffectCategory.BENEFICIAL, 0xFF5A12));

    public static final DeferredHolder<MobEffect, MobEffect> DUEL_MARK =
            MOB_EFFECTS.register("duel_mark",
                    () -> new DuelMarkEffect(MobEffectCategory.HARMFUL, 0xE6B84A));

    public static final DeferredHolder<MobEffect, MobEffect> STONE_MERGE =
            MOB_EFFECTS.register("stone_merge",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x858A91) {});

    public static final DeferredHolder<MobEffect, MobEffect> SIZE_SHIFT =
            MOB_EFFECTS.register("size_shift",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xC6A66A) {});
}
