package dev.adrift.survival;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A planter, learned from its plan in the Sixth Light's vault (the story's recipes, John's call: food that sails with the
 * raft, for the far lights): a box of soil for the deck. Plant wheat or beetroot seeds, a potato or a carrot in it, and
 * water it with fresh water (a cup or a bottle, enough for a whole crop); watered, it grows a stage every half minute
 * ({@link PlanterBlockEntity}). Grown, right-click to harvest it, and plant again.
 * The crop is drawn from Minecraft's crops' own textures, standing in the soil.
 */
public class PlanterBlock extends BaseEntityBlock {
    public static final MapCodec<PlanterBlock> CODEC = simpleCodec(PlanterBlock::new);
    public static final EnumProperty<Crop> CROP = EnumProperty.create("crop", Crop.class);
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 7);
    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, 3);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    /** What can grow in it: Minecraft's crops (wheat grows in eight stages, the others in four, shown at every other age). */
    public enum Crop implements StringRepresentable {
        NONE("none"), WHEAT("wheat"), CARROTS("carrots"), POTATOES("potatoes"), BEETROOTS("beetroots");

        private final String name;

        Crop(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        static @Nullable Crop planted(ItemStack stack) {
            if (stack.is(Items.WHEAT_SEEDS)) return WHEAT;
            if (stack.is(Items.CARROT)) return CARROTS;
            if (stack.is(Items.POTATO)) return POTATOES;
            if (stack.is(Items.BEETROOT_SEEDS)) return BEETROOTS;
            return null;
        }

        /** What it gives when grown: the crop, and seed to plant again. */
        ItemStack[] harvest(net.minecraft.util.RandomSource random) {
            return switch (this) {
                case WHEAT -> new ItemStack[] {new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT_SEEDS, 1 + random.nextInt(2))};
                case CARROTS -> new ItemStack[] {new ItemStack(Items.CARROT, 2 + random.nextInt(3))};
                case POTATOES -> new ItemStack[] {new ItemStack(Items.POTATO, 2 + random.nextInt(3))};
                case BEETROOTS -> new ItemStack[] {new ItemStack(Items.BEETROOT), new ItemStack(Items.BEETROOT_SEEDS, 1 + random.nextInt(2))};
                case NONE -> new ItemStack[0];
            };
        }
    }

    public PlanterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CROP, Crop.NONE).setValue(AGE, 0).setValue(WATER, 0));
    }

    @Override
    public MapCodec<PlanterBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CROP, AGE, WATER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlanterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.PLANTER_ENTITY.get(), PlanterBlockEntity::tick);
    }

    /** Grown, ready to harvest. */
    public static boolean grown(BlockState state) {
        return state.getValue(CROP) != Crop.NONE && state.getValue(AGE) == 7;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Watering, with fresh water: a cup's or a bottle's.
        boolean cup = stack.is(ModRegistry.FRESH_WATER_CUP.get());
        boolean bottle = stack.is(Items.POTION) && stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
        if ((cup || bottle) && state.getValue(WATER) < 3) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(WATER, 3), Block.UPDATE_ALL);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, cup ? new ItemStack(ModRegistry.CUP.get()) : new ItemStack(Items.GLASS_BOTTLE)));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(ModRegistry.SEAWATER_CUP.get()) || stack.is(ModRegistry.SALT_WATER_BOTTLE.get())) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.adrift.planter_salt"));
            return InteractionResult.SUCCESS;
        }
        // Planting.
        Crop crop = Crop.planted(stack);
        if (crop != null && state.getValue(CROP) == Crop.NONE) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(CROP, crop).setValue(AGE, 0), Block.UPDATE_ALL);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (grown(state)) {
            for (ItemStack item : state.getValue(CROP).harvest(level.getRandom())) {
                if (!player.getInventory().add(item)) player.drop(item, false);
            }
            level.setBlock(pos, state.setValue(CROP, Crop.NONE).setValue(AGE, 0), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else {
            player.sendOverlayMessage(Component.translatable(state.getValue(CROP) == Crop.NONE ? "message.adrift.planter_empty"
                    : state.getValue(WATER) == 0 ? "message.adrift.planter_dry" : "message.adrift.planter_growing"));
        }
        return InteractionResult.SUCCESS;
    }
}
