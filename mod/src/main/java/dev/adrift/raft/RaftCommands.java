package dev.adrift.raft;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.adrift.registry.ModRegistry;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /adrift raft: commands for trying the sailing raft out (operators only).
 * <ul>
 *     <li>{@code build}: a small raft on the water where you stand, with a helm, a chest, a wall and torches, and you on it.</li>
 *     <li>{@code sail}: sets sail from the nearest helm.</li>
 *     <li>{@code go <speed> <turn>}: sails the nearest raft at a speed (blocks a tick) and turn (degrees a tick), with no
 *     one steering; {@code go 0 0} stops it.</li>
 *     <li>{@code anchor}: drops anchor.</li>
 *     <li>{@code info}: where the nearest raft is, and where you are on it.</li>
 * </ul>
 */
public final class RaftCommands {
    private RaftCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("adrift").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("raft")
                        .then(Commands.literal("build").executes(RaftCommands::build))
                        .then(Commands.literal("sail").executes(RaftCommands::sail))
                        .then(Commands.literal("go")
                                .then(Commands.argument("speed", DoubleArgumentType.doubleArg(-RaftEntity.MAX_REVERSE, 1))
                                        .then(Commands.argument("turn", FloatArgumentType.floatArg(-10, 10)).executes(RaftCommands::go))))
                        .then(Commands.literal("anchor").executes(RaftCommands::anchor))
                        .then(Commands.literal("info").executes(RaftCommands::info))));
    }

    private static int build(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.level();
        BlockPos feet = player.blockPosition();
        int surface = Integer.MIN_VALUE;
        for (int y = feet.getY() + 4; y >= feet.getY() - 32; y--) {
            if (!level.getFluidState(new BlockPos(feet.getX(), y, feet.getZ())).isEmpty()) {
                surface = y;
                break;
            }
        }
        if (surface == Integer.MIN_VALUE) {
            context.getSource().sendFailure(Component.literal("No water under you."));
            return 0;
        }
        Direction ahead = player.getDirection();
        Direction right = ahead.getClockWise();
        BlockPos middle = new BlockPos(feet.getX(), surface + 1, feet.getZ());
        // A floor 5 wide and 7 long, the helm two back from the middle, facing ahead.
        for (int along = -3; along <= 3; along++) {
            for (int across = -2; across <= 2; across++) {
                level.setBlock(middle.relative(ahead, along).relative(right, across), ModRegistry.RAFT_PLANK.get().defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        BlockPos helm = middle.relative(ahead, -1).above();
        level.setBlock(helm, ModRegistry.HELM.get().defaultBlockState().setValue(HelmBlock.FACING, ahead), Block.UPDATE_ALL);
        // A wall across the bow, two high, with a torch on its back.
        for (int across = -2; across <= 2; across++) {
            for (int up = 1; up <= 2; up++) level.setBlock(middle.relative(ahead, 3).relative(right, across).above(up), Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(middle.relative(ahead, 2).above(2), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, ahead.getOpposite()), Block.UPDATE_ALL);
        // Rails along the sides, a chest with something in it, and a lantern on a post at the stern.
        for (int along = -3; along <= 2; along++) {
            level.setBlock(middle.relative(ahead, along).relative(right, -2).above(), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(middle.relative(ahead, along).relative(right, 2).above(), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos chest = middle.relative(ahead, 2).relative(right, 1).above();
        level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, ahead.getOpposite()), Block.UPDATE_ALL);
        if (level.getBlockEntity(chest) instanceof ChestBlockEntity box) {
            box.setItem(0, new ItemStack(Items.COD, 5));
            box.setItem(1, new ItemStack(Items.STRING, 12));
        }
        BlockPos post = middle.relative(ahead, -3).relative(right, -2).above();
        level.setBlock(post.above(), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_ALL);
        // Blocks placed by command don't join up with what's placed after them (a fence to the next fence or the wall),
        // as hand-placed ones do: join everything now.
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-4, 0, -4), middle.offset(4, 3, 4))) {
            BlockState state = level.getBlockState(at);
            BlockState joined = Block.updateFromNeighbourShapes(state, level, at);
            if (joined != state) level.setBlock(at, joined, Block.UPDATE_CLIENTS);
        }
        BlockPos stand = middle.relative(ahead, -2).above();
        player.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, java.util.Set.of(), ahead.toYRot(), 20, false);
        context.getSource().sendSuccess(() -> Component.literal("Built a raft at " + middle.toShortString() + ", helm at " + helm.toShortString()), false);
        return 1;
    }

    private static int sail(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos near = BlockPos.containing(source.getPosition());
        BlockPos helm = BlockPos.betweenClosedStream(near.offset(-8, -4, -8), near.offset(8, 4, 8))
                .filter(at -> level.getBlockState(at).getBlock() instanceof HelmBlock)
                .map(BlockPos::immutable).min(Comparator.comparingDouble(at -> at.distSqr(near))).orElse(null);
        if (helm == null) {
            source.sendFailure(Component.literal("No helm within 8 blocks."));
            return 0;
        }
        Component problem = RaftAssembly.setSail(level, helm);
        if (problem != null) {
            source.sendFailure(problem);
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Set sail from " + helm.toShortString()), false);
        return 1;
    }

    private static RaftEntity nearest(CommandSourceStack source) {
        Vec3 at = source.getPosition();
        List<RaftEntity> rafts = source.getLevel().getEntitiesOfClass(RaftEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(64));
        return rafts.stream().min(Comparator.comparingDouble(raft -> raft.distanceToSqr(at))).orElse(null);
    }

    private static int go(CommandContext<CommandSourceStack> context) {
        RaftEntity raft = nearest(context.getSource());
        if (raft == null) {
            context.getSource().sendFailure(Component.literal("No raft under sail nearby."));
            return 0;
        }
        double speed = DoubleArgumentType.getDouble(context, "speed");
        float turn = FloatArgumentType.getFloat(context, "turn");
        raft.command(speed, turn);
        context.getSource().sendSuccess(() -> Component.literal("Sailing at " + speed + ", turning " + turn), false);
        return 1;
    }

    private static int anchor(CommandContext<CommandSourceStack> context) {
        RaftEntity raft = nearest(context.getSource());
        if (raft == null) {
            context.getSource().sendFailure(Component.literal("No raft under sail nearby."));
            return 0;
        }
        Component problem = RaftAssembly.dropAnchor(context.getSource().getLevel(), raft);
        if (problem != null) {
            context.getSource().sendFailure(problem);
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.literal("Dropped anchor"), false);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> context) {
        RaftEntity raft = nearest(context.getSource());
        if (raft == null) {
            context.getSource().sendFailure(Component.literal("No raft under sail nearby."));
            return 0;
        }
        String where = String.format("raft at %.2f %.2f %.2f facing %.1f, speed %.3f, %d blocks, %d boxes", raft.getX(), raft.getY(),
                raft.getZ(), raft.getYRot(), raft.speed(), raft.blocks().size(), raft.boxCount());
        if (context.getSource().getEntity() instanceof Player player) {
            Vec3 local = RaftEntity.toRaft(player.getX() - raft.getX(), player.getY() - raft.getY(), player.getZ() - raft.getZ(), raft.getYRot());
            where += String.format("; you at %.2f %.2f %.2f on it, aboard %s", local.x, local.y, local.z,
                    raft.isAboard(player.position(), raft.position(), raft.getYRot()));
        }
        String message = where;
        context.getSource().sendSuccess(() -> Component.literal(message), false);
        return 1;
    }
}
