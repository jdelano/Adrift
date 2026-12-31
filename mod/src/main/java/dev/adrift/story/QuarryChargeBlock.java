package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A quarry charge (the Fifth Light's, from her old quarry's powder store: "It's how we moved rock for thirty years", Kasimir
 * Hale's note says): set down, and lit with a torch or a flint and steel, its fuse burns three seconds, then it blasts,
 * clearing the rubble round it ({@link #RUBBLE_REACH} blocks), which nothing else shifts. The blast breaks nothing else but
 * hurts anyone who didn't stand back.
 */
public class QuarryChargeBlock extends Block {
    public static final MapCodec<QuarryChargeBlock> CODEC = simpleCodec(QuarryChargeBlock::new);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    /** How long its fuse burns, in ticks, and how far round it a blast clears rubble. */
    public static final int FUSE = 60, RUBBLE_REACH = 5;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 9, 12);

    public QuarryChargeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected MapCodec<QuarryChargeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static boolean flame(ItemStack stack) {
        return stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(LIT) || !flame(stack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel) {
            level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, FUSE);
            level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (stack.is(Items.FLINT_AND_STEEL)) stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
            else if (stack.is(Items.FIRE_CHARGE) && !player.getAbilities().instabuild) stack.shrink(1);
            player.sendOverlayMessage(Component.translatable("message.adrift.charge_lit"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && !state.getValue(LIT)) player.sendOverlayMessage(Component.translatable("message.adrift.charge_unlit"));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 2.0F, Level.ExplosionInteraction.NONE);
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-RUBBLE_REACH, -RUBBLE_REACH, -RUBBLE_REACH), pos.offset(RUBBLE_REACH, RUBBLE_REACH, RUBBLE_REACH))) {
            if (at.distSqr(pos) <= RUBBLE_REACH * RUBBLE_REACH && level.getBlockState(at).is(ModRegistry.RUBBLE.get())) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.POOF, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 0, 0.03, 0);
        if (random.nextInt(2) == 0) level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 0, 0.01, 0);
    }
}
