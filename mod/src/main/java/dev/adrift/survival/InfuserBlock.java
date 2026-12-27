package dev.adrift.survival;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The infuser (John's calls: the survivor works out how to make more of the raft's carbon polymer, in a machine of their
 * own, with a screen like a compressor's; its plan is in the Fifth Light's vault): it drives carbon into a material, a
 * piece at a time. Its screen ({@link InfuserMenu}) takes what's to be infused in the upper slot (a raft plank comes out
 * a carbon-infused plank the eel can't bite; an iron ingot a carbon alloy ingot; a hook or a hammer its carbon one,
 * which never wears out), coal or charcoal in the lower (each fills the carbon gauge for {@link
 * InfuserBlockEntity#PER_COAL} pieces), and gives what it's made on the right, {@link InfuserBlockEntity#INFUSE} ticks a
 * piece.
 */
public class InfuserBlock extends BaseEntityBlock {
    public static final MapCodec<InfuserBlock> CODEC = simpleCodec(InfuserBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 15, 15);

    public InfuserBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    public MapCodec<InfuserBlock> codec() {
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

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InfuserBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.INFUSER_ENTITY.get(), InfuserBlockEntity::tick);
    }

    /** What an item comes out as, infused, or null if it can't be (John's call: wood, a hook, whatever goes in on top). */
    public static @Nullable Item infused(ItemStack stack) {
        if (stack.is(ModRegistry.RAFT_PLANK_ITEM.get())) return ModRegistry.REINFORCED_RAFT_PLANK_ITEM.get();
        if (stack.is(Items.IRON_INGOT)) return ModRegistry.CARBON_ALLOY_INGOT.get();
        if (stack.is(ModRegistry.HOOK_ITEM.get()) || stack.is(ModRegistry.IRON_HOOK.get())) return ModRegistry.CARBON_HOOK.get();
        if (stack.is(ModRegistry.HAMMER.get())) return ModRegistry.CARBON_HAMMER.get();
        return null;
    }

    /** Whether an item is carbon to infuse with. */
    public static boolean carbon(ItemStack stack) {
        return stack.is(Items.COAL) || stack.is(Items.CHARCOAL);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof InfuserBlockEntity infuser) player.openMenu(infuser);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, boolean movedByPiston) {
        net.minecraft.world.Containers.updateNeighboursAfterDestroy(state, level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0.04, 0);
        if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.8,
                pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.02, 0);
    }
}
