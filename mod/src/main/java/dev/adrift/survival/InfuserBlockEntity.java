package dev.adrift.survival;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An infuser's three slots (what's to be infused above, carbon below, what it's made to the right, as in a furnace's
 * screen: {@link InfuserMenu}), its carbon gauge, and its progress on the piece in hand (see {@link InfuserBlock}).
 */
public class InfuserBlockEntity extends BaseContainerBlockEntity {
    public static final int INPUT = 0, CARBON = 1, OUTPUT = 2;
    /** How long a piece takes, in ticks: ten seconds. */
    public static final int INFUSE = 10 * 20;
    /** For the in-game test: a quicker piece. */
    public static Integer testInfuse;
    /** How much carbon a coal or charcoal gives (a piece infused takes one), and the most the gauge holds. */
    public static final int PER_COAL = 4, MAX_CARBON = 32;
    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private int carbon, progress;

    /** What the screen shows: progress, the time a piece takes, the carbon gauge and its most. */
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> infuseTicks();
                case 2 -> carbon;
                default -> MAX_CARBON;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) progress = value;
            else if (index == 2) carbon = value;
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public InfuserBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.INFUSER_ENTITY.get(), pos, state);
    }

    static int infuseTicks() {
        return testInfuse != null ? testInfuse : INFUSE;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.adrift.infuser");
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
        return 3;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new InfuserMenu(containerId, inventory, this, data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT ? InfuserBlock.infused(stack) != null : slot == CARBON && InfuserBlock.carbon(stack);
    }

    static void tick(Level level, BlockPos pos, BlockState state, InfuserBlockEntity infuser) {
        // Carbon from the lower slot into the gauge, a coal at a time, while there's room.
        ItemStack coal = infuser.items.get(CARBON);
        if (!coal.isEmpty() && InfuserBlock.carbon(coal) && infuser.carbon + PER_COAL <= MAX_CARBON) {
            coal.shrink(1);
            infuser.carbon += PER_COAL;
            infuser.setChanged();
        }
        ItemStack input = infuser.items.get(INPUT), output = infuser.items.get(OUTPUT);
        Item makes = input.isEmpty() ? null : InfuserBlock.infused(input);
        boolean room = makes != null && (output.isEmpty() || output.is(makes) && output.getCount() < output.getMaxStackSize());
        boolean working = room && infuser.carbon > 0;
        if (working && ++infuser.progress >= infuseTicks()) {
            infuser.progress = 0;
            input.shrink(1);
            infuser.carbon--;
            if (output.isEmpty()) infuser.items.set(OUTPUT, new ItemStack(makes));
            else output.grow(1);
            infuser.setChanged();
        }
        if (!working) infuser.progress = 0;
        if (state.getValue(InfuserBlock.LIT) != working) level.setBlock(pos, state.setValue(InfuserBlock.LIT, working), Block.UPDATE_ALL);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        carbon = input.getIntOr("Carbon", 0);
        progress = input.getIntOr("Progress", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Carbon", carbon);
        output.putInt("Progress", progress);
    }
}
