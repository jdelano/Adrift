package dev.adrift.survival;

import dev.adrift.Adrift;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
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

    /**
     * The diving mask (John's call: the story's recipes; its plan is in the Third Light's vault): worn with the head
     * under water, a breath lasts three times as long (Minecraft takes a breath's worth each tick; this gives two of
     * every three back).
     */
    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.isEyeInFluid(FluidTags.WATER) || player.tickCount % 3 == 0) return;
        if (!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(dev.adrift.registry.ModRegistry.DIVING_MASK.get())) return;
        if (player.getAirSupply() < player.getMaxAirSupply()) player.setAirSupply(player.getAirSupply() + 1);
    }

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
