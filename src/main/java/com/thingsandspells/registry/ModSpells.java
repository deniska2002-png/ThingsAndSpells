
package com.thingsandspells.registry;

import com.thingsandspells.ThingsAndSpells;

import com.thingsandspells.spell.EntanglingSmiteSpell;
import com.thingsandspells.spell.BlazingSmiteSpell;

import com.thingsandspells.spell.BloodIgniteSpell;
import com.thingsandspells.spell.NatureGrowthSpell;
import com.thingsandspells.spell.HolyLightSpell;
import com.thingsandspells.spell.FrogTransformationSpell;
import com.thingsandspells.spell.NatureWeatherSpell;
import com.thingsandspells.spell.PriestLuminarySpell;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;

import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModSpells {

    public static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(
                    SpellRegistry.SPELL_REGISTRY_KEY,
                    ThingsAndSpells.MOD_ID
            );

    // Existing spells

    public static final Supplier<AbstractSpell> ENTANGLING_SMITE =
            SPELLS.register(
                    "entangling_smite",
                    EntanglingSmiteSpell::new
            );

    public static final Supplier<AbstractSpell> BLAZING_SMITE =
            SPELLS.register(
                    "blazing_smite",
                    BlazingSmiteSpell::new
            );

    // Blood spells

    public static final Supplier<AbstractSpell> BLOOD_IGNITE =
            SPELLS.register(
                    "blood_ignite",
                    BloodIgniteSpell::new
            );

    // Nature spells

    public static final Supplier<AbstractSpell> NATURE_GROWTH =
            SPELLS.register(
                    "nature_growth",
                    NatureGrowthSpell::new
            );

    public static final Supplier<AbstractSpell> FROG_TRANSFORMATION =
            SPELLS.register(
                    "frog_transformation",
                    FrogTransformationSpell::new
            );

    public static final Supplier<AbstractSpell> NATURE_WEATHER =
            SPELLS.register(
                    "nature_weather",
                    NatureWeatherSpell::new
            );

    // Holy spells

    public static final Supplier<AbstractSpell> HOLY_LIGHT =
            SPELLS.register(
                    "holy_light",
                    HolyLightSpell::new
            );

    public static final Supplier<AbstractSpell> PRIEST_LUMINARY =
            SPELLS.register(
                    "priest_luminary",
                    PriestLuminarySpell::new
            );
}
