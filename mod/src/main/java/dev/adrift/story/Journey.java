package dev.adrift.story;

import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.AnchorBlock;
import dev.adrift.raft.RaftEntity;
import dev.adrift.raft.SailBlock;
import dev.adrift.registry.ModRegistry;
import dev.adrift.world.Lighthouses;
import dev.adrift.world.StoryIsland;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

/**
 * A journey to a stage of the voyage, for trying it out (John's call: commands to test each stage; {@code /adrift journey},
 * an operator's): the story set as it stands then (the lights before it solved and lit, their lamps and vaults on their
 * islands with them: {@link Lights#sync}; the voyage's advancements so far, which write the journal's entries), the
 * first raft refitted as a crew would have it by then, berthed in open water off the place with its anchor down, its
 * crew aboard, and the player given what they'd carry: the plans studied, the lens and the chart for the light ahead,
 * the resonator's parts so far, tools and food.
 *
 * <p>Its raft replaces whatever the raft held but its core (the core stays; what was on the raft is gone, chests and
 * all), its kit what the player carried (but the story book), and its story the world's (a stage before one reached
 * unlights the lights after it).
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = dev.adrift.Adrift.MODID)
public final class Journey {
    /** A stage: where (a light, 0 to 8; or the drowned tower, or the Rise), and how many lights burn by then. */
    public record Stage(String name, int light, boolean tower, boolean rise, int lit) {}

    /**
     * A raft on its way: where it's going, who's going with it, how far off the place that is, and how long it's waited.
     * It's moved once its berth's chunk is loaded with its entities (forced loaded meanwhile): moved into a chunk whose
     * entities aren't loaded, the game stops keeping track of it, and it's lost there.
     */
    private record Move(ServerLevel level, BlockPos berth, List<java.util.UUID> crew, CommandSourceStack source, String name, int distance, int[] waited) {}

    private static final List<Move> MOVES = new ArrayList<>();
    /** Berths forced loaded, and when to let them go (the crew's own nearness keeps them loaded by then). */
    private static final java.util.Map<BlockPos, Integer> FORCED = new java.util.HashMap<>();
    /** The longest a move waits for its berth to load, in ticks, before it goes anyway. */
    private static final int WAIT_AT_MOST = 600;

    private Journey() {}

    /** Arriving at light n (0 to 8): the lights before it burn. */
    public static Stage light(int n) {
        return new Stage(Lighthouses.name(n), n, false, false, n);
    }

    /** At the drowned tower, west of the Fifth, the Fifth lit. */
    public static Stage tower() {
        return new Stage("the drowned tower", -1, true, false, 5);
    }

    /** At the Rise, all nine lit. */
    public static Stage rise() {
        return new Stage("the Rise", -1, false, true, Lighthouses.COUNT);
    }

    public static int run(CommandSourceStack source, Stage stage) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        ServerLevel ocean = server.overworld();
        ServerLevel hold = server.getLevel(Hold.HOLD);
        RaftEntity ship = RaftWorld.get(server).firstShip();
        if (ship == null || hold == null || ship.level() != ocean) {
            source.sendFailure(Component.literal("The raft isn't sailing here (be on it, or near it, in the ocean world)."));
            return 0;
        }
        long seed = ocean.getSeed();
        // Where, and where from (so the raft lies off the side a crew comes in on).
        BlockPos target, from;
        double off;
        if (stage.rise()) {
            target = Survivors.at(seed);
            from = Lighthouses.at(seed, Lighthouses.COUNT - 1);
            off = Survivors.REACH + 16;
        } else if (stage.tower()) {
            target = DrownedTower.at(seed);
            BlockPos fifth = Lighthouses.at(seed, 4);
            from = target.offset(target.getX() - fifth.getX(), 0, target.getZ() - fifth.getZ());
            off = 14;
        } else if (stage.light() == 0) {
            // The First's island is all cliffs but for her cove: off its mouth, just past the cove's shelf.
            target = Lighthouses.at(seed, 0);
            double cove = dev.adrift.world.FirstLight.coveAngle(Lighthouses.islandSeed(seed, 0));
            from = target.offset((int) Math.round(Math.cos(cove) * 100), 0, (int) Math.round(Math.sin(cove) * 100));
            off = dev.adrift.world.FirstLight.COVE_SHORE * StoryIsland.SKIRT + 12;
        } else if (stage.light() == 2) {
            // The Third's: off her landing, on the south side, in her fog.
            target = Lighthouses.at(seed, 2);
            from = target.offset(0, 0, 100);
            off = dev.adrift.world.ThirdLight.southShore(Lighthouses.islandSeed(seed, 2)) + 22;
        } else if (stage.light() == 1) {
            // The Second's: off the end of her quay, on the south side.
            target = Lighthouses.at(seed, 1);
            from = target.offset(0, 0, 100);
            off = dev.adrift.world.SecondLight.quayEnd(Lighthouses.islandSeed(seed, 1)) + 16;
        } else {
            target = Lighthouses.at(seed, stage.light());
            from = Lighthouses.at(seed, stage.light() - 1);
            off = StoryIsland.reach() + 12;
        }
        BlockPos berth = berth(ocean, target, from, off);
        if (berth == null) {
            source.sendFailure(Component.literal("Found no open sea near " + stage.name() + " to berth the raft in."));
            return 0;
        }
        // The story as it stands then.
        LightsState.get(server).setProgress(stage.lit());
        for (int n = 0; n < Lighthouses.COUNT; n++) Lights.sync(ocean, n);
        StoryProgress.sendRoad(server);
        // The raft refitted and the player's kit, then the raft taken there with its crew, once its berth is loaded.
        List<java.util.UUID> crew = new ArrayList<>();
        for (ServerPlayer someone : ocean.players()) {
            if (someone == player || someone.distanceTo(ship) < 24) crew.add(someone.getUUID());
        }
        refit(hold, ship, stage.lit());
        teach(player, stage.lit());
        award(server, player, stage);
        kit(player, seed, stage);
        int distance = (int) Math.round(Math.sqrt(berth.distSqr(target.atY(berth.getY()))));
        var chunk = net.minecraft.world.level.ChunkPos.containing(berth);
        RaftWorld.TICKETS.forceChunk(ocean, berth, chunk.x(), chunk.z(), true, true);
        FORCED.put(berth, -1);
        MOVES.add(new Move(ocean, berth, crew, source, stage.name(), distance, new int[1]));
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "Journey to %s (it stands at %d, %d): %d of the nine lights burning; the raft "
                + "refitted for it, and setting off for open sea %d blocks off at %d, %d.", stage.name(), target.getX(), target.getZ(), stage.lit(), distance,
                berth.getX(), berth.getZ())), true);
        return 1;
    }

    /** Rafts on their way moved once their berths are loaded, and berths let go of a while after. */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (var moves = MOVES.iterator(); moves.hasNext(); ) {
            Move move = moves.next();
            boolean loaded = move.level().areEntitiesActuallyLoadedAndTicking(net.minecraft.world.level.ChunkPos.containing(move.berth()));
            if ((++move.waited()[0] < 2 || !loaded) && move.waited()[0] < WAIT_AT_MOST) continue;
            moves.remove();
            RaftEntity ship = RaftWorld.get(server).firstShip();
            if (ship == null) {
                move.source().sendFailure(Component.literal("The raft was lost on its way to " + move.name() + "."));
                continue;
            }
            ship.teleportTo(move.berth().getX() + 0.5, move.berth().getY(), move.berth().getZ() + 0.5);
            RaftWorld.get(server).seen(ship);
            dev.adrift.Adrift.LOGGER.info("Journey: the raft moved to {} after {} ticks' wait (its chunk's entities loaded {})", ship.blockPosition(), move.waited()[0], loaded);
            int aboard = 0;
            for (java.util.UUID id : move.crew()) {
                ServerPlayer someone = server.getPlayerList().getPlayer(id);
                if (someone == null) continue;
                RaftWorld.reboard(someone);
                aboard++;
            }
            FORCED.put(move.berth(), server.getTickCount() + 400);
            int crew = aboard;
            move.source().sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "The raft is anchored %d blocks off %s, %d aboard.", move.distance(),
                    move.name(), crew)), true);
        }
        for (var forced = FORCED.entrySet().iterator(); forced.hasNext(); ) {
            var berth = forced.next();
            if (berth.getValue() < 0 || server.getTickCount() < berth.getValue()) continue;
            var chunk = net.minecraft.world.level.ChunkPos.containing(berth.getKey());
            RaftWorld.TICKETS.forceChunk(server.overworld(), berth.getKey(), chunk.x(), chunk.z(), false, true);
            forced.remove();
        }
    }

    /**
     * Open sea off a place, a distance out toward where a crew comes from (and further, or round to either side, until
     * there's room: as open as where the first raft is launched).
     */
    static BlockPos berth(ServerLevel level, BlockPos target, BlockPos from, double distance) {
        double dx = from.getX() - target.getX(), dz = from.getZ() - target.getZ(), length = Math.sqrt(dx * dx + dz * dz);
        double heading = length < 1 ? 0 : Math.atan2(dz, dx);
        for (int turn : new int[] {0, 30, -30, 60, -60, 90, -90, 120, -120, 150, -150, 180}) {
            double angle = heading + Math.toRadians(turn);
            for (int out = 0; out <= 96; out += 12) {
                int x = (int) Math.floor(target.getX() + Math.cos(angle) * (distance + out)), z = (int) Math.floor(target.getZ() + Math.sin(angle) * (distance + out));
                BlockPos water = RaftWorld.openWaterAt(level, x, z);
                if (water != null) return water;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- the raft

    /**
     * The raft as a crew would have it with this many lights burning: a five-square deck at first (the helm and a sail,
     * the anchor, the still, a chest of stores, a crafting table, a hammock, a flotsam net); from the First's vault on,
     * seven-square, with a rain catcher, a paddle wheel and the radio (a direction finder with a cell, three aerial masts);
     * then a chart table (the Second's plan), a fish trap (the Fourth's), the infuser with the deck's edge infused and a
     * second paddle wheel (the Fifth's), a planter (the Sixth's), a warding lantern (the Seventh's), and a third wheel.
     */
    static void refit(ServerLevel hold, RaftEntity ship, int lit) {
        BlockPos origin = ship.origin();
        // All but the core taken off, top down, nothing dropped.
        List<BlockPos> old = new ArrayList<>(ship.grid().keySet());
        old.sort(Comparator.comparingInt((BlockPos pos) -> pos.getY()).reversed());
        for (BlockPos local : old) {
            BlockPos at = origin.offset(local);
            if (hold.getBlockState(at).is(ModRegistry.RAFT_CORE.get())) continue;
            if (hold.getBlockEntity(at) instanceof Clearable contents) contents.clearContent();
            hold.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
        int reach = lit >= 1 ? 3 : 2;
        // The deck: raft planks round the core, its outer ring carbon-infused once there's an infuser.
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                boolean edge = Math.max(Math.abs(x), Math.abs(z)) == reach;
                put(hold, origin, x, 0, z, (edge && lit >= 5 ? ModRegistry.REINFORCED_RAFT_PLANK : ModRegistry.RAFT_PLANK).get().defaultBlockState());
            }
        }
        // The helm at the bow (north), a sail set amidships behind it, the anchor down.
        put(hold, origin, 0, 1, -2, ModRegistry.HELM.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        for (int up = 0; up < 3; up++) {
            put(hold, origin, 0, 1 + up, 2, ModRegistry.SAIL.get().defaultBlockState().setValue(SailBlock.FACING, Direction.NORTH)
                    .setValue(SailBlock.PART, SailBlock.Part.values()[up]).setValue(SailBlock.SET, SailBlock.Set.FULL));
        }
        put(hold, origin, -2, 1, 0, ModRegistry.ANCHOR.get().defaultBlockState().setValue(AnchorBlock.DROPPED, true));
        put(hold, origin, 2, 1, 0, ModRegistry.STILL.get().defaultBlockState());
        put(hold, origin, 2, 1, -2, Blocks.CRAFTING_TABLE.defaultBlockState());
        put(hold, origin, 1, 1, 2, ModRegistry.HAMMOCK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST)
                .setValue(BedBlock.PART, BedPart.FOOT));
        put(hold, origin, 2, 1, 2, ModRegistry.HAMMOCK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST)
                .setValue(BedBlock.PART, BedPart.HEAD));
        put(hold, origin, -1, 0, -reach - 1, ModRegistry.FLOTSAM_NET.get().defaultBlockState());
        put(hold, origin, -2, 1, -2, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        if (hold.getBlockEntity(origin.offset(-2, 1, -2)) instanceof Container chest) {
            int slot = 0;
            for (ItemStack stack : new ItemStack[] {new ItemStack(ModRegistry.RAFT_PLANK_ITEM.get(), 32), new ItemStack(ModRegistry.DRIFTWOOD.get(), 64),
                    new ItemStack(ModRegistry.PLASTIC.get(), 24), new ItemStack(ModRegistry.SCRAP.get(), 24), new ItemStack(Items.KELP, 24),
                    new ItemStack(ModRegistry.CUP.get(), 4), new ItemStack(Items.GLASS_BOTTLE, 4), new ItemStack(Items.WHEAT_SEEDS, 8)}) {
                chest.setItem(slot++, stack);
            }
        }
        if (lit >= 1) {
            put(hold, origin, -2, 1, 2, ModRegistry.RAIN_CATCHER.get().defaultBlockState());
            put(hold, origin, -2, 1, -3, ModRegistry.DIRECTION_FINDER.get().defaultBlockState().setValue(DirectionFinderBlock.FACING, Direction.SOUTH));
            if (hold.getBlockEntity(origin.offset(-2, 1, -3)) instanceof Container finder) finder.setItem(0, new ItemStack(ModRegistry.BRINE_CELL.get()));
            for (int up = 0; up < 3; up++) put(hold, origin, -3, 1 + up, -3, ModRegistry.AERIAL_MAST.get().defaultBlockState());
        }
        if (lit >= 2) put(hold, origin, 2, 1, -3, ModRegistry.CHART_TABLE.get().defaultBlockState());
        if (lit >= 4) put(hold, origin, 1, 0, -reach - 1, ModRegistry.FISH_TRAP.get().defaultBlockState());
        if (lit >= 5) put(hold, origin, -3, 1, 1, ModRegistry.INFUSER.get().defaultBlockState());
        if (lit >= 6) put(hold, origin, 3, 1, 1, ModRegistry.PLANTER.get().defaultBlockState());
        if (lit >= 7) put(hold, origin, 3, 1, -1, ModRegistry.WARD_LANTERN.get().defaultBlockState());
        // Paddle wheels at the stern: one from the First's vault, two from the Fifth's, three by the Ninth.
        int wheels = lit >= 8 ? 3 : lit >= 5 ? 2 : lit >= 1 ? 1 : 0;
        int[] wheelX = {-1, 1, 0};
        for (int i = 0; i < wheels; i++) {
            put(hold, origin, wheelX[i], 1, 3, ModRegistry.PADDLE_WHEEL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        }
    }

    private static void put(ServerLevel hold, BlockPos origin, int x, int y, int z, BlockState state) {
        hold.setBlock(origin.offset(x, y, z), state, Block.UPDATE_ALL);
    }

    // ---------------------------------------------------------------- the crew

    /** The plans a crew has studied by then: the First's rain catcher once its hut is found, and each vault's. */
    static void teach(ServerPlayer player, int lit) {
        List<Item> plans = new ArrayList<>();
        if (lit >= 1) plans.addAll(List.of(ModRegistry.PLAN_RAIN_CATCHER.get(), ModRegistry.PLAN_PADDLE_WHEEL.get(), ModRegistry.PLAN_DIRECTION_FINDER.get()));
        if (lit >= 2) plans.addAll(List.of(ModRegistry.PLAN_CHART_TABLE.get(), ModRegistry.PLAN_IRON_HOOK.get()));
        if (lit >= 3) plans.add(ModRegistry.PLAN_DIVING_MASK.get());
        if (lit >= 4) plans.add(ModRegistry.PLAN_FISH_TRAP.get());
        if (lit >= 5) plans.add(ModRegistry.PLAN_INFUSER.get());
        if (lit >= 6) plans.add(ModRegistry.PLAN_PLANTER.get());
        if (lit >= 7) plans.add(ModRegistry.PLAN_WARD_LANTERN.get());
        for (Item plan : plans) ((PlanItem) plan).teach(player);
    }

    /** The voyage's advancements by then (which write the journal's entries): a sail, and each light found, solved and lit. */
    static void award(MinecraftServer server, ServerPlayer player, Stage stage) {
        StoryProgress.award(player, "under_sail");
        if (stage.lit() >= 1) {
            StoryProgress.award(player, "landfall");
            StoryProgress.award(player, "keepers_secret");
        }
        // The lights are the crew's: everyone has those lit.
        for (ServerPlayer someone : server.getPlayerList().getPlayers()) {
            for (int n = 0; n < stage.lit(); n++) StoryProgress.award(someone, "light_" + (n + 1));
            if (stage.lit() == Lighthouses.COUNT) StoryProgress.award(someone, "road_home");
        }
        if (stage.rise()) {
            StoryProgress.award(player, "lower_lab");
            StoryProgress.award(player, "resonator");
        }
    }

    /**
     * What the player carries then, in place of what they had (but the story book): the spear, the hammer, a hook, a
     * pickaxe, food and water and bandages, driftwood; the
     * light ahead's lens and its keeper's chart (from the vault before; the First's lens is in her own hut), each part
     * of the resonator found so far, a diving mask from the Third's plan on; at the Rise, the resonator made and tuned's
     * makings (the observatory's data) and Maren's letter.
     */
    static void kit(ServerPlayer player, long seed, Stage stage) {
        int lit = stage.lit();
        List<ItemStack> kit = new ArrayList<>(List.of(new ItemStack(Items.COPPER_SPEAR), new ItemStack(ModRegistry.HAMMER.get()),
                new ItemStack(lit >= 2 ? ModRegistry.IRON_HOOK.get() : ModRegistry.HOOK_ITEM.get()),
                new ItemStack(lit >= 1 ? Items.IRON_PICKAXE : Items.STONE_PICKAXE), new ItemStack(ModRegistry.COOKED_EEL.get(), 16),
                new ItemStack(ModRegistry.FRESH_WATER_CUP.get(), 3), new ItemStack(ModRegistry.KELP_BANDAGE.get(), 4),
                new ItemStack(ModRegistry.DRIFTWOOD.get(), 16)));
        if (lit >= 1) kit.add(new ItemStack(ModRegistry.BRINE_CELL.get()));
        if (lit >= 3) kit.add(new ItemStack(ModRegistry.DIVING_MASK.get()));
        if (lit >= 1 && lit < Lighthouses.COUNT) {
            // The last vault opened: the lens for the light ahead, and the chart to her.
            for (ItemStack stack : Lights.vault(seed, lit - 1)) {
                if (stack.is(ModRegistry.LAMP_LENS.get()) || stack.is(Items.WRITTEN_BOOK)) kit.add(stack);
            }
        }
        if (stage.rise()) {
            kit.add(new ItemStack(ModRegistry.FAULT_RESONATOR_ITEM.get()));
            kit.add(new ItemStack(ModRegistry.OBSERVATORY_DATA.get()));
            for (ItemStack stack : Lights.vault(seed, Lighthouses.COUNT - 1)) {
                if (stack.is(Items.WRITTEN_BOOK)) kit.add(stack);
            }
        } else {
            for (int n = 0; n < lit; n++) kit.add(new ItemStack(ModRegistry.RESONATOR_PARTS.get(n).get()));
        }
        // In place of what they carried (all but the story book, whose journal goes on), so journeys don't pile up.
        ItemStack book = Journal.storyBook(player);
        ItemStack kept = book == null ? ItemStack.EMPTY : book.copy();
        player.getInventory().clearContent();
        if (!kept.isEmpty()) player.getInventory().add(kept);
        for (ItemStack stack : kit) player.getInventory().placeItemBackInInventory(stack);
    }
}
