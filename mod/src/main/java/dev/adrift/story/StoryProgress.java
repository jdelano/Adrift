package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.world.Lighthouses;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The voyage so far, as a tab of advancements, "The Dark Lighthouses" ({@code data/adrift/advancement/story/}): the
 * book, a sail, reaching a light, a keeper's puzzle solved, each light relit, and all nine. The lights are the crew's,
 * so a light relit counts for everyone, those away included (they're given it when they next join).
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class StoryProgress {
    private StoryProgress() {}

    /** Gives a player one of the story's advancements (its one criterion, "done"). */
    public static void award(ServerPlayer player, String name) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(Adrift.id("story/" + name));
        if (holder != null) player.getAdvancements().award(holder, "done");
    }

    /** Light n burns again: everyone has it, and all nine, the road home. */
    static void lit(MinecraftServer server, int n, int count) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            award(player, "light_" + (n + 1));
            if (count == Lighthouses.COUNT) award(player, "road_home");
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        LightsState state = LightsState.get(player.level().getServer());
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            if (state.lit(n)) award(player, "light_" + (n + 1));
        }
        if (state.litCount() == Lighthouses.COUNT) award(player, "road_home");
        if (state.ended()) award(player, "the_rise");
    }

    /** Reaching a light: within its island's reach, checked every two seconds. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (level.getGameTime() % 40 != 0) return;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && Lighthouses.near(level.getSeed(), player.blockPosition()) >= 0) award(player, "landfall");
            // The Rise, where the road ends: the survivors found.
            if (!player.isSpectator() && Survivors.near(level.getSeed(), player.blockPosition())) award(player, "found_them");
        }
    }
}
