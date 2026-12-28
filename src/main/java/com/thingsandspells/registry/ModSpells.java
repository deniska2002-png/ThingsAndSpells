package com.thingsandspells.registry;

import com.thingsandspells.ThingsAndSpells;
import com.thingsandspells.spell.blood.BloodIgniteSpell;
import com.thingsandspells.spell.fire.HellishRebukeSpell;
import com.thingsandspells.spell.holy.BlazingSmiteSpell;
import com.thingsandspells.spell.holy.CompelledDuelSpell;
import com.thingsandspells.spell.holy.EntanglingSmiteSpell;
import com.thingsandspells.spell.holy.HolyLightSpell;
import com.thingsandspells.spell.holy.PriestLuminarySpell;
import com.thingsandspells.spell.nature.EnlargeReduceSpell;
import com.thingsandspells.spell.nature.FrogTransformationSpell;
import com.thingsandspells.spell.nature.MeldIntoStoneSpell;
import com.thingsandspells.spell.nature.NatureGrowthSpell;
import com.thingsandspells.spell.nature.NatureWeatherSpell;
import com.thingsandspells.spell.nature.ThornWhipSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModSpells {
    public static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, ThingsAndSpells.MOD_ID);

    public static final Supplier<AbstractSpell> ENTANGLING_SMITE =
            SPELLS.register("entangling_smite", EntanglingSmiteSpell::new);
    public static final Supplier<AbstractSpell> BLAZING_SMITE =
            SPELLS.register("blazing_smite", BlazingSmiteSpell::new);
    public static final Supplier<AbstractSpell> BLOOD_IGNITE =
            SPELLS.register("blood_ignite", BloodIgniteSpell::new);
    public static final Supplier<AbstractSpell> NATURE_GROWTH =
            SPELLS.register("nature_growth", NatureGrowthSpell::new);
    public static final Supplier<AbstractSpell> FROG_TRANSFORMATION =
            SPELLS.register("frog_transformation", FrogTransformationSpell::new);
    public static final Supplier<AbstractSpell> NATURE_WEATHER =
            SPELLS.register("nature_weather", NatureWeatherSpell::new);
    public static final Supplier<AbstractSpell> HOLY_LIGHT =
            SPELLS.register("holy_light", HolyLightSpell::new);
    public static final Supplier<AbstractSpell> PRIEST_LUMINARY =
            SPELLS.register("priest_luminary", PriestLuminarySpell::new);

    public static final Supplier<AbstractSpell> THORN_WHIP =
            SPELLS.register("thorn_whip", ThornWhipSpell::new);
    public static final Supplier<AbstractSpell> HELLISH_REBUKE =
            SPELLS.register("hellish_rebuke", HellishRebukeSpell::new);
    public static final Supplier<AbstractSpell> COMPELLED_DUEL =
            SPELLS.register("compelled_duel", CompelledDuelSpell::new);
    public static final Supplier<AbstractSpell> MELD_INTO_STONE =
            SPELLS.register("meld_into_stone", MeldIntoStoneSpell::new);
    public static final Supplier<AbstractSpell> ENLARGE_REDUCE =
            SPELLS.register("enlarge_reduce", EnlargeReduceSpell::new);
}
