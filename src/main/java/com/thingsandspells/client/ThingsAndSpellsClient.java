
package com.thingsandspells.client;

import com.thingsandspells.ThingsAndSpells;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
        modid = ThingsAndSpells.MOD_ID,
        bus = EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public class ThingsAndSpellsClient {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ThingsAndSpells.LOGGER.info("Things & Spells client setup complete!");
        ThingsAndSpells.LOGGER.info(
                "Minecraft username: {}",
                Minecraft.getInstance().getUser().getName()
        );
    }
}
