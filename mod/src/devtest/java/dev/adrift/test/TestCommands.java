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

    /** Builds light n's island and lighthouse at x, z (for the in-game test), and makes it light n's place. */
    private static int buildLighthouse(net.minecraft.commands.CommandSourceStack source, int n, int x, int z) {
        ServerLevel level = source.getLevel();
        dev.adrift.world.Lighthouses.TEST_AT.put(n, new BlockPos(x, 0, z));
        int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        var island = new IslandPiece(x, z, water, floor, dev.adrift.world.Lighthouses.A, dev.adrift.world.Lighthouses.B, 0,
                dev.adrift.world.Lighthouses.PEAK, level.getSeed() ^ n);
        var lighthouse = new dev.adrift.world.LighthousePiece(n, x, z, water, level.getSeed());
        var chunk = new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4);
        for (var piece : java.util.List.<net.minecraft.world.level.levelgen.structure.StructurePiece>of(island, lighthouse)) {
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                    piece.getBoundingBox(), chunk, new BlockPos(x, water, z));
        }
        source.sendSuccess(() -> Component.literal("lighthouse " + n + " at " + x + ", " + z + ", water " + water), false);
        return 1;
    }

}
