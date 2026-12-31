package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.world.Lighthouses;
import net.minecraft.core.BlockPos;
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

    /**
     * The road's state, for the players' games to draw the lamps' beams (client/LampRenderer): which lights burn, and where
     * the Rise is (where every beam points once all nine burn: Maren's "look along the beams"); and where the Third stands,
     * for the fog round her while she's dark (client/ThirdFog).
     */
    public record Road(int lit, int riseX, int riseZ, int thirdX, int thirdZ) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        public static final Type<Road> TYPE = new Type<>(Adrift.id("road"));
        public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Road> STREAM_CODEC = net.minecraft.network.codec.StreamCodec.composite(
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Road::lit, net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Road::riseX,
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Road::riseZ, net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Road::thirdX,
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Road::thirdZ, Road::new);

        @Override
        public Type<Road> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegister(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(Road.TYPE, Road.STREAM_CODEC);
    }

    /** The road's state, to one player's game. */
    public static void sendRoad(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        LightsState state = LightsState.get(server);
        int lit = 0;
        for (int n = 0; n < Lighthouses.COUNT; n++) if (state.lit(n)) lit |= 1 << n;
        var rise = Survivors.at(server.overworld().getSeed());
        var third = Lighthouses.at(server.overworld().getSeed(), 2);
        player.connection.send(new Road(lit, rise.getX(), rise.getZ(), third.getX(), third.getZ()));
    }

    /** The road's state, to everyone's game (a light relit). */
    public static void sendRoad(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) sendRoad(player);
    }

    /** Gives a player one of the story's advancements (its one criterion, "done"). */
    public static void award(ServerPlayer player, String name) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(Adrift.id("story/" + name));
        if (holder != null) player.getAdvancements().award(holder, "done");
    }

    /** Light n burns again: everyone has it, and all nine, the road home. */
    static void lit(MinecraftServer server, int n, int count) {
        sendRoad(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            award(player, "light_" + (n + 1));
            if (count == Lighthouses.COUNT) award(player, "road_home");
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        sendRoad(player);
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
            // All nine lit, the camp answers the road (Maren: "We saw the beams cross from here"): the first time anyone
            // comes within sight of the Rise, its signal fires are found burning.
            BlockPos rise = Survivors.at(level.getSeed());
            LightsState state = LightsState.get(level.getServer());
            if (!state.answered() && state.litCount() == Lighthouses.COUNT && player.distanceToSqr(rise.getX(), player.getY(), rise.getZ()) < 160 * 160) {
                Survivors.lightSignals(level);
                state.setAnswered(true);
            }
        }
    }
}
