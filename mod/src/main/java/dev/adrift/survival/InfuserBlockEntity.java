package dev.adrift.survival;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An infuser's load, its carbon and what it's made (see {@link InfuserBlock}). */
public class InfuserBlockEntity extends BlockEntity {
    /** How long a piece takes, in ticks: ten seconds. */
    public static final int INFUSE = 10 * 20;
    /** For the in-game test: a quicker piece. */
    public static Integer testInfuse;
    /** The most it holds of what's to be infused, of carbon, and of what it's made. */
    public static final int MAX = 16;
    private ItemStack input = ItemStack.EMPTY, output = ItemStack.EMPTY;
    private int carbon, progress;

    public InfuserBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.INFUSER_ENTITY.get(), pos, state);
    }

    /** Takes in as much of a stack as fits (one kind at a time, and what it makes must stack with what's made): how many. */
    int load(ItemStack stack) {
        Item makes = InfuserBlock.infused(stack);
        if (makes == null || !input.isEmpty() && !ItemStack.isSameItem(input, stack)) return 0;
        if (!output.isEmpty() && !output.is(makes)) return 0;
        int taken = Math.min(stack.getCount(), MAX - input.getCount());
        if (taken <= 0) return 0;
        if (input.isEmpty()) input = stack.copyWithCount(taken);
        else input.grow(taken);
        setChanged();
        return taken;
    }

    /** Takes in as much carbon as fits: how many. */
    int addCarbon(int count) {
        int taken = Math.min(count, MAX - carbon);
        carbon += taken;
        if (taken > 0) setChanged();
        return taken;
    }

    ItemStack takeOutput() {
        ItemStack made = output;
        output = ItemStack.EMPTY;
        if (!made.isEmpty()) setChanged();
        return made;
    }

    Component status() {
        if (input.isEmpty()) return Component.translatable("message.adrift.infuser_empty");
        if (carbon == 0) return Component.translatable("message.adrift.infuser_no_carbon", input.getCount());
        return Component.translatable("message.adrift.infuser_working", input.getCount(), carbon);
    }

    static void tick(Level level, BlockPos pos, BlockState state, InfuserBlockEntity infuser) {
        Item makes = infuser.input.isEmpty() ? null : InfuserBlock.infused(infuser.input);
        boolean working = makes != null && infuser.carbon > 0 && infuser.output.getCount() < MAX;
        if (working && ++infuser.progress >= (testInfuse != null ? testInfuse : INFUSE)) {
            infuser.progress = 0;
            infuser.input.shrink(1);
            infuser.carbon--;
            if (infuser.output.isEmpty()) infuser.output = new ItemStack(makes);
            else infuser.output.grow(1);
            infuser.setChanged();
        }
        if (!working) infuser.progress = 0;
        if (state.getValue(InfuserBlock.LIT) != working) level.setBlock(pos, state.setValue(InfuserBlock.LIT, working), Block.UPDATE_ALL);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.input = input.read("Input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.output = input.read("Output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        carbon = input.getIntOr("Carbon", 0);
        progress = input.getIntOr("Progress", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Input", ItemStack.OPTIONAL_CODEC, input);
        output.store("Output", ItemStack.OPTIONAL_CODEC, this.output);
        output.putInt("Carbon", carbon);
        output.putInt("Progress", progress);
    }

    /** Broken, it gives back what was loaded, its carbon (as charcoal) and what it had made. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level == null) return;
        for (ItemStack stack : contents()) net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
    }

    /** What's left in it when it's broken: what was loaded, its carbon, and what it had made. */
    public java.util.List<ItemStack> contents() {
        java.util.List<ItemStack> all = new java.util.ArrayList<>();
        if (!input.isEmpty()) all.add(input.copy());
        if (!output.isEmpty()) all.add(output.copy());
        if (carbon > 0) all.add(new ItemStack(net.minecraft.world.item.Items.CHARCOAL, carbon));
        return all;
    }
}
