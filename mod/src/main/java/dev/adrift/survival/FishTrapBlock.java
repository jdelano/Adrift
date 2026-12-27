package dev.adrift.survival;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A fish trap, learned from its plan in the Fourth Light's vault (the story's recipes, John's call: food for the long
 * sails, where land is far apart): a cage of sticks and kelp rope lashed onto the water beside the raft, as a net is. Now
 * and then ({@link FishTrapBlockEntity}) something swims in: a cod, a salmon, or a tropical fish. Right-click to empty it.
 * It catches only in the water: on a raft, lashed on beside it (not up on the deck); elsewhere, with water under or beside it.
 */
public class FishTrapBlock extends BaseEntityBlock {
    public static final MapCodec<FishTrapBlock> CODEC = simpleCodec(FishTrapBlock::new);

    public FishTrapBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<FishTrapBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FishTrapBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.FISH_TRAP_ENTITY.get(), FishTrapBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof FishTrapBlockEntity trap) player.openMenu(trap);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }
}
