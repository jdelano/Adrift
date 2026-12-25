package dev.adrift.raft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The raft's anchor. Right-click it to drop it or raise it. While any anchor on a raft is down, the raft stays where it
 * is: the current doesn't carry it off and the helm won't move it, so its crew can go ashore and find it waiting.
 */
public class AnchorBlock extends Block {
    public static final MapCodec<AnchorBlock> CODEC = simpleCodec(AnchorBlock::new);
    public static final BooleanProperty DROPPED = BooleanProperty.create("dropped");
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);

    public AnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DROPPED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DROPPED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean dropping = !state.getValue(DROPPED);
            level.setBlock(pos, state.setValue(DROPPED, dropping), Block.UPDATE_ALL);
            level.playSound(null, pos, dropping ? SoundEvents.CHAIN_PLACE : SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.0F, dropping ? 0.7F : 1.0F);
            player.sendOverlayMessage(Component.translatable(dropping ? "message.adrift.anchor_dropped" : "message.adrift.anchor_raised"));
        }
        return InteractionResult.SUCCESS;
    }

    /** Whether this block state is an anchor that's down. */
    public static boolean holds(BlockState state) {
        return state.getBlock() instanceof AnchorBlock && state.getValue(DROPPED);
    }
}
