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
    /** Fuel left in its firebox, in ticks. */
    private int fuel;
    /** How long a batch takes (sent to clients with the progress, as the in-game test can shorten it on the server). */
    private int boilOf = StillBlock.BOIL;

    public StillBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.STILL_ENTITY.get(), pos, state);
    }

    /** A new batch: start from cold. */
    void restart() {
        boiled = 0;
        setChanged();
        tellClients();
    }

    /** Fuel left in its firebox, in ticks (on the client, as of the last second). */
    public int fuel() {
        return fuel;
    }

    /** Fuel fed to its fire. */
    void addFuel(int ticks) {
        fuel += ticks;
        setChanged();
        tellClients();
    }

    /** How far the batch has boiled, 0 to 1 (on the client, as of the last second). */
    public float progress() {
        return boilOf > 0 ? Math.min(1, boiled / (float) boilOf) : 0;
    }

    /** About how many seconds the batch has left. */
    public int secondsLeft() {
        return Math.max(0, (boilOf - boiled + 19) / 20);
    }

    /** Its progress to clients (a raft's too: hold/ServerLevelMixin), for the bar shown while it's looked at (SurvivalClient). */
    private void tellClients() {
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    static void tick(Level level, BlockPos pos, BlockState state, StillBlockEntity still) {
        // Its fire burns only while there's seawater to boil, as a furnace's does, and is drawn lit while it does.
        boolean burning = state.getValue(StillBlock.LEVEL) > 0 && !state.getValue(StillBlock.FRESH) && still.fuel > 0;
        if (state.getValue(StillBlock.LIT) != burning) {
            state = state.setValue(StillBlock.LIT, burning);
            level.setBlock(pos, state, net.minecraft.world.level.block.Block.UPDATE_ALL);
            still.tellClients();
        }
        if (!burning) return;
        still.fuel--;
        still.boilOf = StillBlock.boilTicks();
        if (++still.boiled >= still.boilOf) {
            still.boiled = 0;
            StillBlock.boiled((ServerLevel) level, pos, state);
        }
        if (still.boiled % 20 == 0) {
            still.setChanged();
            still.tellClients();
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        boiled = input.getIntOr("Boiled", 0);
        boilOf = input.getIntOr("BoilOf", StillBlock.BOIL);
        fuel = input.getIntOr("Fuel", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Boiled", boiled);
        output.putInt("BoilOf", boilOf);
        output.putInt("Fuel", fuel);
    }
}
