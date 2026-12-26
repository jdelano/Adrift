package dev.adrift.craft;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Minecraft recipes players learn (John's call: the crafting picker shows only learned recipes, and only what the
 * game needs). Which are still taught is set by {@code tools/recipes.py}, which turns off the advancements that teach
 * the rest; this makes a player who learned some of the rest before (in a world from an older Adrift) forget them, once,
 * so the picker shows the same short list in every world. A recipe made by hand at a table is learned again, as any is.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Learned {
    /** Raise this when tools/recipes.py's list shrinks, so players forget what's dropped. */
    private static final int VERSION = 1;

    private Learned() {}

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getData(ModRegistry.RECIPES_TRIMMED) >= VERSION) return;
        player.setData(ModRegistry.RECIPES_TRIMMED, VERSION);
        MinecraftServer server = player.level().getServer();
        Set<ResourceKey<Recipe<?>>> taught = new HashSet<>();
        for (AdvancementHolder advancement : server.getAdvancements().getAllAdvancements()) taught.addAll(advancement.value().rewards().recipes());
        List<RecipeHolder<?>> forget = new ArrayList<>();
        for (RecipeHolder<?> recipe : server.getRecipeManager().getRecipes()) {
            if (recipe.id().identifier().getNamespace().equals("minecraft") && !taught.contains(recipe.id())
                    && player.getRecipeBook().contains(recipe.id())) {
                forget.add(recipe);
            }
        }
        if (!forget.isEmpty()) player.resetRecipes(forget);
        Adrift.LOGGER.info("{} forgot {} Minecraft recipes Adrift doesn't teach", player.getPlainTextName(), forget.size());
    }
}
