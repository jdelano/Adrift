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
 *
 * <p>Recipes taught along the way (John's call: as they're needed), whose advancements have the criterion
 * {@code adrift_stage} (see tools/recipes.py), are forgotten too, with their teaching undone, so each is taught again
 * when the player reaches its stage (has what it takes: logs, raw iron, and so on). A player who has already is taught it
 * again at their next pickup.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Learned {
    /** Raise this when tools/recipes.py's lists shrink, or its stages change, so players forget what's dropped. */
    private static final int VERSION = 3;
    /** The criterion of an advancement teaching a recipe along the way. */
    public static final String STAGE = "adrift_stage";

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
        for (AdvancementHolder teaches : server.getAdvancements().getAllAdvancements()) {
            if (!teaches.value().criteria().containsKey(STAGE)) continue;
            boolean known = false;
            for (var id : teaches.value().rewards().recipes()) {
                var recipe = server.getRecipeManager().byKey(id);
                if (recipe.isPresent() && player.getRecipeBook().contains(id)) {
                    forget.add(recipe.get());
                    known = true;
                }
            }
            if (!known) continue;
            // Its teaching undone too, so it's taught again when the player has what it now needs.
            var progress = player.getAdvancements().getOrStartProgress(teaches);
            for (String criterion : progress.getCompletedCriteria()) player.getAdvancements().revoke(teaches, criterion);
        }
        if (!forget.isEmpty()) player.resetRecipes(forget);
        Adrift.LOGGER.info("{} forgot {} recipes Adrift doesn't teach yet", player.getPlainTextName(), forget.size());
    }
}
