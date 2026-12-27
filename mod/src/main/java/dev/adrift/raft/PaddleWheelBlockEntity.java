package dev.adrift.raft;

import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A paddle wheel's fuel, burned while the helm drives its raft forward (see {@link PaddleWheelBlock}). */
public class PaddleWheelBlockEntity extends BlockEntity {
    private int fuel;

    public PaddleWheelBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.PADDLE_WHEEL_ENTITY.get(), pos, state);
    }

    public int fuel() {
        return fuel;
    }

    void addFuel(int ticks) {
        fuel += ticks;
        setChanged();
        show();
    }

    static void tick(Level level, BlockPos pos, BlockState state, PaddleWheelBlockEntity wheel) {
        RaftEntity ship = level.dimension() == Hold.HOLD ? RaftWorld.get(((ServerLevel) level).getServer()).shipFor(pos) : null;
        boolean burning = wheel.fuel > 0 && ship != null && ship.driving();
        if (burning) {
            wheel.fuel--;
            if (wheel.fuel % 20 == 0) wheel.setChanged();
        }
        if (state.getValue(PaddleWheelBlock.LIT) != burning || state.getValue(PaddleWheelBlock.FUELED) != wheel.fuel > 0) wheel.show();
    }

    /** Its state shows whether it has fuel (it counts as sail, on clients too) and whether it's burning. */
    private void show() {
        if (level == null) return;
        BlockState state = getBlockState();
        RaftEntity ship = level.dimension() == Hold.HOLD ? RaftWorld.get(((ServerLevel) level).getServer()).shipFor(worldPosition) : null;
        BlockState shown = state.setValue(PaddleWheelBlock.FUELED, fuel > 0)
                .setValue(PaddleWheelBlock.LIT, fuel > 0 && ship != null && ship.driving());
        if (shown != state) level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuel = input.getIntOr("Fuel", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Fuel", fuel);
    }
}
