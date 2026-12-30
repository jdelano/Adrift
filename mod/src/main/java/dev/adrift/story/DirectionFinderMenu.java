package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The direction finder's screen: its brine cell's slot, its switch, four dials for the frequency's figures, what it
 * picks up and its radar ({@link Radar}), drawn by {@code client/DirectionFinderScreen}. Its buttons: 0 to 3
 * turn a figure up (the thousands first), 4 to 7 down, 8 the switch.
 */
public class DirectionFinderMenu extends AbstractContainerMenu {
    public static final int SWITCH = 8;
    /** Where the inventory's slots begin (on the screen), below the dials, the readout and the radar. */
    public static final int INVENTORY_Y = 142;
    private final Container container;
    private final ContainerData data;
    private final @Nullable DirectionFinderBlockEntity finder;

    /** On the client. */
    public DirectionFinderMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(1), new SimpleContainerData(8), null);
    }

    public DirectionFinderMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable DirectionFinderBlockEntity finder) {
        super(ModRegistry.DIRECTION_FINDER_MENU.get(), containerId);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, 8);
        this.container = container;
        this.data = data;
        this.finder = finder;
        container.startOpen(inventory.player);
        addSlot(new Slot(container, 0, 42, 17) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModRegistry.BRINE_CELL.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addStandardInventorySlots(inventory, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    /** The finder it's open on (on the server; null in a player's game). */
    public @Nullable DirectionFinderBlockEntity finder() {
        return finder;
    }

    public int frequency() {
        return data.get(0);
    }

    public boolean on() {
        return data.get(1) != 0;
    }

    public DirectionFinderBlockEntity.Status status() {
        DirectionFinderBlockEntity.Status[] all = DirectionFinderBlockEntity.Status.values();
        return all[Math.floorMod(data.get(2), all.length)];
    }

    public int aerials() {
        return data.get(3);
    }

    public int station() {
        return (short) data.get(4);
    }

    /** The station's bearing from the finder, in degrees: 0 north, clockwise. */
    public int bearing() {
        return data.get(5);
    }

    /** How strong its signal comes in, 1 to 5. */
    public int strength() {
        return data.get(6);
    }

    /** The cell's charge, a percentage, or -1 with none in. */
    public int charge() {
        return (short) data.get(7);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (finder == null) return false;
        if (id >= 0 && id < 8) finder.turn(id % 4, id < 4);
        else if (id == SWITCH) finder.toggle();
        else return false;
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    /** Shift-click: a brine cell into its slot; out of it, back to the inventory. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(ModRegistry.BRINE_CELL.get()) && !slots.get(0).hasItem()) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }
}
