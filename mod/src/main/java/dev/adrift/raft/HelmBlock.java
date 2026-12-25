package dev.adrift.raft;

import com.mojang.serialization.MapCodec;
import dev.adrift.hold.RaftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The raft's helm: right-click it to take the wheel and steer the raft. It faces the way the raft sails, the way the
 * player faced when placing it. Like every block of a raft, it's really in the hold, so it finds its raft's ship there.
 */
public class HelmBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<HelmBlock> CODEC = simpleCodec(HelmBlock::new);

    public HelmBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            RaftEntity ship = RaftWorld.get(serverLevel.getServer()).shipFor(pos);
            if (ship == null) {
                player.sendOverlayMessage(Component.translatable("message.adrift.no_raft"));
            } else {
                ship.takeHelm(player, pos.subtract(ship.origin()), state.getValue(FACING));
                player.sendOverlayMessage(Component.translatable("message.adrift.steer"));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
