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
 * The infuser's screen (John's calls: like a compressor's, what's to be infused in the upper slot and what to infuse it
 * with in the lower, and between them a bar that fills as each piece infuses).
 */
public class InfuserMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    /** On the client. */
    public InfuserMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(3), new SimpleContainerData(6));
    }

    public InfuserMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModRegistry.INFUSER_MENU.get(), containerId);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, 6);
        this.container = container;
        this.data = data;
        container.startOpen(inventory.player);
        addSlot(new Slot(container, InfuserBlockEntity.INPUT, 56, 17) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return InfuserBlock.infusable(stack);
            }
        });
        addSlot(new Slot(container, InfuserBlockEntity.MATERIAL, 56, 53) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return InfuserBlock.Material.of(stack) != InfuserBlock.Material.NONE;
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

    /** How many pieces' worth its stores hold, of carbon and of carbon steel. */
    public int carbon() {
        return data.get(2);
    }

    public int steel() {
        return data.get(3);
    }

    /** How long its campfire has fuel for, in ticks of working. */
    public int fuel() {
        return data.get(5);
    }

    /** What the piece in hand is infused with. */
    public InfuserBlock.Material using() {
        return InfuserBlock.Material.values()[Math.floorMod(data.get(4), 3)];
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    /** Shift-click: what infuses with to the lower slot, what's infused to the upper; out of the infuser, back to the inventory. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, copy);
        } else if (InfuserBlock.Material.of(stack) != InfuserBlock.Material.NONE) {
            if (!moveItemStackTo(stack, InfuserBlockEntity.MATERIAL, InfuserBlockEntity.MATERIAL + 1, false)) return ItemStack.EMPTY;
        } else if (InfuserBlock.infusable(stack)) {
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
