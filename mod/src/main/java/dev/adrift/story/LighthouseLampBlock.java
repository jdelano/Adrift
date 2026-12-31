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
    /**
     * An oil lamp (the Third's: "Oil and flour for the Third Light, as every month"), and whether its reservoir has oil in it:
     * dry, it takes a cask of lamp oil before it takes the lens. False in lamps built before, which need none.
     */
    public static final BooleanProperty OIL = BooleanProperty.create("oil");
    public static final BooleanProperty FUELLED = BooleanProperty.create("fuelled");

    public LighthouseLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(WIRED, false).setValue(OIL, false).setValue(FUELLED, false));
    }

    /** Whether a lamp burns oil and has none. */
    public static boolean dry(BlockState state) {
        return state.getValue(OIL) && !state.getValue(FUELLED);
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
        builder.add(LIT, WIRED, OIL, FUELLED);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(LIT)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (stack.is(ModRegistry.LAMP_OIL.get()) && dry(state)) {
            if (level instanceof ServerLevel) {
                level.setBlock(pos, state.setValue(FUELLED, true), Block.UPDATE_ALL);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_LAVA, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1.4F);
                player.sendOverlayMessage(Component.translatable("message.adrift.lamp_fuelled"));
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(ModRegistry.LAMP_LENS.get()) && dry(state)) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.adrift.lamp_dry"));
            return InteractionResult.SUCCESS;
        }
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
