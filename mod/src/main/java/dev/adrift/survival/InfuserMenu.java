package dev.adrift.survival;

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

/**
 * The infuser's screen (John's call: like a compressor's, what's to be infused in the upper slot and the carbon in the
 * lower one): laid out as a furnace's, its arrow the piece's progress and its flame the carbon gauge.
 */
public class InfuserMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    /** On the client. */
    public InfuserMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(3), new SimpleContainerData(4));
    }

    public InfuserMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModRegistry.INFUSER_MENU.get(), containerId);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, 4);
        this.container = container;
        this.data = data;
        container.startOpen(inventory.player);
        addSlot(new Slot(container, InfuserBlockEntity.INPUT, 56, 17) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return InfuserBlock.infused(stack) != null;
            }
        });
        addSlot(new Slot(container, InfuserBlockEntity.CARBON, 56, 53) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return InfuserBlock.carbon(stack);
            }
        });
        addSlot(new Slot(container, InfuserBlockEntity.OUTPUT, 116, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlots(data);
    }

    /** How far through the piece in hand it is, 0 to 1. */
    public float progress() {
        int total = data.get(1);
        return total <= 0 ? 0 : Math.min(1, data.get(0) / (float) total);
    }

    /** How full its carbon gauge is, 0 to 1. */
    public float carbon() {
        int max = data.get(3);
        return max <= 0 ? 0 : Math.min(1, data.get(2) / (float) max);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    /** Shift-click: carbon to the lower slot, what infuses to the upper; out of the infuser, back to the inventory. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, copy);
        } else if (InfuserBlock.carbon(stack)) {
            if (!moveItemStackTo(stack, InfuserBlockEntity.CARBON, InfuserBlockEntity.CARBON + 1, false)) return ItemStack.EMPTY;
        } else if (InfuserBlock.infused(stack) != null) {
            if (!moveItemStackTo(stack, InfuserBlockEntity.INPUT, InfuserBlockEntity.INPUT + 1, false)) return ItemStack.EMPTY;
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
