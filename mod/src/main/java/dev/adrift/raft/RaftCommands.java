package dev.adrift.raft;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /adrift: commands for operators.
 * <ul>
 *     <li>{@code raft go <speed> <turn>}: sails the nearest raft at a speed (blocks a tick) and turn (degrees a tick), with
 *     no one steering; {@code go 0 0} stops it.</li>
 *     <li>{@code raft info}: where the nearest raft is, where its hold is, and where you are on it.</li>
 *     <li>{@code lights}: where the story's nine lights stand, and which are solved and lit (a spoiler).</li>
 *     <li>{@code epilogue [players]}: shows the ending's cutscene (to you, or to those players) as a replay: the story
 *     isn't ended by it and nothing is awarded.</li>
 *     <li>{@code journey light <1-9>}, {@code journey tower}, {@code journey rise}: a stage of the voyage to try out
 *     ({@link dev.adrift.story.Journey}): the story set as it stands then, the raft refitted for it (replacing what's on
 *     it) and anchored off the place, its crew aboard, the player given what they'd carry.</li>
 * </ul>
 */
public final class RaftCommands {
    private RaftCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("adrift").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("raft")
                        .then(Commands.literal("go")
                                .then(Commands.argument("speed", DoubleArgumentType.doubleArg(-RaftEntity.MAX_REVERSE, 1))
                                        .then(Commands.argument("turn", FloatArgumentType.floatArg(-10, 10)).executes(RaftCommands::go))))
                        .then(Commands.literal("info").executes(RaftCommands::info)))
                .then(Commands.literal("epilogue")
                        .executes(context -> epilogue(context, List.of(context.getSource().getPlayerOrException())))
                        .then(Commands.argument("players", net.minecraft.commands.arguments.EntityArgument.players())
                                .executes(context -> epilogue(context, List.copyOf(net.minecraft.commands.arguments.EntityArgument.getPlayers(context, "players"))))))
                .then(Commands.literal("journey")
                        .then(Commands.literal("light").then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, dev.adrift.world.Lighthouses.COUNT))
                                .executes(context -> dev.adrift.story.Journey.run(context.getSource(),
                                        dev.adrift.story.Journey.light(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "n") - 1)))))
                        .then(Commands.literal("tower").executes(context -> dev.adrift.story.Journey.run(context.getSource(), dev.adrift.story.Journey.tower())))
                        .then(Commands.literal("rise").executes(context -> dev.adrift.story.Journey.run(context.getSource(), dev.adrift.story.Journey.rise()))))
                .then(Commands.literal("lights").executes(context -> {
                    // Where the story's nine lights stand, and how each is getting on (for an operator; a spoiler).
                    var level = context.getSource().getServer().overworld();
                    var state = dev.adrift.story.LightsState.get(context.getSource().getServer());
                    for (int n = 0; n < dev.adrift.world.Lighthouses.COUNT; n++) {
                        var at = dev.adrift.world.Lighthouses.at(level.getSeed(), n);
                        String line = (n + 1) + ". " + dev.adrift.world.Lighthouses.name(n) + " at " + at.getX() + ", " + at.getZ() + ": "
                                + dev.adrift.world.Lighthouses.kind(n).name().toLowerCase(java.util.Locale.ROOT) + (state.solved(n) ? ", solved" : "")
                                + (state.lit(n) ? ", lit" : "");
                        context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(line), false);
                    }
                    return 1;
                })));
    }

    /** The ending's cutscene shown to some players, as a replay (it doesn't end the story or award anything). */
    private static int epilogue(CommandContext<CommandSourceStack> context, List<net.minecraft.server.level.ServerPlayer> players) {
        if (dev.adrift.story.Epilogue.running() != null) {
            context.getSource().sendFailure(Component.translatable("message.adrift.epilogue_busy"));
            return 0;
        }
        var level = context.getSource().getLevel();
        dev.adrift.story.Epilogue.begin(level, net.minecraft.core.BlockPos.containing(context.getSource().getPosition()), players, true);
        context.getSource().sendSuccess(() -> Component.literal("Showing the epilogue to " + players.size() + (players.size() == 1 ? " player" : " players")), true);
        return players.size();
    }

    private static RaftEntity nearest(CommandSourceStack source) {
        Vec3 at = source.getPosition();
        List<RaftEntity> rafts = source.getLevel().getEntitiesOfClass(RaftEntity.class, new AABB(at, at).inflate(64));
        return rafts.stream().min(Comparator.comparingDouble(raft -> raft.distanceToSqr(at))).orElse(null);
    }

    private static int go(CommandContext<CommandSourceStack> context) {
        RaftEntity raft = nearest(context.getSource());
        if (raft == null) {
            context.getSource().sendFailure(Component.literal("No raft nearby."));
            return 0;
        }
        double speed = DoubleArgumentType.getDouble(context, "speed");
        float turn = FloatArgumentType.getFloat(context, "turn");
        raft.command(speed, turn);
        context.getSource().sendSuccess(() -> Component.literal("Sailing at " + speed + ", turning " + turn), false);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> context) {
        RaftEntity raft = nearest(context.getSource());
        if (raft == null) {
            context.getSource().sendFailure(Component.literal("No raft nearby."));
            return 0;
        }
        String where = String.format("raft %d at %.2f %.2f %.2f facing %.1f, speed %.3f, %d blocks, %d boxes, hold at %s", raft.raft(),
                raft.getX(), raft.getY(), raft.getZ(), raft.getYRot(), raft.speed(), raft.grid().size(), raft.boxCount(), raft.origin().toShortString());
        if (context.getSource().getEntity() instanceof Player player) {
            Vec3 local = raft.worldToLocal(player.position());
            where += String.format("; you at %.2f %.2f %.2f on it, aboard %s", local.x, local.y, local.z,
                    raft.isAboard(player.position(), raft.position(), raft.getYRot()));
        }
        String message = where;
        context.getSource().sendSuccess(() -> Component.literal(message), false);
        return 1;
    }
}
