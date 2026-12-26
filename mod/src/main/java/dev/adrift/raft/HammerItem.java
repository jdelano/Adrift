package dev.adrift.raft;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** The hammer: takes the raft's planks apart, and mends bitten ones (see {@link RaftPlankBlock}). Its tooltip says how. */
public class HammerItem extends Item {
    public HammerItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.adrift.hammer.apart").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("item.adrift.hammer.mend").withStyle(ChatFormatting.GRAY));
    }
}
