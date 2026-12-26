package dev.adrift.survival;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** How far a still's batch has boiled (see {@link StillBlock}). */
public class StillBlockEntity extends BlockEntity {
    private int boiled;

    public StillBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.STILL_ENTITY.get(), pos, state);
    }

    /** A new batch: start from cold. */
    void restart() {
        boiled = 0;
        setChanged();
    }

    static void tick(Level level, BlockPos pos, BlockState state, StillBlockEntity still) {
        if (state.getValue(StillBlock.LEVEL) == 0 || state.getValue(StillBlock.FRESH) || !StillBlock.heated(level, pos)) return;
        if (++still.boiled >= StillBlock.boilTicks()) {
            still.boiled = 0;
            StillBlock.boiled((ServerLevel) level, pos, state);
        }
        if (still.boiled % 20 == 0) still.setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        boiled = input.getIntOr("Boiled", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Boiled", boiled);
    }
}
