package dev.adrift.story;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * A salvaged plan (the recipes' progression, with the story's: John's call): what the voyage turns up, on islands and
 * in the lighthouses, teaches what nothing else does. Studied (right-click), it teaches its recipes and is used up; the
 * crafting picker shows a recipe only once it's learned. Its tooltip says what it teaches.
 */
public class PlanItem extends Item {
    private final List<String> recipes;
    private final String teaches;

    /** A plan teaching these recipes (ids), named in its tooltip by this translation key. */
    public PlanItem(Properties properties, String teaches, String... recipes) {
        super(properties);
        this.teaches = teaches;
        this.recipes = List.of(recipes);
    }

    /** Teaches a player this plan's recipes (as studying it does: story/Journey too): how many were new to them. */
    public int teach(ServerPlayer player) {
        List<RecipeHolder<?>> learned = new ArrayList<>();
        for (String id : recipes) {
            player.level().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).ifPresent(learned::add);
        }
        int taught = player.awardRecipes(learned);
        dev.adrift.Adrift.LOGGER.info("{} studied {}: {} of {} recipes found, {} new", player.getPlainTextName(), this, learned.size(), recipes.size(), taught);
        return taught;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            int taught = teach(serverPlayer);
            if (taught == 0) {
                player.sendOverlayMessage(Component.translatable("message.adrift.plan_known"));
                return InteractionResult.SUCCESS;
            }
            player.sendSystemMessage(Component.translatable("message.adrift.plan_learned", Component.translatable(teaches)));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.adrift.plan.study", Component.translatable(teaches)).withStyle(ChatFormatting.GRAY));
    }
}
