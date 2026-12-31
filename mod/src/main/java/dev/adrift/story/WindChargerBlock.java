package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import dev.adrift.world.Lighthouses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Fourth Light's wind charger (Bea Lund's: her light "went out ... slowly, like a battery dying", the Fifth's keeper
 * saw), on its mast on her ridge, which charges the batteries her lamp runs on ({@link LighthouseLampBlock#WIRED}). The
 * gale tore off its three blades ({@link FallenBladeBlock}); each fitted back shows on its hub, and with all three it turns,
 * the battery house's bulbs light, and the story has the Fourth powered ({@link LightsState#powered}). It can't be broken.
 */
public class WindChargerBlock extends BaseEntityBlock {
    public static final MapCodec<WindChargerBlock> CODEC = simpleCodec(WindChargerBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty BLADES = IntegerProperty.create("blades", 0, 3);
    public static final BooleanProperty TURNING = BooleanProperty.create("turning");

    public WindChargerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(BLADES, 0).setValue(TURNING, false));
    }

    @Override
    protected MapCodec<WindChargerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BLADES, TURNING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WindChargerBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModRegistry.CHARGER_BLADE.get()) || state.getValue(BLADES) >= 3) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel server) {
            int blades = state.getValue(BLADES) + 1;
            if (!player.getAbilities().instabuild) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.4F, 1.6F);
            if (blades < 3) {
                level.setBlock(pos, state.setValue(BLADES, blades), Block.UPDATE_ALL);
                player.sendOverlayMessage(Component.translatable("message.adrift.charger_blade_fitted", blades));
            } else {
                level.setBlock(pos, state.setValue(BLADES, 3).setValue(TURNING, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.2F);
                player.sendSystemMessage(Component.translatable("message.adrift.charger_started"));
                charge(server, pos);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            if (state.getValue(TURNING)) {
                player.sendOverlayMessage(Component.translatable("message.adrift.charger_running"));
                charge(server, pos);
            } else {
                player.sendOverlayMessage(Component.translatable("message.adrift.charger_blades", state.getValue(BLADES)));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Turning: the battery house's bulbs (copper bulbs below the hub, round the mast's foot) lit, and the light powered. */
    private static void charge(ServerLevel level, BlockPos hub) {
        for (BlockPos at : BlockPos.betweenClosed(hub.offset(-7, -16, -7), hub.offset(7, -1, 7))) {
            BlockState bulb = level.getBlockState(at);
            if (bulb.is(Blocks.WAXED_COPPER_BULB) && !bulb.getValue(CopperBulbBlock.LIT)) level.setBlock(at, bulb.setValue(CopperBulbBlock.LIT, true), Block.UPDATE_ALL);
        }
        int n = Lighthouses.near(level.getSeed(), hub);
        if (n >= 0) LightsState.get(level.getServer()).power(n);
    }
}
