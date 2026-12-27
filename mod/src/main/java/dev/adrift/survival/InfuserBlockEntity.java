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
 * An infuser's three slots (what's to be infused above, what to infuse it with below, what it's made to the right:
 * {@link InfuserMenu}), its stores of carbon and of carbon steel (what's put below goes into its own; what's above draws
 * on the one it needs), and its progress on the piece in hand (see {@link InfuserBlock}).
 */
public class InfuserBlockEntity extends BaseContainerBlockEntity {
    public static final int INPUT = 0, MATERIAL = 1, OUTPUT = 2;
    /** How long a piece takes, in ticks: ten seconds. */
    public static final int INFUSE = 10 * 20;
    /** For the in-game test: a quicker piece. */
    public static Integer testInfuse;
    /** The most each store holds, in pieces. */
    public static final int MAX_STORED = 32;
    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private int carbon, steel, progress, fuel;
    /** How long a driftwood keeps its fire going, in ticks (two pieces), and the most fuel it holds. */
    public static final int DRIFTWOOD = 20 * 20, MAX_FUEL = 6 * 60 * 20;
    /** What the piece in hand is infused with (for the bar's colour). */
    private InfuserBlock.Material using = InfuserBlock.Material.NONE;

    /** What the screen shows: progress, the time a piece takes, the stores, and what the piece in hand is infused with. */
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> infuseTicks();
                case 2 -> carbon;
                case 3 -> steel;
                case 5 -> fuel;
                default -> using.ordinal();
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 2 -> carbon = value;
                case 3 -> steel = value;
                case 4 -> using = InfuserBlock.Material.values()[Math.floorMod(value, 3)];
                case 5 -> fuel = value;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    /** How long a stack's one item keeps its campfire going, in ticks, or 0: driftwood, or what a furnace burns. */
    public static int fuelValue(Level level, ItemStack stack) {
        if (stack.is(ModRegistry.DRIFTWOOD.get())) return DRIFTWOOD;
        return level.fuelValues().burnDuration(stack);
    }

    public int fuel() {
        return fuel;
    }

    /** Fed through its side (John's call: what's powered runs on a campfire, as the still does): whether it took it. */
    boolean addFuel(int ticks) {
        if (fuel + ticks > MAX_FUEL) return false;
        fuel += ticks;
        setChanged();
        return true;
    }

    private int store(InfuserBlock.Material material) {
        return material == InfuserBlock.Material.CARBON ? carbon : material == InfuserBlock.Material.STEEL ? steel : 0;
    }

    private void add(InfuserBlock.Material material, int amount) {
        if (material == InfuserBlock.Material.CARBON) carbon += amount;
        else if (material == InfuserBlock.Material.STEEL) steel += amount;
    }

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
        return slot == INPUT ? InfuserBlock.infusable(stack) : slot == MATERIAL && InfuserBlock.Material.of(stack) != InfuserBlock.Material.NONE;
    }

    static void tick(Level level, BlockPos pos, BlockState state, InfuserBlockEntity infuser) {
        // What's in the lower slot into its own store, an item at a time, while there's room.
        ItemStack feed = infuser.items.get(MATERIAL);
        InfuserBlock.Material fed = InfuserBlock.Material.of(feed);
        if (fed != InfuserBlock.Material.NONE && infuser.store(fed) + fed.perItem() <= MAX_STORED) {
            feed.shrink(1);
            infuser.add(fed, fed.perItem());
            infuser.setChanged();
        }
        // What's above, from the store it needs.
        ItemStack input = infuser.items.get(INPUT), output = infuser.items.get(OUTPUT);
        InfuserBlock.Material needs = input.isEmpty() ? InfuserBlock.Material.NONE
                : InfuserBlock.infused(input, InfuserBlock.Material.CARBON) != null ? InfuserBlock.Material.CARBON
                : InfuserBlock.infused(input, InfuserBlock.Material.STEEL) != null ? InfuserBlock.Material.STEEL : InfuserBlock.Material.NONE;
        Item makes = needs == InfuserBlock.Material.NONE || infuser.store(needs) == 0 ? null : InfuserBlock.infused(input, needs);
        boolean working = makes != null && infuser.fuel > 0 && (output.isEmpty() || output.is(makes) && output.getCount() < output.getMaxStackSize());
        infuser.using = working ? needs : InfuserBlock.Material.NONE;
        // Its campfire burns only while it works.
        if (working && --infuser.fuel % 20 == 0) infuser.setChanged();
        if (working && ++infuser.progress >= infuseTicks()) {
            infuser.progress = 0;
            input.shrink(1);
            infuser.add(needs, -1);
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
        steel = input.getIntOr("Steel", 0);
        progress = input.getIntOr("Progress", 0);
        fuel = input.getIntOr("Fuel", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Carbon", carbon);
        output.putInt("Steel", steel);
        output.putInt("Progress", progress);
        output.putInt("Fuel", fuel);
    }
}
