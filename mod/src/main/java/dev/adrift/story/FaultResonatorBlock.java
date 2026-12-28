package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import dev.adrift.survival.InfuserBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The Fault Resonator (John's calls: nine parts, one in each keeper's vault, make a machine of Adrift's own that lifts
 * the sea; everything powered runs on a campfire): the institute's last resort, crafted from the nine parts. Tuned with
 * the observatory's data (right-clicked with it), standing on the Rise, where the readings put the fault's weak point,
 * and fed driftwood through its side, it charges while its fire burns ({@link FaultResonatorBlockEntity#CHARGE}). Charged,
 * two right-clicks fire it: the ground shakes, and the {@link Epilogue} shows what comes after. Fired, right-clicking it
 * shows the epilogue again. Right-clicked otherwise, it says what it still needs.
 */
public class FaultResonatorBlock extends BaseEntityBlock {
    public static final MapCodec<FaultResonatorBlock> CODEC = simpleCodec(FaultResonatorBlock::new);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 16, 15);

    public FaultResonatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(CHARGED, false));
    }

    @Override
    public MapCodec<FaultResonatorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, CHARGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FaultResonatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.FAULT_RESONATOR_ENTITY.get(), FaultResonatorBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FaultResonatorBlockEntity resonator)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (stack.is(ModRegistry.OBSERVATORY_DATA.get())) {
            if (resonator.tuned()) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel server) {
                resonator.tune();
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.4F);
                player.sendSystemMessage(Component.translatable("message.adrift.resonator_tuned").append(" ").append(status(server, pos, resonator)));
            }
            return InteractionResult.SUCCESS;
        }
        int value = InfuserBlockEntity.fuelValue(level, stack);
        if (value <= 0 || stack.is(ModRegistry.OBSERVATORY_PASS.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel) {
            if (resonator.addFuel(value)) {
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
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)
                || !(level.getBlockEntity(pos) instanceof FaultResonatorBlockEntity resonator)) {
            return InteractionResult.SUCCESS;
        }
        if (resonator.fired()) {
            // Fired: it shows the epilogue again, to whoever asks.
            Epilogue.begin(server, pos, List.of(serverPlayer), true);
        } else if (state.getValue(CHARGED) && FaultResonatorBlockEntity.overFault(server, pos)) {
            if (level.getGameTime() - resonator.armedAt > 100) {
                resonator.armedAt = level.getGameTime();
                player.sendSystemMessage(Component.translatable("message.adrift.resonator_confirm"));
                level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.5F, 0.6F);
            } else {
                resonator.fire();
                Epilogue.begin(server, pos, server.getServer().getPlayerList().getPlayers(), false);
            }
        } else {
            player.sendSystemMessage(status(server, pos, resonator));
        }
        return InteractionResult.SUCCESS;
    }

    /** What it still needs, or how far it's charged. */
    static Component status(ServerLevel level, BlockPos pos, FaultResonatorBlockEntity resonator) {
        if (!resonator.tuned()) return Component.translatable("message.adrift.resonator_untuned");
        if (!FaultResonatorBlockEntity.overFault(level, pos)) {
            BlockPos at = ChartTableBlock.onOcean(level, pos);
            long seed = level.getServer().overworld().getSeed();
            return Component.translatable("message.adrift.resonator_away", at == null ? "?" : dev.adrift.world.Lighthouses.bearing(at, Survivors.at(seed)));
        }
        int percent = resonator.charge() * 100 / FaultResonatorBlockEntity.chargeTime();
        if (resonator.charge() >= FaultResonatorBlockEntity.chargeTime()) return Component.translatable("message.adrift.resonator_charged");
        if (resonator.fuel() <= 0) return Component.translatable("message.adrift.resonator_no_fire", percent);
        return Component.translatable("message.adrift.resonator_charging", percent);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.05, 0);
        }
        if (state.getValue(CHARGED)) {
            for (int i = 0; i < 2; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.6 + random.nextDouble() * 0.5,
                        pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0, 0);
            }
        }
    }
}
