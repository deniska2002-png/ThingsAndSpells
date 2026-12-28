package com.thingsandspells.handler;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import com.thingsandspells.ThingsAndSpells;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Small server-side tick scheduler used for expanding spell waves.
 * Delays are expressed in Minecraft ticks (20 ticks = 1 second).
 */
@EventBusSubscriber(modid = ThingsAndSpells.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class SpellTaskHandler {
    private SpellTaskHandler() {}

    private record Task(long executeAt, Runnable action) {}
    private static final Map<ServerLevel, List<Task>> TASKS = new WeakHashMap<>();

    public static void schedule(ServerLevel level, int delayTicks, Runnable action) {
        TASKS.computeIfAbsent(level, ignored -> new ArrayList<>())
                .add(new Task(level.getGameTime() + Math.max(1, delayTicks), action));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        List<Task> tasks = TASKS.get(level);
        if (tasks == null || tasks.isEmpty()) return;

        long now = level.getGameTime();
        Iterator<Task> iterator = tasks.iterator();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            if (task.executeAt() <= now) {
                iterator.remove();
                try {
                    task.action().run();
                } catch (Exception exception) {
                    ThingsAndSpells.LOGGER.error("A scheduled Things & Spells task failed", exception);
                }
            }
        }
        if (tasks.isEmpty()) TASKS.remove(level);
    }
}
