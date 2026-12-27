package dev.adrift.survival;

import dev.adrift.flotsam.FlotsamNetBlockEntity;
import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.RaftEntity;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A fish trap's nine slots and its wait for the next catch (see {@link FishTrapBlock}); its catch shows on top, as a net's. */
public class FishTrapBlockEntity extends FlotsamNetBlockEntity {
    /** How long between catches, in ticks, least and most: a minute to two. */
    public static final int CATCH_MIN = 60 * 20, CATCH_MAX = 120 * 20;
    /** For the in-game test: a quicker catch. */
    public static Integer testCatch;
    private int wait = -1;

    public FishTrapBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.FISH_TRAP_ENTITY.get(), pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.adrift.fish_trap");
    }

    static void tick(Level level, BlockPos pos, BlockState state, FishTrapBlockEntity trap) {
        if (trap.wait < 0) trap.wait = nextWait(level);
        if (--trap.wait > 0) return;
        trap.wait = nextWait(level);
        if (!inWater((ServerLevel) level, pos)) return;
        float roll = level.getRandom().nextFloat();
        ItemStack fish = new ItemStack(roll < 0.55F ? Items.COD : roll < 0.85F ? Items.SALMON : roll < 0.95F ? Items.TROPICAL_FISH : Items.KELP);
        for (int i = 0; i < trap.getContainerSize() && !fish.isEmpty(); i++) {
            ItemStack in = trap.getItem(i);
            if (in.isEmpty()) {
                trap.setItem(i, fish);
                fish = ItemStack.EMPTY;
            } else if (ItemStack.isSameItemSameComponents(in, fish) && in.getCount() < in.getMaxStackSize()) {
                in.grow(1);
                fish = ItemStack.EMPTY;
                trap.setChanged();
            }
        }
    }

    private static int nextWait(Level level) {
        return testCatch != null ? testCatch : CATCH_MIN + level.getRandom().nextInt(CATCH_MAX - CATCH_MIN);
    }

    /** On a raft: lashed on the water beside it (in its deck's layer); elsewhere, with water under or beside it. */
    static boolean inWater(ServerLevel level, BlockPos pos) {
        if (level.dimension() == Hold.HOLD) {
            RaftEntity ship = RaftWorld.get(level.getServer()).shipFor(pos);
            return ship != null && pos.getY() == ship.origin().getY();
        }
        if (level.getFluidState(pos.below()).is(FluidTags.WATER)) return true;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        wait = input.getIntOr("Wait", -1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Wait", wait);
    }
}
