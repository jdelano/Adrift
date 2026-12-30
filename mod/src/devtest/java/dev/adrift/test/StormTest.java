package dev.adrift.test;

import dev.adrift.Adrift;
import dev.adrift.hold.Hold;
import dev.adrift.raft.HoldOn;
import dev.adrift.raft.RaftEntity;
import dev.adrift.raft.Weather;
import dev.adrift.registry.ModRegistry;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The in-game test's checks of storms at sea (`/adrifttest storm ...`, with Storms loaded: tools/raft_test.sh --pack and
 * ADRIFT_TEST_STORMS=1): the raft fitted out for them, a hurricane pinned beside it, and what the raft does in its wind.
 */
@EventBusSubscriber(modid = Adrift.MODID)
final class StormTest {
    /** How far the deck reaches from the core's middle (a deck seven blocks square), and where the sail's mast foot, the rain catcher and the anchor are (offsets on the raft). */
    private static final int DECK = 3;
    private static final BlockPos SAIL = new BlockPos(0, 1, -2), CATCHER = new BlockPos(2, 1, 0), ANCHOR = new BlockPos(-2, 1, 0);
    /**
     * A drift being measured: what's left of it, its raft, where it began, the wind summed, the wind's push before the raft
     * takes it up (as its push says, before its weight and top speed), what the raft says it moved by, and who asked.
     */
    private static int left;
    private static RaftEntity measured;
    private static Vec3 start, windSum, raw, expected;
    private static int ticks;
    private static CommandSourceStack asker;

    private StormTest() {}

    private static RaftEntity raft(ServerPlayer player) {
        return player.level().getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(64)).stream()
                .min(Comparator.comparingDouble(raft -> raft.distanceToSqr(player))).orElse(null);
    }

    private static void put(ServerLevel hold, RaftEntity raft, BlockPos local, BlockState state) {
        hold.setBlock(raft.origin().offset(local), state, Block.UPDATE_ALL);
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal("storm: " + text), false);
    }

    static int setup(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RaftEntity raft = raft(player);
        ServerLevel hold = source.getServer().getLevel(Hold.HOLD);
        if (raft == null || hold == null) return 0;
        for (int x = -DECK; x <= DECK; x++) {
            for (int z = -DECK; z <= DECK; z++) {
                if (Math.abs(x) > 1 || Math.abs(z) > 1) put(hold, raft, new BlockPos(x, 0, z), ModRegistry.RAFT_PLANK.get().defaultBlockState());
            }
        }
        for (int up = 0; up < 3; up++) {
            put(hold, raft, SAIL.above(up), ModRegistry.SAIL.get().defaultBlockState().setValue(dev.adrift.raft.SailBlock.FACING, Direction.NORTH)
                    .setValue(dev.adrift.raft.SailBlock.PART, dev.adrift.raft.SailBlock.Part.values()[up]).setValue(dev.adrift.raft.SailBlock.SET, dev.adrift.raft.SailBlock.Set.FULL));
        }
        put(hold, raft, CATCHER, ModRegistry.RAIN_CATCHER.get().defaultBlockState());
        put(hold, raft, ANCHOR, ModRegistry.ANCHOR.get().defaultBlockState().setValue(dev.adrift.raft.AnchorBlock.DROPPED, false));
        say(source, "set up: Storms' weather on " + Weather.on() + "; a deck seven blocks square, a sail set full, a rain catcher, the anchor up");
        return 1;
    }

    static int hurricane(CommandSourceStack source, int east) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RaftEntity raft = raft(player);
        if (raft == null) return 0;
        Vec3 at = raft.position().add(east, 0, 0);
        source.getServer().getCommands().performPrefixedCommand(source, String.format(Locale.ROOT, "storms hurricane 4 %.1f %.1f %.1f pinned 20", at.x, at.y, at.z));
        Vec3 wind = raft.wind();
        say(source, String.format(Locale.ROOT, "a category 4 hurricane pinned %d blocks east; the wind at the raft %.1f m/s", east, wind.length()));
        return 1;
    }

    static int drift(CommandSourceStack source, int duration) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        measured = raft(player);
        if (measured == null) return 0;
        start = measured.position();
        windSum = Vec3.ZERO;
        raw = Vec3.ZERO;
        expected = Vec3.ZERO;
        ticks = 0;
        left = duration;
        asker = source;
        return 1;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (left <= 0 || measured == null) return;
        // The wind this tick, and the push it should give (anchored, only past a gale, a share of it).
        Vec3 wind = measured.wind();
        double gale = wind.length();
        windSum = windSum.add(wind);
        if (!measured.anchored()) {
            raw = raw.add(wind.scale(RaftEntity.PUSH * (1 + RaftEntity.SAIL_CATCH * measured.sailSet())));
            expected = expected.add(measured.blown()).add(dev.adrift.hold.RaftWorld.current(measured.level()));
        } else {
            if (gale > RaftEntity.ANCHOR_HOLDS) raw = raw.add(wind.scale(RaftEntity.PUSH * RaftEntity.DRAG * (gale - RaftEntity.ANCHOR_HOLDS) / gale));
            expected = expected.add(measured.blown());
        }
        ticks++;
        if (--left > 0) return;
        Vec3 moved = measured.position().subtract(start);
        Vec3 meanWind = windSum.scale(1.0 / ticks);
        say(asker, String.format(Locale.ROOT, "%s, %d ticks: moved %.2f blocks (as its pushes say %.2f, %.2f apart; the wind's push untempered %.2f), the wind averaging %.1f m/s, the raft"
                        + " now %.3f a tick (its top %.2f); the sea %.2f, the sail set %.1f",
                measured.anchored() ? "anchored" : "anchor up", ticks, moved.horizontalDistance(), expected.horizontalDistance(),
                moved.subtract(expected).horizontalDistance(), raw.horizontalDistance(), meanWind.length(), measured.blown().horizontalDistance(),
                RaftEntity.STORM_TOP, measured.sea(), measured.sailSet()));
        measured = null;
    }

    static int anchor(CommandSourceStack source, boolean dropped) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RaftEntity raft = raft(player);
        ServerLevel hold = source.getServer().getLevel(Hold.HOLD);
        if (raft == null || hold == null) return 0;
        put(hold, raft, ANCHOR, ModRegistry.ANCHOR.get().defaultBlockState().setValue(dev.adrift.raft.AnchorBlock.DROPPED, dropped));
        say(source, "the anchor " + (dropped ? "dropped" : "raised"));
        return 1;
    }

    static int wave(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RaftEntity raft = raft(player);
        if (raft == null) return 0;
        String before = planks(raft);
        boolean broke = dev.adrift.predator.Predator.wave(source.getLevel(), raft);
        say(source, "a wave broke over the raft: the planks' damage before " + before + (broke ? ", one torn away" : ""));
        return 1;
    }

    /** All the raft's planks' damage, summed, and how many it has. */
    private static String planks(RaftEntity raft) {
        int damage = 0, count = 0;
        for (var entry : raft.grid().entrySet()) {
            if (!entry.getValue().is(ModRegistry.RAFT_PLANK.get())) continue;
            count++;
            damage += entry.getValue().getValue(dev.adrift.raft.RaftPlankBlock.DAMAGE);
        }
        return damage + " over " + count + " planks";
    }

    static int hold(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var attribute = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("storms:wind_resistance"));
        double value = attribute.map(holder -> player.getAttribute(holder)).map(instance -> instance.getValue()).orElse(-1.0);
        RaftEntity raft = raft(player);
        say(source, String.format(Locale.ROOT, "%s, aboard %s: wind resistance %.2f, holding on %s", player.isShiftKeyDown() ? "crouching" : "standing",
                raft != null && raft.isAboard(player.position(), raft.position(), raft.getYRot()), value, HoldOn.holding(player)));
        return 1;
    }

    static int look(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RaftEntity raft = raft(player);
        if (raft == null) return 0;
        var scan = dev.adrift.story.Radar.scan(source.getLevel(), raft.blockPosition(), -1);
        long storms = scan.blips().stream().filter(blip -> blip.kind() >= dev.adrift.story.Radar.STORM).count();
        String hurricane = scan.blips().stream().filter(blip -> blip.kind() == dev.adrift.story.Radar.STORM + Weather.HURRICANE)
                .map(blip -> "its radius " + blip.station() + " blocks, its eye " + Math.round(Math.hypot(blip.x() - raft.getX(), blip.z() - raft.getZ())) + " off")
                .findFirst().orElse("none");
        say(source, "the planks' damage " + planks(raft) + "; the rain catcher " + raft.blockAt(CATCHER) + ", rain where the raft is "
                + source.getLevel().isRainingAt(raft.blockPosition().above(2)) + "; on the radar " + storms + " storm(s), the hurricane " + hurricane);
        return 1;
    }
}
