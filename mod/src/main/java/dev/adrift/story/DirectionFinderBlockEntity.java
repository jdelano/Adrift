package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import dev.adrift.world.Lighthouses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A direction finder's brine cell (its one slot), the frequency it's tuned to, whether it's switched on, and what it
 * picks up (see {@link DirectionFinderBlock}). Switched on, it draws on its cell a charge a tick; every half second it
 * counts the aerial masts near it and, with enough and a charged cell, listens on its frequency: a station sending there
 * gives its bearing from where the finder is on the ocean (on a raft, the raft's place) and how strong it comes in. And
 * its radar ({@link Radar}): every two seconds, and at once when it's opened or retuned, it sends the islands round it to
 * the screens open on it.
 */
public class DirectionFinderBlockEntity extends BaseContainerBlockEntity {
    /** The aerial masts it needs near it (within {@link #AERIAL_REACH} across and {@link #AERIAL_RISE} up or down). */
    public static final int AERIALS = 3, AERIAL_REACH = 6, AERIAL_RISE = 3;

    /** What it's doing, for its screen. */
    public enum Status { OFF, NO_POWER, AERIALS, STATIC, TUNED }

    private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private int frequency = 1000;
    private boolean on;
    private Status status = Status.OFF;
    private int aerials, station = -1, bearing, strength;
    /** When it last sent its radar's scan, and whether it should send one at once (opened, retuned). */
    private long scanned = Long.MIN_VALUE;
    private boolean rescan;

    /** What its screen shows: the frequency, on, what it's doing, its aerials, the station, its bearing, the signal, the cell's charge. */
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> frequency;
                case 1 -> on ? 1 : 0;
                case 2 -> status.ordinal();
                case 3 -> aerials;
                case 4 -> station;
                case 5 -> bearing;
                case 6 -> strength;
                default -> BrineCellItem.percent(items.get(0));
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> frequency = value;
                case 1 -> on = value != 0;
                case 2 -> status = Status.values()[Math.floorMod(value, Status.values().length)];
                case 3 -> aerials = value;
                case 4 -> station = value;
                case 5 -> bearing = value;
                case 6 -> strength = value;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 8;
        }
    };

    public DirectionFinderBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.DIRECTION_FINDER_ENTITY.get(), pos, state);
    }

    public int frequency() {
        return frequency;
    }

    public boolean on() {
        return on;
    }

    public Status status() {
        return status;
    }

    public int station() {
        return station;
    }

    public int bearing() {
        return bearing;
    }

    public int strength() {
        return strength;
    }

    public int aerials() {
        return aerials;
    }

    /** A digit turned on its dial (0 the thousands, 3 the units), up or down, wrapping round, never below 1000. */
    public void turn(int digit, boolean up) {
        int place = (int) Math.pow(10, 3 - digit);
        int value = frequency / place % 10;
        int turned = Math.floorMod(value + (up ? 1 : -1), 10);
        if (digit == 0 && turned == 0) turned = up ? 1 : 9;
        frequency += (turned - value) * place;
        rescan = true;
        listen();
        setChanged();
    }

    /** Tuned straight to a frequency (four figures). */
    public void tune(int to) {
        frequency = Math.max(1000, Math.min(9999, to));
        rescan = true;
        listen();
        setChanged();
    }

    /** Switched on or off (on only with a charged cell). */
    public void toggle() {
        on = !on && BrineCellItem.charged(items.get(0));
        if (level != null) {
            level.playSound(null, worldPosition, on ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS, 0.8F, 1.2F);
            BlockState state = getBlockState();
            if (state.getValue(DirectionFinderBlock.ON) != on) level.setBlock(worldPosition, state.setValue(DirectionFinderBlock.ON, on), Block.UPDATE_ALL);
        }
        rescan = true;
        listen();
        setChanged();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.adrift.direction_finder");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(ModRegistry.BRINE_CELL.get());
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        rescan = true;
        return new DirectionFinderMenu(containerId, inventory, this, data, this);
    }

    static void tick(Level level, BlockPos pos, BlockState state, DirectionFinderBlockEntity finder) {
        if (finder.on) {
            ItemStack cell = finder.items.get(0);
            if (BrineCellItem.charged(cell)) {
                BrineCellItem.drain(cell, 1);
                if (level.getGameTime() % 20 == 0) finder.setChanged();
            }
            if (!BrineCellItem.charged(cell)) finder.toggle();
        }
        if (level.getGameTime() % 10 == 0) finder.listen();
    }

    /** What it picks up now (see the class's note). */
    void listen() {
        if (!(level instanceof ServerLevel server)) return;
        aerials = countAerials();
        station = -1;
        bearing = 0;
        strength = 0;
        if (!on) {
            status = Status.OFF;
        } else if (!BrineCellItem.charged(items.get(0))) {
            status = Status.NO_POWER;
        } else if (aerials < AERIALS) {
            status = Status.AERIALS;
        } else {
            long seed = server.getServer().overworld().getSeed();
            int heard = Lighthouses.station(seed, frequency);
            BlockPos from = ChartTableBlock.onOcean(server, worldPosition);
            if (heard < 0 || from == null) {
                status = Status.STATIC;
            } else {
                BlockPos to = Lighthouses.stationAt(seed, heard);
                double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
                double distance = Math.sqrt(dx * dx + dz * dz);
                station = heard;
                // Its bearing: 0 north, clockwise (north is -z).
                bearing = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz))), 360);
                strength = distance < 200 ? 5 : distance < 600 ? 4 : distance < 1200 ? 3 : distance < 2000 ? 2 : 1;
                status = Status.TUNED;
            }
            // The radar, to the screens open on this finder.
            long now = server.getGameTime();
            if (from != null && (rescan || now - scanned >= 40)) {
                List<ServerPlayer> watching = server.getServer().getPlayerList().getPlayers().stream()
                        .filter(player -> player.containerMenu instanceof DirectionFinderMenu menu && menu.finder() == this).toList();
                if (!watching.isEmpty()) {
                    Radar.Scan scan = Radar.scan(server, from, station);
                    for (ServerPlayer player : watching) player.connection.send(scan);
                }
                scanned = now;
                rescan = false;
            }
        }
    }

    private int countAerials() {
        int count = 0;
        for (BlockPos at : BlockPos.betweenClosed(worldPosition.offset(-AERIAL_REACH, -AERIAL_RISE, -AERIAL_REACH),
                worldPosition.offset(AERIAL_REACH, AERIAL_RISE, AERIAL_REACH))) {
            if (level.getBlockState(at).is(ModRegistry.AERIAL_MAST.get())) count++;
        }
        return count;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        frequency = Math.max(1000, Math.min(9999, input.getIntOr("Frequency", 1000)));
        on = input.getBooleanOr("On", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Frequency", frequency);
        output.putBoolean("On", on);
    }
}
