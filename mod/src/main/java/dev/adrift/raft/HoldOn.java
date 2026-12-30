package dev.adrift.raft;

import dev.adrift.Adrift;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Holding on in the wind (John's call: storms at sea): Storms' wind pushes players about, and on a raft's deck it would
 * blow them into the sea. Aboard, a player holds on: mostly standing, wholly crouching or at work on something on the deck
 * (Storms' wind resistance);
 * off the raft, as anywhere.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class HoldOn {
    private static final Identifier MODIFIER = Adrift.id("holding_on");
    /**
     * How much of the wind's push a player aboard shrugs off, standing (their footing on the deck: in a hurricane's
     * eyewall they slide across it, and stood there long enough go over) and crouching (holding on: none).
     */
    public static final double STANDING = 0.85, CROUCHING = 1.0;
    /** When each player was last aboard, and last told to crouch (game time). */
    private static final Map<UUID, Long> ABOARD = new HashMap<>(), TOLD = new HashMap<>();
    private static Optional<Holder.Reference<Attribute>> resistance;

    private HoldOn() {}

    private static AttributeInstance resistance(ServerPlayer player) {
        if (resistance == null) resistance = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("storms:wind_resistance"));
        return resistance.map(player::getAttribute).orElse(null);
    }

    /** A player aboard a raft this tick, in a wind so strong (metres a second): standing in a gale, they're told to crouch. */
    static void aboard(ServerPlayer player, double gale) {
        AttributeInstance instance = resistance(player);
        if (instance == null) return;
        long now = player.level().getGameTime();
        ABOARD.put(player.getUUID(), now);
        // Crouching, or busy at something on the deck (its screen open: the radio, the still), they hold on.
        double hold = player.isShiftKeyDown() || player.containerMenu != player.inventoryMenu ? CROUCHING : STANDING;
        if (hold < 1.0 && gale > RaftEntity.GALE && now - TOLD.getOrDefault(player.getUUID(), -1000L) > 400) {
            TOLD.put(player.getUUID(), now);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.hold_on"));
        }
        AttributeModifier held = instance.getModifier(MODIFIER);
        if (held == null || held.amount() != hold) instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, hold, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Whether a player holds on (aboard, crouching, with Storms' weather about). */
    public static boolean holding(ServerPlayer player) {
        AttributeInstance instance = resistance(player);
        AttributeModifier now = instance == null ? null : instance.getModifier(MODIFIER);
        return now != null && now.amount() >= CROUCHING;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Long last = ABOARD.get(player.getUUID());
        if (last == null || player.level().getGameTime() - last < 5) return;
        ABOARD.remove(player.getUUID());
        AttributeInstance instance = resistance(player);
        if (instance != null) instance.removeModifier(MODIFIER);
    }
}
