package dev.adrift.survival;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A planter's time towards its crop's next stage (see {@link PlanterBlock}): it grows only while watered. */
public class PlanterBlockEntity extends BlockEntity {
    /** How long a stage takes, in ticks: thirty seconds (wheat's eight stages, four minutes; the others', two). */
    public static final int STAGE = 30 * 20;
    /** For the in-game test: a quicker stage. */
    public static Integer testStage;
    private int growing, stages;

    public PlanterBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.PLANTER_ENTITY.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, PlanterBlockEntity planter) {
        if (state.getValue(PlanterBlock.CROP) == PlanterBlock.Crop.NONE || state.getValue(PlanterBlock.AGE) == 7 || state.getValue(PlanterBlock.WATER) == 0) return;
        if (++planter.growing < (testStage != null ? testStage : STAGE)) {
            if (planter.growing % 100 == 0) planter.setChanged();
            return;
        }
        planter.growing = 0;
        // Wheat grows a stage at a time; the four-stage crops two ages at a time (they're drawn at every other age).
        int step = state.getValue(PlanterBlock.CROP) == PlanterBlock.Crop.WHEAT ? 1 : 2;
        // It drinks a watering's third every third stage, so one watering sees a whole crop through (wheat's seven).
        int water = state.getValue(PlanterBlock.WATER) - (++planter.stages % 3 == 0 ? 1 : 0);
        level.setBlock(pos, state.setValue(PlanterBlock.AGE, Math.min(7, state.getValue(PlanterBlock.AGE) + step))
                .setValue(PlanterBlock.WATER, Math.max(0, water)), Block.UPDATE_ALL);
        planter.setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        growing = input.getIntOr("Growing", 0);
        stages = input.getIntOr("Stages", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Growing", growing);
        output.putInt("Stages", stages);
    }
}
