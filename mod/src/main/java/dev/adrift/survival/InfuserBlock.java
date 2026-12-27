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
 * own, with a screen like a compressor's, in two steps; its plan is in the Fifth Light's vault). Its screen ({@link
 * InfuserMenu}) takes what's to be infused in the upper slot and what to infuse it with in the lower, which goes into
 * the machine's store of that material: coal or charcoal is carbon (four pieces each), and carbon infused into
 * iron nuggets makes carbon steel nuggets; a carbon steel nugget is carbon steel (a piece each), and carbon steel infused
 * into a raft plank makes a carbon-infused plank the eel can't bite, and into a hook or a hammer its carbon one, which
 * never wears out ({@link #infused}). A bar between the slots fills as each piece infuses, {@link
 * InfuserBlockEntity#INFUSE} ticks a piece; what it's made comes out on the right. It stands over a campfire (John's call:
 * what's powered runs on campfires, until batteries), fed driftwood or another fuel through its side, as the still is,
 * and burns it only while it works.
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

    /** What an infuser infuses with: carbon (from coal or charcoal), or carbon steel (from the first step's nuggets). */
    public enum Material {
        NONE, CARBON, STEEL;

        /** What an item gives the infuser's gauge, or NONE. */
        public static Material of(ItemStack stack) {
            if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) return CARBON;
            if (stack.is(ModRegistry.CARBON_STEEL_NUGGET.get())) return STEEL;
            return NONE;
        }

        /** How many pieces one item of it infuses. */
        public int perItem() {
            return this == CARBON ? 4 : this == STEEL ? 1 : 0;
        }
    }

    /**
     * What an item comes out as, infused with a material, or null (John's calls: two steps; coal into iron nuggets makes
     * carbon steel, and carbon steel into wood makes reinforced raft planks, and a hook or a hammer its carbon one).
     */
    public static @Nullable Item infused(ItemStack stack, Material material) {
        if (material == Material.CARBON && stack.is(Items.IRON_NUGGET)) return ModRegistry.CARBON_STEEL_NUGGET.get();
        if (material != Material.STEEL) return null;
        if (stack.is(ModRegistry.RAFT_PLANK_ITEM.get())) return ModRegistry.REINFORCED_RAFT_PLANK_ITEM.get();
        if (stack.is(ModRegistry.HOOK_ITEM.get()) || stack.is(ModRegistry.IRON_HOOK.get())) return ModRegistry.CARBON_HOOK.get();
        if (stack.is(ModRegistry.HAMMER.get())) return ModRegistry.CARBON_HAMMER.get();
        return null;
    }

    /** Whether an item goes in the upper slot: something one material or the other infuses. */
    public static boolean infusable(ItemStack stack) {
        return infused(stack, Material.CARBON) != null || infused(stack, Material.STEEL) != null;
    }

    /** Fuel for its campfire, fed through its side: driftwood, or another fuel that isn't something it infuses or with. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (Material.of(stack) != Material.NONE || infusable(stack) || !(level.getBlockEntity(pos) instanceof InfuserBlockEntity infuser)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        int value = InfuserBlockEntity.fuelValue(level, stack);
        if (value <= 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            if (infuser.addFuel(value)) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
            } else {
                player.sendOverlayMessage(Component.translatable("message.adrift.infuser_fuel_full"));
            }
        }
        return InteractionResult.SUCCESS;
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
