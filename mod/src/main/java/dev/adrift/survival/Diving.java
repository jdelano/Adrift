package dev.adrift.survival;

import dev.adrift.Adrift;
import net.minecraft.tags.FluidTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Mining under water (John's call: a swimmer can mine an ore or two off an island's coast before the eel comes).
 * Minecraft slows mining five times with your head under water and five times again when you're not standing on
 * something, so a swimmer mines 25 times slower; here a swimmer mines as one standing on the seabed does, only the first.
 * With a stone pickaxe, iron ore takes about five seconds.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Diving {
    private Diving() {}

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        if (!player.onGround() && player.isEyeInFluid(FluidTags.WATER)) event.setNewSpeed(event.getNewSpeed() * 5.0F);
    }
}
