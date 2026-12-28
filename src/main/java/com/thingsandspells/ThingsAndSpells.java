
package com.thingsandspells;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.thingsandspells.registry.ModEffects;
import com.thingsandspells.registry.ModSpells;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(ThingsAndSpells.MOD_ID)
public class ThingsAndSpells {

    public static final String MOD_ID = "thingsandspells";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ThingsAndSpells(IEventBus modEventBus) {
        ModEffects.MOB_EFFECTS.register(modEventBus);
        ModSpells.SPELLS.register(modEventBus);

        LOGGER.info("Things & Spells has been loaded!");
    }
}
