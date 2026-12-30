package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.world.Lighthouses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A station's radio beacon (John's call: the way to each island found by radio): the set in each keeper's hut that the
 * keepers left sending when they went, its lamp blinking, on the station's own frequency ({@link
 * Lighthouses#frequency}), which a direction finder tuned to it follows. It can't be broken. Right-clicked, its dial
 * says what it sends on.
 */
public class StationBeaconBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<StationBeaconBlock> CODEC = simpleCodec(StationBeaconBlock::new);
    /** Whose it is: light n's, or the Rise's camp ({@link Lighthouses#RISE}). */
    public static final IntegerProperty STATION = IntegerProperty.create("station", 0, Lighthouses.RISE);
    private static final VoxelShape SHAPE = Block.box(2, 0, 3, 14, 14, 13);

    public StationBeaconBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STATION, 0));
    }

    @Override
    public MapCodec<StationBeaconBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STATION);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            int station = state.getValue(STATION);
            String name = Lighthouses.stationName(station);
            player.sendSystemMessage(Component.translatable("message.adrift.station_beacon", Character.toUpperCase(name.charAt(0)) + name.substring(1),
                    Lighthouses.frequency(server.getServer().overworld().getSeed(), station)));
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.5F, 1.8F);
        }
        return InteractionResult.SUCCESS;
    }
}
