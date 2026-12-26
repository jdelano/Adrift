package dev.adrift.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Corail Tombstone, down to its graves (MODS.md; tools/tombstone.py writes the configs and data that turn the rest
 * off). What no config or data file reaches: undead mobs' extra drops, which Tombstone adds to their drops in code.
 * Graves themselves go on the raft: see raft/RaftGraves.
 */
public final class Tombstone {
    public static final String MODID = "tombstone";

    private Tombstone() {}

    public static boolean loaded() {
        return ModList.get().isLoaded(MODID);
    }

    public static void register(IEventBus gameBus) {
        if (!loaded()) return;
        gameBus.addListener(EventPriority.LOWEST, LivingDropsEvent.class, Tombstone::onMobDrops);
    }

    private static void onMobDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) return;
        event.getDrops().removeIf(drop -> BuiltInRegistries.ITEM.getKey(drop.getItem().getItem()).getNamespace().equals(MODID));
    }
}
