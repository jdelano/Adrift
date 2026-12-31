package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A lighthouse's lamp, dark until a lamp lens is set in it (see {@link Lights}). Lit, it's the brightest light there is. */
public class LighthouseLampBlock extends BaseEntityBlock {
    public static final MapCodec<LighthouseLampBlock> CODEC = simpleCodec(LighthouseLampBlock::new);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    /**
     * Wired to a station's generator (the Second's: {@link StationGeneratorBlock}): it lights only once the generator runs.
     * False in lamps built before (their saved states lack it), so they light with a lens alone, as ever.
     */
    public static final BooleanProperty WIRED = BooleanProperty.create("wired");

    public LighthouseLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(WIRED, false));
    }

    @Override
    protected MapCodec<LighthouseLampBlock> codec() {
        return CODEC;
    }

    /** For its beam (see {@code client/LampRenderer}). */
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LighthouseLampBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, WIRED);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(LIT)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!stack.is(ModRegistry.LAMP_LENS.get())) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.adrift.lamp_dark"));
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(WIRED) && level instanceof ServerLevel server && !Lights.powered(server, pos)) {
            player.sendOverlayMessage(Component.translatable("message.adrift.lamp_unpowered"));
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            Lights.lit(server, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
