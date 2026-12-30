package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The combination lock's screen ({@code client/CombinationLockScreen}): its three dials and its handle. Buttons: 0 to 2
 * turn a dial up (the first first), 3 to 5 down, 6 tries the handle.
 */
public class CombinationLockMenu extends AbstractContainerMenu {
    public static final int HANDLE = 6;
    private final ContainerData data;
    private final @Nullable CombinationLockBlockEntity lock;

    /** On the client. */
    public CombinationLockMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainerData(3), null);
    }

    public CombinationLockMenu(int containerId, Inventory inventory, ContainerData data, @Nullable CombinationLockBlockEntity lock) {
        super(ModRegistry.COMBINATION_LOCK_MENU.get(), containerId);
        checkContainerDataCount(data, 3);
        this.data = data;
        this.lock = lock;
        addDataSlots(data);
    }

    public int dial(int i) {
        return data.get(i);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (lock == null) return false;
        if (id >= 0 && id < 6) lock.turn(id % 3, id < 3);
        else if (id == HANDLE) {
            if (lock.tryHandle(player)) player.closeContainer();
        } else return false;
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return lock == null || !lock.isRemoved() && player.distanceToSqr(lock.getBlockPos().getCenter()) < 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
