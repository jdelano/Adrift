package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A brine cell (John's call: the radio runs on a battery the player makes; Adrift's own, a seawater cell): copper and
 * iron in a jar of seawater, which makes a weak current as the iron wears away. It powers a direction finder, a charge a
 * tick while it's switched on, {@link #CHARGE} in all (ten minutes); its bar shows what's left. Spent, it's filled again
 * with seawater and a fresh iron nugget (its own recipe).
 */
public class BrineCellItem extends Item {
    /** A full cell's charge, in ticks of listening. */
    public static final int CHARGE = 10 * 60 * 20;

    public BrineCellItem(Properties properties) {
        super(properties);
    }

    /** Whether a stack is a cell with charge left. */
    public static boolean charged(ItemStack stack) {
        return stack.is(ModRegistry.BRINE_CELL.get()) && stack.getDamageValue() < stack.getMaxDamage();
    }

    /** A cell's charge as a percentage (rounded up while any's left), or -1 for no cell. */
    public static int percent(ItemStack stack) {
        if (!stack.is(ModRegistry.BRINE_CELL.get())) return -1;
        int left = stack.getMaxDamage() - stack.getDamageValue();
        return left <= 0 ? 0 : Math.max(1, left * 100 / stack.getMaxDamage());
    }

    /** Draws charge from a cell (never below empty). */
    public static void drain(ItemStack stack, int ticks) {
        stack.setDamageValue(Math.min(stack.getMaxDamage(), stack.getDamageValue() + ticks));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        int percent = percent(stack);
        builder.accept((percent > 0 ? Component.translatable("item.adrift.brine_cell.charge", percent)
                : Component.translatable("item.adrift.brine_cell.spent")).withStyle(ChatFormatting.GRAY));
    }
}
