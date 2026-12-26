package dev.adrift.survival;

import dev.adrift.Adrift;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Mining under water (John's calls: a swimmer can mine an ore or two off an island's coast before the eel comes, and at
 * the speed they'd mine it on land). Minecraft slows mining five times with your head under water (its submerged mining
 * speed) and five times again when you're not standing on something, so a swimmer mines 25 times slower; here neither
 * applies under water. With a stone pickaxe, iron ore takes about a second.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Diving {
    private Diving() {}

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        if (!player.isEyeInFluid(FluidTags.WATER)) return;
        float speed = event.getNewSpeed();
        double submerged = player.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED);
        if (submerged > 0) speed /= (float) submerged;
        if (!player.onGround()) speed *= 5.0F;
        event.setNewSpeed(speed);
    }
}
