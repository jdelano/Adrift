package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A warding lantern's fuel, burning all the while it's lit (see {@link WardLanternBlock}). */
public class WardLanternBlockEntity extends BlockEntity {
    private int fuel;

    public WardLanternBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.WARD_LANTERN_ENTITY.get(), pos, state);
    }

    public int fuel() {
        return fuel;
    }

    void addFuel(int ticks) {
        fuel += ticks;
        setChanged();
        if (level != null && !getBlockState().getValue(WardLanternBlock.LIT)) level.setBlock(worldPosition, getBlockState().setValue(WardLanternBlock.LIT, true), Block.UPDATE_ALL);
    }

    static void tick(Level level, BlockPos pos, BlockState state, WardLanternBlockEntity lantern) {
        if (lantern.fuel > 0) {
            lantern.fuel--;
            if (lantern.fuel % 100 == 0) lantern.setChanged();
        }
        boolean lit = lantern.fuel > 0;
        if (state.getValue(WardLanternBlock.LIT) != lit) level.setBlock(pos, state.setValue(WardLanternBlock.LIT, lit), Block.UPDATE_ALL);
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
