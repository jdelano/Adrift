package dev.adrift.test;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.adrift.Adrift;
import dev.adrift.flotsam.FlotsamSpawner;
import dev.adrift.predator.Predator;
import dev.adrift.registry.ModRegistry;
import dev.adrift.world.Current;
import dev.adrift.world.IslandPiece;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The in-game test's commands (dev runs only: mod/src/devtest isn't in the mod's jar).
 *
 *   /adrifttest island <x> <z> <radius>   builds an island there, round, rising 4 above the water, wherever it is
 *                                         (the world's own islands keep out of the current's drift lane)
 *   /adrifttest current <factor>          speeds the current up (1 is as in play)
 *   /adrifttest flotsam on|off            sets flotsam afloat round rafts, or not (off also clears what's afloat)
 *   /adrifttest predator on|off           lets the predator come, or not (off also sends away any that's near)
 *   /adrifttest predator swim <ticks>     the next swim's hunt comes after this many ticks, not 15 to 45 seconds
 *   /adrifttest predator visit <ticks>    sends the nearest raft its visit now, chewing a plank through in this many ticks
 *   /adrifttest still <ticks>             a still's batch boils fresh in this many ticks, not thirty seconds
 *   /adrifttest lighthouse <n> <x> <z>    builds light n's island and lighthouse there, and makes it light n's place
 *   /adrifttest lighthouse <n> upcurrent <d>  the same, d blocks up the current from the player (where no drift takes the raft)
 *   /adrifttest lighthouse answer <n>     says light n's puzzle's answer: the pieces to click, in order, from its middle
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class TestCommands {
    private TestCommands() {}

    private static dev.adrift.world.DrownedTowerPiece builtTower;
    private static int[] builtRise;
    /** What waits to be done, a thing a tick (building the test's Rise a chunk at a time). */
    private static final java.util.ArrayDeque<Runnable> LATER = new java.util.ArrayDeque<>();

    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        Runnable next = LATER.poll();
        if (next != null) next.run();
    }

    /** The test's Rise, built: its survivors round the fire, and its signal fires unlit. */
    private static void reportRise(net.minecraft.commands.CommandSourceStack source, ServerLevel level, int x, int z, int water) {
        var survivors = level.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(x - 16, water - 4, z - 16, x + 16, water + 20, z + 16),
                entity -> entity.entityTags().contains(dev.adrift.story.Survivors.TAG));
        int unlit = 0;
        int y = dev.adrift.world.RisePiece.ground(water) + 3;
        for (int[] at : new int[][] {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
            var fire = level.getBlockState(new BlockPos(x + at[0], y, z + at[1]));
            if (fire.is(net.minecraft.world.level.block.Blocks.CAMPFIRE) && !fire.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) unlit++;
        }
        int fires = unlit;
        String names = survivors.stream().map(entity -> entity.getName().getString()).sorted().toList().toString();
        var set = level.getBlockState(new BlockPos(x + 1, y - 2, z - 7));
        source.sendSuccess(() -> Component.literal("the Rise at " + x + ", " + z + " (water " + water + "): survivors "
                + survivors.size() + " " + names + ", the camp's ground at " + dev.adrift.world.RisePiece.ground(water) + ", signal fires unlit " + fires
                + ", Maren's set " + set), false);
    }

    /** The test Rise's signal fires: counted lit (light null), or each set lit or out (and counted). */
    private static int signalFires(ServerLevel level, Boolean light) {
        if (builtRise == null) return 0;
        int count = 0;
        int y = dev.adrift.world.RisePiece.ground(builtRise[2]) + 3;
        for (int[] at : new int[][] {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
            BlockPos pos = new BlockPos(builtRise[0] + at[0], y, builtRise[1] + at[1]);
            var fire = level.getBlockState(pos);
            if (!fire.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)) continue;
            if (light == null) {
                if (fire.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) count++;
            } else {
                level.setBlock(pos, fire.setValue(net.minecraft.world.level.block.CampfireBlock.LIT, light), 3);
                count++;
            }
        }
        return count;
    }

    /** What a chest holds, as text: counts and items, and books' titles, pages and whether they say a way somewhere. */
    private static String contents(ServerLevel level, BlockPos pos) {
        StringBuilder held = new StringBuilder();
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container chest) {
            for (int i = 0; i < chest.getContainerSize(); i++) {
                var stack = chest.getItem(i);
                if (stack.isEmpty()) continue;
                var book = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem());
                if (book != null) {
                    boolean way = book.pages().stream().anyMatch(page -> page.raw().getString().contains("blocks to the"));
                    held.append(" \"").append(book.title().raw()).append("\" (").append(book.pages().size()).append(" pages").append(way ? ", the way to the Rise" : "").append(')');
                }
            }
        }
        return held.toString();
    }
    private static int litBefore;
    private static BlockPos builtResonator;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("adrifttest").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("island").then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("z", IntegerArgumentType.integer()).then(Commands.argument("radius", IntegerArgumentType.integer(3, 20))
                                .executes(context -> {
                                    ServerLevel level = context.getSource().getLevel();
                                    int x = IntegerArgumentType.getInteger(context, "x");
                                    int z = IntegerArgumentType.getInteger(context, "z");
                                    int radius = IntegerArgumentType.getInteger(context, "radius");
                                    int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                                    int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                                    IslandPiece island = new IslandPiece(x, z, water, floor, radius, radius, 0, 4, x * 31L + z);
                                    island.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                                            island.getBoundingBox(), new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4), new BlockPos(x, water, z));
                                    context.getSource().sendSuccess(() -> Component.literal("island at " + x + ", " + z + ", water " + water + ", floor " + floor), false);
                                    return 1;
                                })))))
                .then(Commands.literal("tower").then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("z", IntegerArgumentType.integer()).executes(context -> {
                            // The drowned tower, built there, and made its place.
                            ServerLevel level = context.getSource().getLevel();
                            int x = IntegerArgumentType.getInteger(context, "x");
                            int z = IntegerArgumentType.getInteger(context, "z");
                            level.getChunk(x >> 4, z >> 4);
                            int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                            var tower = new dev.adrift.world.DrownedTowerPiece(x, z, water, floor);
                            dev.adrift.story.DrownedTower.testAt = new BlockPos(x, 0, z);
                            builtTower = tower;
                            tower.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                                    tower.getBoundingBox(), new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4), new BlockPos(x, water, z));
                            BlockPos chest = tower.hallChest();
                            context.getSource().sendSuccess(() -> Component.literal("drowned tower at " + x + ", " + z + ", water " + water + ", floor " + floor + ": "
                                    + tower.floors() + " floors, the top at " + tower.getBoundingBox().maxY() + ", the hall's chest at " + chest.getX() + " "
                                    + chest.getY() + " " + chest.getZ()), false);
                            return 1;
                        })))
                        .then(Commands.literal("check").executes(context -> {
                            // Are its pockets still dry (water can't rise into them), and what's in its hall?
                            ServerLevel level = context.getSource().getLevel();
                            var tower = builtTower;
                            if (tower == null) return 0;
                            int dry = 0;
                            for (int k = 0; k < tower.floors(); k++) if (level.getBlockState(tower.pocket(k)).isAir()) dry++;
                            StringBuilder held = new StringBuilder();
                            if (level.getBlockEntity(tower.hallChest()) instanceof net.minecraft.world.Container chest) {
                                for (int i = 0; i < chest.getContainerSize(); i++) {
                                    var stack = chest.getItem(i);
                                    if (stack.isEmpty()) continue;
                                    var book = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                                    held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem()).append(book == null ? "" : " \"" + book.title().raw() + "\"");
                                }
                            }
                            int pockets = dry;
                            BlockPos pocket = tower.pocket(1);
                            String swimming = context.getSource().getEntity() instanceof net.minecraft.world.entity.player.Player player
                                    ? "" + dev.adrift.predator.Predator.swimming(player) : "?";
                            context.getSource().sendSuccess(() -> Component.literal("the drowned tower's pockets dry: " + pockets + " of " + tower.floors()
                                    + "; its hall's chest holds" + held + "; a pocket at " + pocket.getX() + " " + pocket.getY() + " " + pocket.getZ()
                                    + "; the eel counts the player swimming in deep water: " + swimming), false);
                            return 1;
                        })))
                .then(Commands.literal("wreck").then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("z", IntegerArgumentType.integer()).executes(context -> {
                            // An island with a wreck beside it, as one in three of the world's islands has.
                            ServerLevel level = context.getSource().getLevel();
                            int x = IntegerArgumentType.getInteger(context, "x");
                            int z = IntegerArgumentType.getInteger(context, "z");
                            // Loaded first: an unloaded chunk's height maps read as the world's bottom.
                            level.getChunk(x >> 4, z >> 4);
                            int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                            IslandPiece island = new IslandPiece(x, z, water, floor, 7, 6, 0.4F, 3, x * 31L + z);
                            dev.adrift.world.WreckPiece wreck = dev.adrift.world.WreckPiece.beside(island, net.minecraft.util.RandomSource.create(x * 7L + z));
                            for (var piece : java.util.List.<net.minecraft.world.level.levelgen.structure.StructurePiece>of(island)) {
                                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                                        piece.getBoundingBox(), new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4), new BlockPos(x, water, z));
                            }
                            if (wreck == null) {
                                context.getSource().sendFailure(Component.literal("no wreck beside the island at " + x + ", " + z + " (water " + water + ", floor " + floor + ")"));
                                return 0;
                            }
                            wreck.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                                    wreck.getBoundingBox(), new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4), new BlockPos(x, water, z));
                            BlockPos captain = wreck.captainsChest(), cargo = wreck.cargoChest();
                            StringBuilder held = new StringBuilder();
                            if (level.getBlockEntity(captain) instanceof net.minecraft.world.Container chest) {
                                for (int i = 0; i < chest.getContainerSize(); i++) {
                                    var stack = chest.getItem(i);
                                    if (stack.isEmpty()) continue;
                                    var book = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                                    held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem()).append(book == null ? "" : " \"" + book.title().raw() + "\"");
                                }
                            }
                            String loot = level.getBlockEntity(cargo) instanceof net.minecraft.world.RandomizableContainer container && container.getLootTable() != null
                                    ? container.getLootTable().identifier().toString() : "none";
                            int top = wreck.getBoundingBox().maxY();
                            context.getSource().sendSuccess(() -> Component.literal("wreck at " + captain.getX() + ", " + captain.getY() + ", " + captain.getZ()
                                    + " (water " + water + ", her highest block " + top + "); the captain's chest holds" + held + "; the cargo chest's loot " + loot), false);
                            return 1;
                        }))))
                .then(Commands.literal("current").then(Commands.argument("factor", DoubleArgumentType.doubleArg(0, 100)).executes(context -> {
                    Current.testFactor = DoubleArgumentType.getDouble(context, "factor");
                    context.getSource().sendSuccess(() -> Component.literal("current x" + Current.testFactor), false);
                    return 1;
                })))
                .then(Commands.literal("flotsam")
                        .then(Commands.literal("on").executes(context -> {
                            FlotsamSpawner.enabled = true;
                            context.getSource().sendSuccess(() -> Component.literal("flotsam on"), false);
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(context -> {
                            FlotsamSpawner.enabled = false;
                            int cleared = 0;
                            for (ServerLevel level : context.getSource().getServer().getAllLevels()) {
                                for (var piece : level.getEntities(ModRegistry.FLOTSAM.get(), piece -> true)) {
                                    piece.discard();
                                    cleared++;
                                }
                            }
                            int count = cleared;
                            context.getSource().sendSuccess(() -> Component.literal("flotsam off, " + count + " cleared"), false);
                            return 1;
                        })))
                .then(Commands.literal("still").then(Commands.argument("ticks", IntegerArgumentType.integer(1)).executes(context -> {
                    dev.adrift.survival.StillBlock.testBoil = IntegerArgumentType.getInteger(context, "ticks");
                    context.getSource().sendSuccess(() -> Component.literal("a still boils in " + dev.adrift.survival.StillBlock.testBoil + " ticks"), false);
                    return 1;
                })))
                .then(Commands.literal("fishtrap").then(Commands.argument("ticks", IntegerArgumentType.integer(1)).executes(context -> {
                    dev.adrift.survival.FishTrapBlockEntity.testCatch = IntegerArgumentType.getInteger(context, "ticks");
                    context.getSource().sendSuccess(() -> Component.literal("a fish trap catches every " + dev.adrift.survival.FishTrapBlockEntity.testCatch + " ticks"), false);
                    return 1;
                })))
                .then(Commands.literal("infuser").then(Commands.argument("ticks", IntegerArgumentType.integer(1)).executes(context -> {
                    dev.adrift.survival.InfuserBlockEntity.testInfuse = IntegerArgumentType.getInteger(context, "ticks");
                    context.getSource().sendSuccess(() -> Component.literal("an infuser infuses a piece every " + dev.adrift.survival.InfuserBlockEntity.testInfuse + " ticks"), false);
                    return 1;
                })))
                .then(Commands.literal("planter").then(Commands.argument("ticks", IntegerArgumentType.integer(1)).executes(context -> {
                    dev.adrift.survival.PlanterBlockEntity.testStage = IntegerArgumentType.getInteger(context, "ticks");
                    context.getSource().sendSuccess(() -> Component.literal("a planter's crop grows a stage every " + dev.adrift.survival.PlanterBlockEntity.testStage + " ticks"), false);
                    return 1;
                })))
                .then(Commands.literal("place").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("y", IntegerArgumentType.integer())
                        .then(Commands.argument("z", IntegerArgumentType.integer()).executes(context -> {
                            // Oak planks put on the nearest raft at x, y, z as a player would put them: is it refused?
                            var player = context.getSource().getPlayerOrException();
                            var rafts = player.level().getEntitiesOfClass(dev.adrift.raft.RaftEntity.class, player.getBoundingBox().inflate(32));
                            if (rafts.isEmpty()) return 0;
                            var raft = rafts.get(0);
                            BlockPos local = new BlockPos(IntegerArgumentType.getInteger(context, "x"), IntegerArgumentType.getInteger(context, "y"), IntegerArgumentType.getInteger(context, "z"));
                            var hold = context.getSource().getServer().getLevel(dev.adrift.hold.Hold.HOLD);
                            BlockPos at = raft.origin().offset(local);
                            if (!hold.getBlockState(at).isAir()) {
                                context.getSource().sendFailure(Component.literal("placing oak planks at " + local + ": something's there"));
                                return 0;
                            }
                            var snapshot = net.neoforged.neoforge.common.util.BlockSnapshot.create(hold.dimension(), hold, at);
                            hold.setBlock(at, net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(), 2);
                            var placing = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(snapshot,
                                    net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), player));
                            hold.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                            boolean refused = placing.isCanceled();
                            context.getSource().sendSuccess(() -> Component.literal("placing oak planks at " + local.getX() + "," + local.getY() + "," + local.getZ()
                                    + " (the floor under it " + raft.blockAt(local.atY(0)).getBlock().getDescriptionId() + "): refused " + refused), false);
                            return 1;
                        })))))
                .then(Commands.literal("lights")
                        .then(Commands.literal("all").executes(context -> {
                            // All nine lit at once (the road finished), what burned before kept to put back.
                            var state = dev.adrift.story.LightsState.get(context.getSource().getServer());
                            litBefore = state.litMask();
                            state.setLitForTest((1 << dev.adrift.world.Lighthouses.COUNT) - 1);
                            dev.adrift.story.StoryProgress.sendRoad(context.getSource().getServer());
                            context.getSource().sendSuccess(() -> Component.literal("lights: all nine lit (before, " + Integer.bitCount(litBefore) + ")"), false);
                            return 1;
                        }))
                        .then(Commands.literal("restore").executes(context -> {
                            var state = dev.adrift.story.LightsState.get(context.getSource().getServer());
                            state.setLitForTest(litBefore);
                            dev.adrift.story.StoryProgress.sendRoad(context.getSource().getServer());
                            context.getSource().sendSuccess(() -> Component.literal("lights: back to " + Integer.bitCount(litBefore) + " lit"), false);
                            return 1;
                        })))
                .then(Commands.literal("derelict")
                        .then(Commands.literal("where").executes(context -> {
                            // Where the world itself puts the fleet's lost boats (the test's own forgotten).
                            dev.adrift.story.Fleet.TEST_AT.clear();
                            long seed = context.getSource().getLevel().getSeed();
                            for (int n = 0; n < dev.adrift.story.Fleet.COUNT; n++) {
                                BlockPos at = dev.adrift.story.Fleet.at(seed, n);
                                int boat = n;
                                context.getSource().sendSuccess(() -> Component.literal("derelict " + boat + " at " + at.getX() + ", " + at.getZ()), false);
                            }
                            return 1;
                        }))
                        .then(Commands.literal("look").then(Commands.argument("n", IntegerArgumentType.integer(0, 3)).executes(context -> {
                            // A lost boat where the world put her: her hull, and what her chest holds.
                            ServerLevel level = context.getSource().getLevel();
                            int n = IntegerArgumentType.getInteger(context, "n");
                            BlockPos at = dev.adrift.story.Fleet.at(level.getSeed(), n);
                            int planks = 0;
                            String held = "no chest";
                            for (BlockPos pos : BlockPos.betweenClosed(at.getX() - 6, 40, at.getZ() - 6, at.getX() + 6, 90, at.getZ() + 6)) {
                                var state = level.getBlockState(pos);
                                if (state.is(net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS)) planks++;
                                if (state.is(net.minecraft.world.level.block.Blocks.CHEST)) held = contents(level, pos.immutable());
                            }
                            int hull = planks;
                            String chest = held;
                            context.getSource().sendSuccess(() -> Component.literal("the world's derelict " + n + ": hull planks " + hull + ", her chest:" + chest), false);
                            return 1;
                        })))
                        .then(Commands.argument("n", IntegerArgumentType.integer(0, 3)).then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("z", IntegerArgumentType.integer()).executes(context -> {
                                    // A lost boat built there, made her place: her hull, and what her chest holds.
                                    ServerLevel level = context.getSource().getLevel();
                                    int n = IntegerArgumentType.getInteger(context, "n");
                                    int x = IntegerArgumentType.getInteger(context, "x");
                                    int z = IntegerArgumentType.getInteger(context, "z");
                                    level.getChunk(x >> 4, z >> 4);
                                    int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                                    dev.adrift.story.Fleet.TEST_AT.put(n, new BlockPos(x, 0, z));
                                    var boat = new dev.adrift.world.DerelictPiece(n, x, z, water, 1);
                                    boat.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                                            boat.getBoundingBox(), new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4), new BlockPos(x, water, z));
                                    String chest = contents(level, boat.chest());
                                    String keel = level.getBlockState(new BlockPos(x, water - 1, z)).getBlock().getName().getString();
                                    context.getSource().sendSuccess(() -> Component.literal("derelict " + n + " built at " + x + ", " + z + " (water " + water + "): her keel "
                                            + keel + ", her chest:" + chest), false);
                                    return 1;
                                })))))
                .then(Commands.literal("radio").executes(context -> {
                    // The truth for the direction finder's check: the Second Light's frequency, and its bearing and distance
                    // from the nearest raft (0 north, clockwise), and the Rise's frequency.
                    var player = context.getSource().getPlayerOrException();
                    long seed = context.getSource().getServer().overworld().getSeed();
                    var ship = player.level().getEntitiesOfClass(dev.adrift.raft.RaftEntity.class, player.getBoundingBox().inflate(64)).stream()
                            .min(java.util.Comparator.comparingDouble(raft -> raft.distanceToSqr(player))).orElse(null);
                    BlockPos from = ship != null ? ship.blockPosition() : player.blockPosition(), to = dev.adrift.world.Lighthouses.at(seed, 1);
                    double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
                    int bearing = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz))), 360);
                    String said = "radio: the Second Light on " + dev.adrift.world.Lighthouses.frequency(seed, 1) + ", bearing " + bearing + ", about "
                            + Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks; the First on " + dev.adrift.world.Lighthouses.frequency(seed, 0)
                            + ", the Rise on " + dev.adrift.world.Lighthouses.frequency(seed, dev.adrift.world.Lighthouses.RISE);
                    context.getSource().sendSuccess(() -> Component.literal(said), false);
                    return 1;
                })
                        .then(Commands.literal("drain").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("y", IntegerArgumentType.integer())
                                .then(Commands.argument("z", IntegerArgumentType.integer()).executes(context -> {
                                    // The finder's cell, in the raft's hold at x y z, left with five ticks of charge.
                                    var hold = context.getSource().getServer().getLevel(dev.adrift.hold.Hold.HOLD);
                                    BlockPos at = new BlockPos(IntegerArgumentType.getInteger(context, "x"), IntegerArgumentType.getInteger(context, "y"),
                                            IntegerArgumentType.getInteger(context, "z"));
                                    if (hold == null || !(hold.getBlockEntity(at) instanceof dev.adrift.story.DirectionFinderBlockEntity finder)) return 0;
                                    var cell = finder.getItem(0);
                                    cell.setDamageValue(cell.getMaxDamage() - 5);
                                    finder.setChanged();
                                    context.getSource().sendSuccess(() -> Component.literal("radio: the finder's cell left with " + (cell.getMaxDamage() - cell.getDamageValue())
                                            + " ticks of charge"), false);
                                    return 1;
                                })))))
                        .then(Commands.literal("craft").executes(context -> {
                            // The brine cell's two recipes, as a crafting grid would match them: what each makes and leaves.
                            var level = context.getSource().getLevel();
                            var spent = new net.minecraft.world.item.ItemStack(dev.adrift.registry.ModRegistry.BRINE_CELL.get());
                            spent.setDamageValue(spent.getMaxDamage());
                            StringBuilder said = new StringBuilder("radio: crafting");
                            for (var grid : java.util.List.of(
                                    java.util.List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_INGOT),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_NUGGET),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_NUGGET),
                                            new net.minecraft.world.item.ItemStack(dev.adrift.registry.ModRegistry.SALT_WATER_BOTTLE.get())),
                                    java.util.List.of(spent, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_NUGGET),
                                            new net.minecraft.world.item.ItemStack(dev.adrift.registry.ModRegistry.SEAWATER_CUP.get()),
                                            net.minecraft.world.item.ItemStack.EMPTY))) {
                                var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 2, grid);
                                var found = context.getSource().getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
                                if (found.isEmpty()) {
                                    said.append("; nothing from ").append(grid.get(0).getItem());
                                    continue;
                                }
                                var made = found.get().value().assemble(input);
                                said.append("; ").append(found.get().id().identifier()).append(" makes ").append(made).append(" at ")
                                        .append(dev.adrift.story.BrineCellItem.percent(made)).append("%, leaving");
                                for (var left : found.get().value().getRemainingItems(input)) if (!left.isEmpty()) said.append(" ").append(left);
                            }
                            context.getSource().sendSuccess(() -> Component.literal(said.toString()), false);
                            return 1;
                        })))
                .then(Commands.literal("radar").executes(context -> {
                    // The radar's small islands within 700 blocks, checked against the islands the world really starts
                    // there (their chunks' structure starts), and the other way: islands there it doesn't show.
                    ServerLevel level = context.getSource().getServer().overworld();
                    BlockPos from = BlockPos.containing(context.getSource().getPosition());
                    dev.adrift.story.Radar.Scan scan = null;
                    for (int i = 0; i < 12; i++) scan = dev.adrift.story.Radar.scan(level, from, -1);
                    var structures = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                    var island = structures.getValueOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, Adrift.id("island")));
                    int predicted = 0, there = 0, missed = 0;
                    java.util.Set<Long> shown = new java.util.HashSet<>();
                    for (var blip : scan.blips()) {
                        if (blip.kind() != dev.adrift.story.Radar.ISLAND || Math.hypot(blip.x() - from.getX(), blip.z() - from.getZ()) > 700) continue;
                        predicted++;
                        shown.add(net.minecraft.world.level.ChunkPos.pack(blip.x() >> 4, blip.z() >> 4));
                        var chunk = level.getChunk(blip.x() >> 4, blip.z() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
                        var start = chunk.getStartForStructure(island);
                        if (start != null && start.isValid()) there++;
                    }
                    var set = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
                            .getValueOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE_SET, Adrift.id("islands")));
                    var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
                    int spacing = placement.spacing();
                    for (int rx = Math.floorDiv((from.getX() - 700) >> 4, spacing); rx <= Math.floorDiv((from.getX() + 700) >> 4, spacing); rx++) {
                        for (int rz = Math.floorDiv((from.getZ() - 700) >> 4, spacing); rz <= Math.floorDiv((from.getZ() + 700) >> 4, spacing); rz++) {
                            var cell = placement.getPotentialStructureChunk(level.getSeed(), rx * spacing, rz * spacing);
                            if (Math.hypot(cell.getMiddleBlockX() - from.getX(), cell.getMiddleBlockZ() - from.getZ()) > 690) continue;
                            var chunk = level.getChunk(cell.x(), cell.z(), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
                            var start = chunk.getStartForStructure(island);
                            if (start != null && start.isValid() && !shown.contains(net.minecraft.world.level.ChunkPos.pack(cell.x(), cell.z()))) missed++;
                        }
                    }
                    int shownCount = predicted, real = there, notShown = missed, all = scan.blips().size();
                    context.getSource().sendSuccess(() -> Component.literal("radar: " + shownCount + " small islands within 700 blocks on it, " + real
                            + " of them really there; " + notShown + " islands there it doesn't show; " + all + " blips in all"), false);
                    return 1;
                }))
                .then(Commands.literal("puzzle").then(Commands.argument("n", IntegerArgumentType.integer(0, 8)).executes(context -> {
                            var said = Puzzles.solve(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "n"));
                            context.getSource().sendSuccess(() -> Component.literal(said), false);
                            return 1;
                        })
                        .then(Commands.literal("view").executes(context -> {
                            var said = Puzzles.view(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "n"));
                            context.getSource().sendSuccess(() -> Component.literal(said), false);
                            return 1;
                        }))
                        .then(Commands.literal("stacked").executes(context -> {
                            var said = stacked(context.getSource().getLevel(), IntegerArgumentType.getInteger(context, "n"));
                            context.getSource().sendSuccess(() -> Component.literal(said), false);
                            return 1;
                        }))))
                .then(Commands.literal("firstlight").executes(context -> {
                    // Where the First Light's things are, as offsets from her tower: the boathouse, the sunken locker, the fires.
                    long seed = context.getSource().getLevel().getSeed();
                    int[] boathouse = dev.adrift.world.FirstLightPiece.boathouse(seed);
                    BlockPos locker = dev.adrift.world.FirstLightPiece.locker(seed);
                    StringBuilder fires = new StringBuilder();
                    for (var piece : dev.adrift.world.Lighthouses.puzzle(seed, 0).pieces()) fires.append(' ').append(piece.dx()).append(',').append(piece.dz());
                    String report = "first light: boathouse " + boathouse[0] + " " + boathouse[1] + "; locker " + locker.getX() + " " + locker.getY() + " " + locker.getZ()
                            + "; fires" + fires;
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("ninthlight").executes(context -> {
                    // Where the Ninth Light's things are, as offsets from her tower: her note's lectern in the boatyard's shed,
                    // her chest at the long hall's head, the shore at the landing; and her pond's way across, stone by stone.
                    ServerLevel level = context.getSource().getLevel();
                    long seed = level.getSeed();
                    BlockPos middle = dev.adrift.world.Lighthouses.at(seed, 8);
                    int water = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, middle.getX() + 200, middle.getZ() + 200) - 1;
                    int[] note = dev.adrift.world.NinthLightPiece.noteLectern(seed, water), chest = dev.adrift.world.NinthLightPiece.hallChest(seed),
                            shore = dev.adrift.world.NinthLightPiece.shore(seed, water);
                    StringBuilder way = new StringBuilder();
                    for (var stone : dev.adrift.world.Lighthouses.puzzle(seed, 8).pieces()) way.append(' ').append(stone.dx()).append(',').append(stone.dz());
                    int[] hall = dev.adrift.world.NinthLightPiece.hall(seed);
                    String report = "ninth light: note " + note[0] + " " + note[1] + "; chest " + chest[0] + " " + chest[1] + "; hall " + hall[0] + " " + hall[1]
                            + "; shore " + shore[0] + " " + shore[1] + "; way" + way;
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("eighthlight").executes(context -> {
                    // Where the Eighth Light's things are, as offsets from her tower: the way her stair runs down the tor,
                    // her note's lectern and the tools barrel in the barn, her pasture, pen and hen house, the nest box,
                    // the jetty's root and the net shed's barrel; and the kinds Maren asked for.
                    ServerLevel level = context.getSource().getLevel();
                    long seed = level.getSeed();
                    BlockPos middle = dev.adrift.world.Lighthouses.at(seed, 7);
                    int water = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, middle.getX() + 200, middle.getZ() + 200) - 1;
                    StringBuilder report = new StringBuilder("eighth light: stair " + dev.adrift.world.EighthLightPiece.stairOut(seed).getSerializedName());
                    String[] names = {"note", "tools", "pasture", "pen", "coop", "nest", "jetty", "barrel"};
                    int[][] places = {dev.adrift.world.EighthLightPiece.barnLectern(seed), dev.adrift.world.EighthLightPiece.toolsBarrel(seed),
                            dev.adrift.world.EighthLightPiece.pasture(seed), dev.adrift.world.EighthLightPiece.pen(seed), dev.adrift.world.EighthLightPiece.coop(seed),
                            dev.adrift.world.EighthLightPiece.nestBox(seed), dev.adrift.world.EighthLightPiece.jetty(seed, water),
                            dev.adrift.world.EighthLightPiece.shedBarrel(seed, water)};
                    for (int i = 0; i < names.length; i++) report.append("; ").append(names[i]).append(' ').append(places[i][0]).append(' ').append(places[i][1]);
                    report.append("; asked");
                    for (int kind : dev.adrift.world.Lighthouses.puzzle(seed, 7).answer()) report.append(' ').append(kind);
                    String said = report.toString();
                    context.getSource().sendSuccess(() -> Component.literal(said), false);
                    return 1;
                }))
                .then(Commands.literal("seventhlight").executes(context -> {
                    // Where the Seventh Light's things are, as offsets from her tower: the ladder up the stack, the way out
                    // from it, the lower room's locker, and her vanes (where each stands, the light it's to sight and its
                    // bearing).
                    long seed = context.getSource().getLevel().getSeed();
                    long island = dev.adrift.world.Lighthouses.islandSeed(seed, 6);
                    int[] ladder = dev.adrift.world.SeventhLight.ladder(island);
                    BlockPos locker = dev.adrift.world.SeventhLightPiece.locker(seed);
                    var puzzle = dev.adrift.world.Lighthouses.puzzle(seed, 6);
                    StringBuilder vanes = new StringBuilder();
                    for (int i = 0; i < puzzle.pieces().size(); i++) {
                        var piece = puzzle.pieces().get(i);
                        vanes.append(' ').append(piece.dx()).append(',').append(piece.dz()).append(',').append(piece.value()).append(',').append(puzzle.answer().get(i));
                    }
                    String report = "seventh light: ladder " + ladder[0] + " " + ladder[1] + " " + dev.adrift.world.SeventhLightPiece.outward(seed).getSerializedName()
                            + "; locker " + locker.getX() + " " + locker.getY() + " " + locker.getZ() + "; room " + dev.adrift.world.SeventhLightPiece.room(seed)[0]
                            + " " + dev.adrift.world.SeventhLightPiece.room(seed)[1] + "; vanes" + vanes;
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("sixthlight").executes(context -> {
                    // Where the Sixth Light's things are, as offsets from her tower: her figures' signs (spring, grotto,
                    // cottage), the grotto's mouth and the old cottage the slips buried, her boats, and her vault's number.
                    long seed = context.getSource().getLevel().getSeed();
                    long island = dev.adrift.world.Lighthouses.islandSeed(seed, 5);
                    var puzzle = dev.adrift.world.Lighthouses.puzzle(seed, 5);
                    var layout = dev.adrift.world.StoryIslandPiece.layout(island);
                    StringBuilder signs = new StringBuilder();
                    for (int i = 0; i < 3; i++) signs.append(' ').append(puzzle.pieces().get(i).dx()).append(',').append(puzzle.pieces().get(i).dz());
                    int[] mouth = layout.grottoMouth(), cottage = layout.cottageAt(), boats = dev.adrift.world.SixthLightPiece.boats(island);
                    String report = "sixth light: signs" + signs + "; mouth " + mouth[0] + " " + mouth[1] + "; cottage " + cottage[0] + " " + cottage[1]
                            + "; boats " + boats[0] + " " + boats[1] + "; code " + puzzle.answer().get(0) + puzzle.answer().get(1) + puzzle.answer().get(2);
                    int[] garden = dev.adrift.world.StoryIslandPiece.toward(dev.adrift.world.SixthLightPiece.gardenAngle(island), 23);
                    String full = report + "; garden " + garden[0] + " " + garden[1];
                    context.getSource().sendSuccess(() -> Component.literal(full), false);
                    return 1;
                }))
                .then(Commands.literal("fifthlight").executes(context -> {
                    // Where the Fifth Light's things are, as offsets from her tower: the quarry's middle, the powder store's
                    // barrel (and its height over the water), the rubble's blocks, and the strongbox's spot.
                    long seed = context.getSource().getLevel().getSeed();
                    int[] quarry = dev.adrift.world.FifthLight.quarry(dev.adrift.world.Lighthouses.islandSeed(seed, 4));
                    int[] barrel = dev.adrift.world.FifthLightPiece.magazine(seed);
                    var key = dev.adrift.world.Lighthouses.puzzle(seed, 4).pieces().getFirst();
                    String report = "fifth light: quarry " + quarry[0] + " " + quarry[1] + "; magazine " + barrel[0] + " " + barrel[1] + " " + barrel[2]
                            + "; rubble " + dev.adrift.world.FifthLightPiece.rubbleCount() + "; key " + key.dx() + " " + key.dz();
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("fourthlight").executes(context -> {
                    // Where the Fourth Light's things are, as offsets from her tower: the charger's hub (and its height over
                    // the water), the blades, the signal lamp's post, and her goodnight.
                    ServerLevel level = context.getSource().getLevel();
                    long seed = level.getSeed();
                    long island = dev.adrift.world.Lighthouses.islandSeed(seed, 3);
                    BlockPos middle = dev.adrift.world.Lighthouses.at(seed, 3);
                    int water = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, middle.getX() + 200, middle.getZ() + 200) - 1;
                    int[] hub = dev.adrift.world.FourthLightPiece.hub(seed, water);
                    StringBuilder blades = new StringBuilder();
                    for (int[] blade : dev.adrift.world.FourthLight.blades(island, water)) blades.append(' ').append(blade[0]).append(',').append(blade[1]);
                    var puzzle = dev.adrift.world.Lighthouses.puzzle(seed, 3);
                    StringBuilder flashes = new StringBuilder();
                    for (int flash : puzzle.answer()) flashes.append(' ').append(flash);
                    String report = "fourth light: hub " + hub[0] + " " + hub[1] + " " + hub[2] + "; blades" + blades + "; signal " + puzzle.pieces().getFirst().dx()
                            + " " + puzzle.pieces().getFirst().dz() + "; goodnight" + flashes;
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("thirdlight").executes(context -> {
                    // Where the Third Light's things are, as offsets from her tower: her landing's shore, the fog bell, the
                    // Tern, her casks, the rift's sides on the tower's line, and how the levers are to be set.
                    ServerLevel level = context.getSource().getLevel();
                    long seed = level.getSeed();
                    long island = dev.adrift.world.Lighthouses.islandSeed(seed, 2);
                    BlockPos middle = dev.adrift.world.Lighthouses.at(seed, 2);
                    int water = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, middle.getX() + 200, middle.getZ() + 200) - 1;
                    int[] buoy = dev.adrift.world.ThirdLight.buoy(island), tern = dev.adrift.world.ThirdLight.tern(island, water);
                    int[] edges = dev.adrift.world.ThirdLight.riftEdges(island);
                    StringBuilder casks = new StringBuilder();
                    for (int[] cask : dev.adrift.world.ThirdLightPiece.casks(seed, water)) casks.append(' ').append(cask[0]).append(',').append(cask[1]);
                    StringBuilder levers = new StringBuilder();
                    for (int up : dev.adrift.world.Lighthouses.puzzle(seed, 2).answer()) levers.append(' ').append(up);
                    String report = "third light: shore " + dev.adrift.world.ThirdLight.southShore(island) + "; buoy " + buoy[0] + " " + buoy[1]
                            + "; tern " + tern[0] + " " + tern[1] + "; casks" + casks + "; rift " + edges[0] + " " + edges[1] + "; levers" + levers;
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("secondlight").executes(context -> {
                    // Where the Second Light's things are, as offsets from her tower: the quay's end, the bells (and their
                    // metals), and her tune.
                    long seed = context.getSource().getLevel().getSeed();
                    var puzzle = dev.adrift.world.Lighthouses.puzzle(seed, 1);
                    StringBuilder bells = new StringBuilder();
                    for (var piece : puzzle.pieces()) bells.append(' ').append(piece.dx()).append(',').append(piece.dz()).append(',').append(piece.value());
                    StringBuilder tune = new StringBuilder();
                    for (int metal : puzzle.answer()) tune.append(' ').append(metal);
                    String report = "second light: quay " + dev.adrift.world.SecondLight.quayEnd(dev.adrift.world.Lighthouses.islandSeed(seed, 1))
                            + "; bells" + bells + "; tune" + tune;
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                }))
                .then(Commands.literal("braziers").executes(context -> {
                    // The First Light's braziers in the world: where each is, what's over and under it, and a spot to see it from.
                    ServerLevel level = context.getSource().getServer().overworld();
                    BlockPos middle = dev.adrift.world.Lighthouses.at(level.getSeed(), 0);
                    var puzzle = dev.adrift.world.Lighthouses.puzzle(level.getSeed(), 0);
                    context.getSource().sendSuccess(() -> Component.literal("braziers: the clue \"" + puzzle.clue() + "\""), false);
                    for (var piece : puzzle.pieces()) {
                        BlockPos column = middle.offset(piece.dx(), 0, piece.dz());
                        level.getChunk(column);
                        BlockPos found = null;
                        for (int y = level.getMaxY(); y > level.getMinY() && found == null; y--) {
                            if (level.getBlockState(column.atY(y)).is(ModRegistry.BRAZIER.get())) found = column.atY(y);
                        }
                        String around = "not found";
                        if (found != null) {
                            StringBuilder over = new StringBuilder();
                            for (int up = 1; up <= 4; up++) over.append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(found.above(up)).getBlock()).getPath()).append(' ');
                            int leaves = 0;
                            for (BlockPos near : BlockPos.betweenClosed(found.offset(-2, 0, -2), found.offset(2, 3, 2))) if (level.getBlockState(near).is(net.minecraft.tags.BlockTags.LEAVES)) leaves++;
                            around = String.format(java.util.Locale.ROOT, "at %d %d %d (water at %d), on %s, over it %s, leaves within 2: %d, lit %s", found.getX(), found.getY(), found.getZ(),
                                    level.getSeaLevel(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(found.below()).getBlock()).getPath(), over,
                                    leaves, level.getBlockState(found).getValue(dev.adrift.story.BrazierBlock.LIT));
                        }
                        String report = "brazier " + dev.adrift.world.Lighthouses.compass(piece.value()) + " (" + piece.dx() + ", " + piece.dz() + " from the tower): " + around;
                        context.getSource().sendSuccess(() -> Component.literal(report), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("lamp").then(Commands.argument("n", IntegerArgumentType.integer(0, 8)).executes(context -> {
                    // Light n's lamp and vault on its island (loaded, made if need be), and the story's say.
                    int n = IntegerArgumentType.getInteger(context, "n");
                    ServerLevel level = context.getSource().getServer().overworld();
                    BlockPos middle = dev.adrift.world.Lighthouses.at(level.getSeed(), n);
                    BlockPos column = middle.offset(dev.adrift.world.Lighthouses.VAULT.getX(), 0, dev.adrift.world.Lighthouses.VAULT.getZ());
                    level.getChunk(middle);
                    level.getChunk(column);
                    dev.adrift.story.Lights.sync(level, n);
                    String lamp = "none", vault = "none";
                    for (int y = level.getMaxY(); y > level.getMinY(); y--) {
                        var state = level.getBlockState(middle.atY(y));
                        if (state.is(ModRegistry.LIGHTHOUSE_LAMP.get())) lamp = "lit " + state.getValue(dev.adrift.story.LighthouseLampBlock.LIT);
                        var there = level.getBlockState(column.atY(y));
                        if (there.is(ModRegistry.KEEPER_VAULT.get())) vault = "locked " + there.getValue(dev.adrift.story.KeeperVaultBlock.LOCKED);
                    }
                    var state = dev.adrift.story.LightsState.get(context.getSource().getServer());
                    String report = "lamp " + n + ": " + lamp + ", its vault " + vault + "; the story: lit " + state.lit(n) + ", solved " + state.solved(n);
                    context.getSource().sendSuccess(() -> Component.literal(report), false);
                    return 1;
                })))
                .then(Commands.literal("storm")
                        .then(Commands.literal("setup").executes(context -> StormTest.setup(context.getSource())))
                        .then(Commands.literal("hurricane").then(Commands.argument("east", IntegerArgumentType.integer())
                                .executes(context -> StormTest.hurricane(context.getSource(), IntegerArgumentType.getInteger(context, "east")))))
                        .then(Commands.literal("drift").then(Commands.argument("ticks", IntegerArgumentType.integer(1, 2000))
                                .executes(context -> StormTest.drift(context.getSource(), IntegerArgumentType.getInteger(context, "ticks")))))
                        .then(Commands.literal("anchor").then(Commands.argument("dropped", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                .executes(context -> StormTest.anchor(context.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(context, "dropped")))))
                        .then(Commands.literal("wave").executes(context -> StormTest.wave(context.getSource())))
                        .then(Commands.literal("hold").executes(context -> StormTest.hold(context.getSource())))
                        .then(Commands.literal("look").executes(context -> StormTest.look(context.getSource())))
                        .then(Commands.literal("eel").executes(context -> StormTest.eel(context.getSource())))
                        .then(Commands.literal("school").then(Commands.argument("nibble", IntegerArgumentType.integer(1, 2000))
                                .executes(context -> StormTest.school(context.getSource(), IntegerArgumentType.getInteger(context, "nibble")))))
                        .then(Commands.literal("nibble").then(Commands.argument("nibble", IntegerArgumentType.integer(1, 2000))
                                .executes(context -> StormTest.nibble(context.getSource(), IntegerArgumentType.getInteger(context, "nibble")))))
                        .then(Commands.literal("frenzy").executes(context -> StormTest.frenzy(context.getSource())))
                        .then(Commands.literal("check").executes(context -> StormTest.check(context.getSource()))))
                .then(Commands.literal("board").executes(context -> {
                    // Back onto the nearest raft's deck, wherever it is (the server knows, though the player's game may not).
                    var player = context.getSource().getPlayerOrException();
                    ServerLevel level = context.getSource().getLevel();
                    var ship = level.getEntitiesOfClass(dev.adrift.raft.RaftEntity.class, player.getBoundingBox().inflate(512)).stream()
                            .min(java.util.Comparator.comparingDouble(raft -> raft.distanceToSqr(player))).orElse(null);
                    if (ship == null) return 0;
                    var deck = ship.localToWorld(new net.minecraft.world.phys.Vec3(0, 1, 0));
                    player.teleportTo(level, deck.x, deck.y, deck.z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);
                    context.getSource().sendSuccess(() -> Component.literal("back aboard the raft at " + Math.round(deck.x) + ", " + Math.round(deck.z)), false);
                    return 1;
                }))
                .then(Commands.literal("lab").executes(context -> {
                    // The lower lab: Dr. Varga's pass taken from the drowned tower's hall chest and swiped at its bulkhead.
                    ServerLevel level = context.getSource().getLevel();
                    var player = context.getSource().getPlayerOrException();
                    var tower = builtTower;
                    if (tower == null) return 0;
                    var pass = net.minecraft.world.item.ItemStack.EMPTY;
                    if (level.getBlockEntity(tower.hallChest()) instanceof net.minecraft.world.Container chest) {
                        for (int i = 0; i < chest.getContainerSize(); i++) {
                            if (chest.getItem(i).is(ModRegistry.OBSERVATORY_PASS.get())) {
                                pass = chest.removeItemNoUpdate(i);
                                break;
                            }
                        }
                    }
                    String found = pass.isEmpty() ? "no pass in the hall's chest" : "the pass taken from the hall's chest";
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pass);
                    BlockPos door = tower.bulkhead();
                    var before = level.getBlockState(door);
                    var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(door), net.minecraft.core.Direction.EAST, door, false);
                    before.useItemOn(pass, level, player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                    var after = level.getBlockState(door);
                    int data = player.getInventory().countItem(ModRegistry.OBSERVATORY_DATA.get());
                    String readings = "";
                    for (var stack : player.getInventory().getNonEquipmentItems()) {
                        var book = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        if (book != null && !book.title().raw().startsWith("What")) readings += " \"" + book.title().raw() + "\" (" + book.pages().size() + " pages)";
                    }
                    String says = readings;
                    context.getSource().sendSuccess(() -> Component.literal("the lower lab: " + found + "; the bulkhead " + before + " -> " + after
                            + "; the observatory's data held " + data + ";" + says), false);
                    return 1;
                }))
                .then(Commands.literal("rise").then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("z", IntegerArgumentType.integer()).executes(context -> {
                            // The Rise, where the road ends: its island and the survivors' camp, built there.
                            ServerLevel level = context.getSource().getLevel();
                            int x = IntegerArgumentType.getInteger(context, "x");
                            int z = IntegerArgumentType.getInteger(context, "z");
                            level.getChunk(x >> 4, z >> 4);
                            int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                            dev.adrift.story.Survivors.testAt = new BlockPos(x, 0, z);
                            builtRise = new int[] {x, z, water};
                            IslandPiece island = new IslandPiece(x, z, water, floor, dev.adrift.story.Survivors.A, dev.adrift.story.Survivors.B, 0,
                                    dev.adrift.story.Survivors.PEAK, 99L);
                            var camp = new dev.adrift.world.RisePiece(x, z, water);
                            // A chunk a tick, as the world would build it: all at once, the island stalls the server longer
                            // than a game waits before it gives up on the connection.
                            for (var piece : java.util.List.<net.minecraft.world.level.levelgen.structure.StructurePiece>of(island, camp)) {
                                var box = piece.getBoundingBox();
                                for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                                    for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                                        int chunkX = cx, chunkZ = cz;
                                        LATER.add(() -> {
                                            level.getChunk(chunkX, chunkZ);
                                            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                                                    new net.minecraft.world.level.levelgen.structure.BoundingBox(chunkX * 16, box.minY(), chunkZ * 16, chunkX * 16 + 15, box.maxY(), chunkZ * 16 + 15),
                                                    new net.minecraft.world.level.ChunkPos(chunkX, chunkZ), new BlockPos(x, water, z));
                                        });
                                    }
                                }
                            }
                            LATER.add(() -> reportRise(context.getSource(), level, x, z, water));
                            return 1;
                        })))

                        .then(Commands.literal("real").executes(context -> {
                            // Where the world itself puts the Rise (the test's own, built nearer, forgotten).
                            dev.adrift.story.Survivors.testAt = null;
                            BlockPos at = dev.adrift.story.Survivors.at(context.getSource().getLevel().getSeed());
                            context.getSource().sendSuccess(() -> Component.literal("the real Rise at " + at.getX() + ", " + at.getZ()), false);
                            return 1;
                        }))
                        .then(Commands.literal("look").executes(context -> {
                            // The world's own Rise, as it generated: its survivors, signal fires and survey marker.
                            ServerLevel level = context.getSource().getLevel();
                            BlockPos at = dev.adrift.story.Survivors.at(level.getSeed());
                            var survivors = level.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(at.getX() - 24, level.getMinY(), at.getZ() - 24,
                                    at.getX() + 24, level.getMaxY(), at.getZ() + 24), entity -> entity.entityTags().contains(dev.adrift.story.Survivors.TAG));
                            int fires = 0, markers = 0, sets = 0;
                            for (BlockPos pos : BlockPos.betweenClosed(at.getX() - 12, 40, at.getZ() - 12, at.getX() + 12, 100, at.getZ() + 12)) {
                                var state = level.getBlockState(pos);
                                if (state.is(ModRegistry.STATION_BEACON.get())) sets++;
                                if (state.is(net.minecraft.world.level.block.Blocks.CAMPFIRE) && state.getValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE)) fires++;
                                if (state.is(net.minecraft.world.level.block.Blocks.LODESTONE)) markers++;
                            }
                            int signals = fires, marked = markers, beacons = sets;
                            String names = survivors.stream().map(entity -> entity.getName().getString()).sorted().toList().toString();
                            context.getSource().sendSuccess(() -> Component.literal("the world's Rise: survivors " + survivors.size() + " " + names + ", signal fires "
                                    + signals + ", survey markers " + marked + ", station beacons " + beacons), false);
                            return 1;
                        }))
                        .then(Commands.literal("douse").executes(context -> {
                            // The test Rise's signal fires put out, and the road's answer forgotten, to see it again.
                            dev.adrift.story.LightsState.get(context.getSource().getServer()).setAnswered(false);
                            int doused = signalFires(context.getSource().getLevel(), false);
                            context.getSource().sendSuccess(() -> Component.literal("the signal fires doused: " + doused), false);
                            return 1;
                        }))
                        .then(Commands.literal("fires").executes(context -> {
                            int lit = signalFires(context.getSource().getLevel(), null);
                            context.getSource().sendSuccess(() -> Component.literal("the signal fires lit: " + lit + " (the road answered "
                                    + dev.adrift.story.LightsState.get(context.getSource().getServer()).answered() + ")"), false);
                            return 1;
                        }))
                        .then(Commands.literal("talk").then(Commands.argument("who", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(context -> {
                            var line = dev.adrift.story.Survivors.talk(context.getSource().getPlayerOrException(),
                                    com.mojang.brigadier.arguments.StringArgumentType.getString(context, "who"));
                            context.getSource().sendSuccess(() -> Component.literal("said: " + line.getString()), false);
                            return 1;
                        })))
                        .then(Commands.literal("resonator").executes(context -> {
                            // The Fault Resonator set down on the Rise's camp, its status read, tuned with the data, fed driftwood.
                            ServerLevel level = context.getSource().getLevel();
                            var player = context.getSource().getPlayerOrException();
                            if (builtRise == null) return 0;
                            BlockPos at = new BlockPos(builtRise[0] + 3, dev.adrift.world.RisePiece.ground(builtRise[2]) + 1, builtRise[1] + 5);
                            builtResonator = at;
                            dev.adrift.story.FaultResonatorBlockEntity.testCharge = 40;
                            level.setBlock(at, ModRegistry.FAULT_RESONATOR.get().defaultBlockState(), 3);
                            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false);
                            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                            level.getBlockState(at).useWithoutItem(level, player, hit);
                            var data = new net.minecraft.world.item.ItemStack(ModRegistry.OBSERVATORY_DATA.get());
                            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, data);
                            level.getBlockState(at).useItemOn(data, level, player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                            var wood = new net.minecraft.world.item.ItemStack(ModRegistry.DRIFTWOOD.get(), 2);
                            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, wood);
                            level.getBlockState(at).useItemOn(wood, level, player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                            var resonator = level.getBlockEntity(at) instanceof dev.adrift.story.FaultResonatorBlockEntity entity ? entity : null;
                            context.getSource().sendSuccess(() -> Component.literal("the Fault Resonator on the Rise at " + at.getX() + " " + at.getY() + " " + at.getZ()
                                    + ": tuned " + (resonator != null && resonator.tuned()) + ", the data used " + data.isEmpty() + ", fuel " + (resonator == null ? 0 : resonator.fuel())
                                    + ", driftwood left " + wood.getCount()), false);
                            return 1;
                        }))
                        .then(Commands.literal("fire").executes(context -> {
                            // Charged by now: two right-clicks fire it.
                            ServerLevel level = context.getSource().getLevel();
                            var player = context.getSource().getPlayerOrException();
                            if (builtResonator == null) return 0;
                            var state = level.getBlockState(builtResonator);
                            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(builtResonator), net.minecraft.core.Direction.UP, builtResonator, false);
                            boolean charged = state.getValue(dev.adrift.story.FaultResonatorBlock.CHARGED);
                            state.useWithoutItem(level, player, hit);
                            boolean afterOne = dev.adrift.story.Epilogue.running() != null;
                            level.getBlockState(builtResonator).useWithoutItem(level, player, hit);
                            boolean afterTwo = dev.adrift.story.Epilogue.running() != null;
                            context.getSource().sendSuccess(() -> Component.literal("the resonator fired: charged " + charged + ", the epilogue running after one click "
                                    + afterOne + ", after two " + afterTwo), false);
                            return 1;
                        })))
                .then(Commands.literal("epilogue").executes(context -> {
                    // How far the epilogue showing has got.
                    var run = dev.adrift.story.Epilogue.running();
                    String said = run == null ? "the epilogue: not running" : "the epilogue: scene tick " + run.sceneTick() + ", drained to " + run.drainedTo()
                            + ", its scene at " + run.origin().getX() + " " + run.origin().getZ();
                    context.getSource().sendSuccess(() -> Component.literal(said), false);
                    return 1;
                }))
                .then(Commands.literal("ending").executes(context -> {
                    // After the epilogue: the story ended, the player back where they stood, the last advancement theirs.
                    var player = context.getSource().getPlayerOrException();
                    var server = context.getSource().getServer();
                    var holder = server.getAdvancements().get(Adrift.id("story/the_rise"));
                    boolean done = holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
                    var level = server.getLevel(dev.adrift.story.Epilogue.LEVEL);
                    int left = level == null ? -1 : level.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(-1e6, 0, -1e6, 1e6, 256, 1e6),
                            entity -> !(entity instanceof net.minecraft.world.entity.player.Player)).size();
                    int lit = 0;
                    if (builtRise != null) {
                        var world = server.overworld();
                        int y = dev.adrift.world.RisePiece.ground(builtRise[2]) + 3;
                        for (int[] at : new int[][] {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
                            var fire = world.getBlockState(new BlockPos(builtRise[0] + at[0], y, builtRise[1] + at[1]));
                            if (fire.is(net.minecraft.world.level.block.Blocks.CAMPFIRE) && fire.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) lit++;
                        }
                    }
                    int signals = lit;
                    context.getSource().sendSuccess(() -> Component.literal("the ending: the Rise's signal fires lit " + signals + ", ended " + dev.adrift.story.LightsState.get(server).ended() + ", the player in "
                            + player.level().dimension().identifier() + " as " + player.gameMode.getGameModeForPlayer() + ", the camera theirs " + (player.getCamera() == player)
                            + ", \"The Rise\" awarded " + done + ", entities left in the epilogue " + left), false);
                    return 1;
                }))
                .then(Commands.literal("journal").executes(context -> {
                    // The journal: the story book given back if it's gone, the entries waiting written, and what it holds.
                    var player = context.getSource().getPlayerOrException();
                    if (dev.adrift.story.Journal.storyBook(player) == null) player.getInventory().add(dev.adrift.story.StoryBook.forWorld(context.getSource().getServer()));
                    dev.adrift.story.Journal.write(player);
                    var book = dev.adrift.story.Journal.storyBook(player);
                    var content = book == null ? null : book.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                    String last = content == null || content.pages().isEmpty() ? "" : content.pages().get(content.pages().size() - 1).raw().getString();
                    context.getSource().sendSuccess(() -> Component.literal("journal: earned " + player.getData(dev.adrift.registry.ModRegistry.JOURNAL_EARNED)
                            + ", written " + player.getData(dev.adrift.registry.ModRegistry.JOURNAL_WRITTEN) + "; the story book has " + (content == null ? 0 : content.pages().size())
                            + " pages; the last: " + (last.length() > 90 ? last.substring(0, 90) : last)), false);
                    return 1;
                }))
                .then(Commands.literal("ward").executes(context -> {
                    // Does the eel shun the nearest raft, and would it hunt the player where they are?
                    var player = context.getSource().getPlayerOrException();
                    var rafts = player.level().getEntitiesOfClass(dev.adrift.raft.RaftEntity.class, player.getBoundingBox().inflate(32));
                    boolean warded = !rafts.isEmpty() && dev.adrift.predator.Predator.warded(rafts.get(0));
                    boolean hunted = dev.adrift.predator.Predator.swimming(player);
                    context.getSource().sendSuccess(() -> Component.literal("warding: the raft warded " + warded + "; the player in the water " + player.isInWater()
                            + ", the eel would hunt them " + hunted), false);
                    return 1;
                }))
                .then(Commands.literal("raincatcher").then(Commands.argument("ticks", IntegerArgumentType.integer(1)).executes(context -> {
                    dev.adrift.survival.RainCatcherBlock.testFill = IntegerArgumentType.getInteger(context, "ticks");
                    context.getSource().sendSuccess(() -> Component.literal("rain fills a third of a catcher in " + dev.adrift.survival.RainCatcherBlock.testFill + " ticks"), false);
                    return 1;
                })))
                .then(Commands.literal("lighthouse")
                        .then(Commands.literal("answer").then(Commands.argument("n", IntegerArgumentType.integer(0, 8)).executes(context -> {
                            int n = IntegerArgumentType.getInteger(context, "n");
                            var puzzle = dev.adrift.world.Lighthouses.puzzle(context.getSource().getLevel().getSeed(), n);
                            StringBuilder clicks = new StringBuilder();
                            if (puzzle.kind() == dev.adrift.world.Lighthouses.Kind.LEVERS) {
                                for (var piece : puzzle.pieces()) {
                                    if (puzzle.answer().get(piece.value()) == 1) clicks.append(' ').append(piece.dx()).append(',').append(piece.dz());
                                }
                            } else {
                                for (int value : puzzle.answer()) {
                                    var piece = puzzle.pieces().stream().filter(p -> p.value() == value).findFirst().orElseThrow();
                                    clicks.append(' ').append(piece.dx()).append(',').append(piece.dz());
                                }
                            }
                            String text = "answer " + n + " (" + puzzle.kind().name().toLowerCase(java.util.Locale.ROOT) + "):" + clicks;
                            context.getSource().sendSuccess(() -> Component.literal(text), false);
                            return 1;
                        })))
                        .then(Commands.argument("n", IntegerArgumentType.integer(0, 8)).then(Commands.literal("upcurrent")
                                .then(Commands.argument("d", IntegerArgumentType.integer(20, 200)).executes(context -> {
                                    ServerLevel level = context.getSource().getLevel();
                                    var flow = dev.adrift.world.Current.at(level.getSeed(), level.getGameTime()).normalize();
                                    var at = context.getSource().getPosition().subtract(flow.scale(IntegerArgumentType.getInteger(context, "d")));
                                    return buildLighthouse(context.getSource(), IntegerArgumentType.getInteger(context, "n"), Mth.floor(at.x), Mth.floor(at.z));
                                })))
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("z", IntegerArgumentType.integer()).executes(context ->
                                        buildLighthouse(context.getSource(), IntegerArgumentType.getInteger(context, "n"),
                                                IntegerArgumentType.getInteger(context, "x"), IntegerArgumentType.getInteger(context, "z")))))))
                .then(Commands.literal("predator")
                        .then(Commands.literal("on").executes(context -> {
                            Predator.enabled = true;
                            context.getSource().sendSuccess(() -> Component.literal("predator on"), false);
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(context -> {
                            Predator.enabled = false;
                            ServerLevel level = context.getSource().getLevel();
                            for (var scarback : level.getEntities(ModRegistry.SCARBACK.get(), entity -> true)) scarback.discard();
                            for (var fish : level.getEntities(ModRegistry.GNAWFIN.get(), entity -> true)) fish.discard();
                            context.getSource().sendSuccess(() -> Component.literal("predator off"), false);
                            return 1;
                        }))
                        .then(Commands.literal("swim").then(Commands.argument("ticks", IntegerArgumentType.integer(1)).executes(context -> {
                            Predator.testSwimDelay = IntegerArgumentType.getInteger(context, "ticks");
                            if (context.getSource().getPlayer() != null) Predator.resetSwim(context.getSource().getPlayer());
                            context.getSource().sendSuccess(() -> Component.literal("next hunt after " + Predator.testSwimDelay + " ticks of swimming"), false);
                            return 1;
                        })))
                        .then(Commands.literal("plank").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer())
                                .executes(context -> {
                                    // The plank the next visit goes for (any edge plank can be bitten now).
                                    Predator.testPlank = new BlockPos(IntegerArgumentType.getInteger(context, "x"), 0, IntegerArgumentType.getInteger(context, "z"));
                                    context.getSource().sendSuccess(() -> Component.literal("the next visit goes for " + Predator.testPlank), false);
                                    return 1;
                                }))))
                        .then(Commands.literal("bites").executes(context -> {
                            // Which of the nearest raft's floor planks can be bitten, and what's on them.
                            var player = context.getSource().getPlayerOrException();
                            var rafts = player.level().getEntitiesOfClass(dev.adrift.raft.RaftEntity.class, player.getBoundingBox().inflate(32));
                            if (rafts.isEmpty()) return 0;
                            var raft = rafts.get(0);
                            StringBuilder said = new StringBuilder("bites:");
                            for (BlockPos local : new BlockPos[] {new BlockPos(-1, 0, 2), new BlockPos(1, 0, 2), new BlockPos(0, 0, 0)}) {
                                said.append(' ').append(local.getX()).append(',').append(local.getZ()).append(' ').append(raft.blockAt(local).getBlock().getDescriptionId())
                                        .append(" (on it ").append(raft.blockAt(local.above()).getBlock().getDescriptionId()).append(") bitable ").append(Predator.bitable(raft, local)).append(';');
                            }
                            context.getSource().sendSuccess(() -> Component.literal(said.toString()), false);
                            return 1;
                        }))
                        .then(Commands.literal("bitethrough").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer())
                                .executes(context -> {
                                    // Bites a floor plank of the nearest raft until it goes, and says what's left standing on its spot.
                                    var player = context.getSource().getPlayerOrException();
                                    var rafts = player.level().getEntitiesOfClass(dev.adrift.raft.RaftEntity.class, player.getBoundingBox().inflate(32));
                                    if (rafts.isEmpty()) return 0;
                                    var raft = rafts.get(0);
                                    BlockPos local = new BlockPos(IntegerArgumentType.getInteger(context, "x"), 0, IntegerArgumentType.getInteger(context, "z"));
                                    var hold = context.getSource().getServer().getLevel(dev.adrift.hold.Hold.HOLD);
                                    var on = hold.getBlockState(raft.origin().offset(local.above())).getBlock().getDescriptionId();
                                    int bites = 0;
                                    while (bites < 8 && !Predator.biteForTest(context.getSource().getLevel(), raft, local)) bites++;
                                    var after = hold.getBlockState(raft.origin().offset(local)).getBlock().getDescriptionId();
                                    var above = hold.getBlockState(raft.origin().offset(local.above())).getBlock().getDescriptionId();
                                    int b = bites + 1;
                                    context.getSource().sendSuccess(() -> Component.literal("bitten through: " + b + " bites; the plank now " + after + "; on it before " + on
                                            + ", now " + above), false);
                                    return 1;
                                }))))
                        .then(Commands.literal("visit").then(Commands.argument("ticks", IntegerArgumentType.integer(1)).executes(context -> {
                            Predator.testChew = IntegerArgumentType.getInteger(context, "ticks");
                            ServerLevel level = context.getSource().getLevel();
                            var raft = level.getEntitiesOfClass(dev.adrift.raft.RaftEntity.class,
                                    new net.minecraft.world.phys.AABB(context.getSource().getPosition(), context.getSource().getPosition()).inflate(64)).stream().findFirst();
                            raft.ifPresent(ship -> Predator.visitNow(ship.raft()));
                            context.getSource().sendSuccess(() -> Component.literal("predator visit " + (raft.isPresent() ? "sent" : "found no raft")), false);
                            return 1;
                        })))));
    }

    /**
     * A sea stack stood on the Fifth's strongbox spot, as one would be in a world whose stack fell there: a pillar of stone
     * from the seabed up out of the water, over the box and the buoy, and the lighthouse's part round it built again (as
     * the world builds the island and then the lighthouse in each chunk). Its solving then shows the box came through.
     */
    private static String stacked(ServerLevel level, int n) {
        long seed = level.getSeed();
        var puzzle = dev.adrift.world.Lighthouses.puzzle(seed, n);
        if (puzzle.kind() != dev.adrift.world.Lighthouses.Kind.KEY) return "stacked: light " + n + "'s puzzle has no strongbox";
        BlockPos middle = dev.adrift.world.Lighthouses.at(seed, n);
        var spot = puzzle.pieces().get(0);
        BlockPos column = middle.offset(spot.dx(), 0, spot.dz());
        int water = Integer.MIN_VALUE;
        for (int y = level.getMaxY(); y >= level.getMinY() && water == Integer.MIN_VALUE; y--) {
            if (level.getBlockState(column.atY(y)).is(net.minecraft.world.level.block.Blocks.RED_WOOL)) water = y;
        }
        if (water == Integer.MIN_VALUE) return "stacked: no buoy at light " + n;
        int stone = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = water + 6; y > water - 40; y--) {
                    BlockPos at = column.offset(dx, 0, dz).atY(y);
                    var state = level.getBlockState(at);
                    boolean ground = !state.isAir() && state.getFluidState().isEmpty() && !state.is(net.minecraft.world.level.block.Blocks.CHEST)
                            && !state.is(net.minecraft.world.level.block.Blocks.RED_WOOL) && !state.is(net.minecraft.world.level.block.Blocks.LANTERN);
                    if (ground) break;
                    level.setBlock(at, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
                    stone++;
                }
            }
        }
        var lighthouse = dev.adrift.world.LighthouseStructure.pieces(seed, n, middle.getX(), middle.getZ(), water).get(1);
        var box = lighthouse.getBoundingBox();
        int chunks = 0;
        for (int cx = (column.getX() - 3) >> 4; cx <= (column.getX() + 3) >> 4; cx++) {
            for (int cz = (column.getZ() - 3) >> 4; cz <= (column.getZ() + 3) >> 4; cz++) {
                lighthouse.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                        new net.minecraft.world.level.levelgen.structure.BoundingBox(cx * 16, box.minY(), cz * 16, cx * 16 + 15, box.maxY(), cz * 16 + 15),
                        new net.minecraft.world.level.ChunkPos(cx, cz), middle.atY(water));
                chunks++;
            }
        }
        int left = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (level.getBlockState(column.offset(dx, 0, dz).atY(water + 2)).is(net.minecraft.world.level.block.Blocks.STONE)) left++;
            }
        }
        return "stacked: a sea stack of " + stone + " stones stood on light " + n + "'s strongbox, its part rebuilt in " + chunks + " chunks; columns of it still above the water: " + left;
    }

    /** Builds light n's island and lighthouse at x, z (for the in-game test), and makes it light n's place. */
    private static int buildLighthouse(net.minecraft.commands.CommandSourceStack source, int n, int x, int z) {
        ServerLevel level = source.getLevel();
        dev.adrift.world.Lighthouses.TEST_AT.put(n, new BlockPos(x, 0, z));
        level.getChunk(x >> 4, z >> 4);
        int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        // A chunk a tick, as the world builds it (the whole island at once would stall the server past a game's patience);
        // the island in every chunk first, then the lighthouse.
        for (var piece : dev.adrift.world.LighthouseStructure.pieces(level.getSeed(), n, x, z, water)) {
            var box = piece.getBoundingBox();
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                    int chunkX = cx, chunkZ = cz;
                    LATER.add(() -> {
                        level.getChunk(chunkX, chunkZ);
                        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                                new net.minecraft.world.level.levelgen.structure.BoundingBox(chunkX * 16, box.minY(), chunkZ * 16, chunkX * 16 + 15, box.maxY(), chunkZ * 16 + 15),
                                new net.minecraft.world.level.ChunkPos(chunkX, chunkZ), new BlockPos(x, water, z));
                    });
                }
            }
        }
        LATER.add(() -> {
            // The players' games told where the lights now stand (the Third's fog is drawn round her).
            dev.adrift.story.StoryProgress.sendRoad(level.getServer());
            source.sendSuccess(() -> Component.literal("lighthouse " + n + " at " + x + ", " + z + ", water " + water), false);
        });
        return 1;
    }

}
