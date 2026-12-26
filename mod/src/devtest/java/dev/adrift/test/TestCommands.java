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
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class TestCommands {
    private TestCommands() {}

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
}
