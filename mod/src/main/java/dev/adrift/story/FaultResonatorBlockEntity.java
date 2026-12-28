package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import dev.adrift.survival.InfuserBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Fault Resonator's state: tuned with the observatory's data or not, the fuel its campfire has, how far it's charged
 * (it charges only while it burns, tuned, on the Rise), and whether it has been fired.
 */
public class FaultResonatorBlockEntity extends BlockEntity {
    /** How long its fire must burn to charge it: thirty seconds, a driftwood and a half. */
    public static final int CHARGE = 30 * 20;
    /** For the in-game test: a shorter charge, if set. */
    public static int testCharge;
    private boolean tuned, fired;
    private int fuel, charge;
    /** When a player last clicked it charged (the first of the two clicks that fire it), in game ticks. */
    long armedAt = -1000;
    /** Whether it stands over the fault, looked at again every second (a raft carrying it moves). */
    private boolean over;

    public FaultResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.FAULT_RESONATOR_ENTITY.get(), pos, state);
    }

    /** How long it takes to charge. */
    public static int chargeTime() {
        return testCharge > 0 ? testCharge : CHARGE;
    }

    public boolean tuned() {
        return tuned;
    }

    public boolean fired() {
        return fired;
    }

    public int fuel() {
        return fuel;
    }

    public int charge() {
        return charge;
    }

    void tune() {
        tuned = true;
        setChanged();
    }

    void fire() {
        fired = true;
        setChanged();
    }

    boolean addFuel(int ticks) {
        if (fuel + ticks > InfuserBlockEntity.MAX_FUEL) return false;
        fuel += ticks;
        setChanged();
        return true;
    }

    /** Whether it stands where the readings say the fault can be struck: on the Rise (or on a raft at the Rise). */
    public static boolean overFault(ServerLevel level, BlockPos pos) {
        BlockPos at = ChartTableBlock.onOcean(level, pos);
        return at != null && Survivors.near(level.getServer().overworld().getSeed(), at);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FaultResonatorBlockEntity resonator) {
        if (!(level instanceof ServerLevel server)) return;
        boolean burning = false;
        if (level.getGameTime() % 20 == 0 || resonator.charge == 0) resonator.over = overFault(server, pos);
        if (resonator.tuned && !resonator.fired && resonator.charge < chargeTime() && resonator.fuel > 0 && resonator.over) {
            // Its campfire burns only while it charges.
            burning = true;
            resonator.fuel--;
            if (++resonator.charge >= chargeTime()) {
                level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.5F, 0.6F);
                for (var player : server.players()) {
                    if (player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < 32 * 32) player.sendSystemMessage(Component.translatable("message.adrift.resonator_charged"));
                }
            }
            if (resonator.charge % 20 == 0) resonator.setChanged();
        }
        boolean charged = resonator.charge >= chargeTime() && !resonator.fired;
        if (state.getValue(FaultResonatorBlock.LIT) != burning || state.getValue(FaultResonatorBlock.CHARGED) != charged) {
            level.setBlock(pos, state.setValue(FaultResonatorBlock.LIT, burning).setValue(FaultResonatorBlock.CHARGED, charged), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tuned = input.getBooleanOr("Tuned", false);
        fired = input.getBooleanOr("Fired", false);
        fuel = input.getIntOr("Fuel", 0);
        charge = input.getIntOr("Charge", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("Tuned", tuned);
        output.putBoolean("Fired", fired);
        output.putInt("Fuel", fuel);
        output.putInt("Charge", charge);
    }
}
