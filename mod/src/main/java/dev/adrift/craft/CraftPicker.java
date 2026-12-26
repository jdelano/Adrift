package dev.adrift.craft;

import dev.adrift.raft.RaftEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The crafting picker (John's call: players pick what to make until they've learned the recipes). The screen
 * ({@code client/CraftPickerScreen}) lists the crafting recipes in the player's recipe book, which Minecraft unlocks as
 * their ingredients are picked up; picking one and pressing Craft sends {@link dev.adrift.raft.RaftNet.Craft}, and the
 * server crafts it here, straight from the inventory.
 *
 * <p>It crafts as a crafting table does when its result is taken, without a table's menu (mods such as FastWorkbench
 * change how a table's menu works out its result): the ingredients are chosen as the recipe book chooses them, the
 * recipe is matched and assembled, and leftovers (a milk bucket's bucket), statistics, advancements and NeoForge's
 * crafting event all happen as at a table. A recipe that won't fit the inventory's 2×2 grid needs a crafting table
 * within {@link #TABLE_REACH} blocks, ashore or on the raft, as in Minecraft.
 */
public final class CraftPicker {
    /** How near a crafting table must be for a recipe bigger than 2×2. */
    public static final int TABLE_REACH = 4;
    /** Most crafts at once (shift-clicking Craft). */
    public static final int MOST = 64;

    private CraftPicker() {}

    /** Whether a recipe fits the inventory's 2×2 grid. */
    public static boolean fitsInventory(RecipeDisplay display) {
        if (display instanceof ShapedCraftingRecipeDisplay shaped) return shaped.width() <= 2 && shaped.height() <= 2;
        if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
            return shapeless.ingredients().stream().filter(slot -> !(slot instanceof SlotDisplay.Empty)).count() <= 4;
        }
        return false;
    }

    /** Whether the picker can make a recipe of this kind at all: Minecraft's ordinary crafting recipes. */
    public static boolean isCrafting(RecipeDisplay display) {
        return display instanceof ShapedCraftingRecipeDisplay || display instanceof ShapelessCraftingRecipeDisplay;
    }

    /** Whether a crafting table is within reach of the player: in the world, or on a raft near them. */
    public static boolean tableNear(Player player) {
        Vec3 eye = player.getEyePosition();
        BlockPos at = BlockPos.containing(eye);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-TABLE_REACH, -TABLE_REACH, -TABLE_REACH), at.offset(TABLE_REACH, TABLE_REACH, TABLE_REACH))) {
            if (player.level().getBlockState(pos).is(Blocks.CRAFTING_TABLE)) return true;
        }
        for (RaftEntity ship : player.level().getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(32))) {
            Vec3 local = ship.worldToLocal(eye);
            int x = Mth.floor(local.x + 0.5), y = Mth.floor(local.y), z = Mth.floor(local.z + 0.5);
            for (int dx = -TABLE_REACH; dx <= TABLE_REACH; dx++) {
                for (int dy = -TABLE_REACH; dy <= TABLE_REACH; dy++) {
                    for (int dz = -TABLE_REACH; dz <= TABLE_REACH; dz++) {
                        if (ship.blockAt(new BlockPos(x + dx, y + dy, z + dz)).is(Blocks.CRAFTING_TABLE)) return true;
                    }
                }
            }
        }
        return false;
    }

    /** Crafts a recipe of the player's recipe book once, or (many) as often as they can up to {@link #MOST}; how often it did. */
    public static int craft(ServerPlayer player, RecipeDisplayId id, boolean many) {
        if (player.isSpectator() || player.containerMenu != player.inventoryMenu) return 0;
        RecipeManager.ServerDisplayInfo info = player.level().getServer().getRecipeManager().getRecipeFromDisplay(id);
        if (info == null) return 0;
        RecipeDisplay display = info.display().display();
        if (!(info.parent().value() instanceof CraftingRecipe) || !isCrafting(display) || !player.getRecipeBook().contains(info.parent().id())
                || info.parent().value().placementInfo().isImpossibleToPlace()) {
            return 0;
        }
        if (!fitsInventory(display) && !tableNear(player)) return 0;
        @SuppressWarnings("unchecked")
        RecipeHolder<CraftingRecipe> recipe = (RecipeHolder<CraftingRecipe>) info.parent();
        int made = 0;
        for (int i = 0; i < (many ? MOST : 1); i++) {
            if (!craftOnce(player, recipe, display, made > 0)) break;
            made++;
        }
        player.inventoryMenu.broadcastChanges();
        return made;
    }

    /**
     * Crafts once, as taking a crafting table's result does: the ingredients are chosen from the inventory as the recipe
     * book chooses them (undamaged, unenchanted, unnamed), laid out in a grid, matched, and taken; the result and any
     * leftovers go to the inventory (or at the player's feet), and the crafting is counted (statistics, advancements,
     * NeoForge's crafting event). Whether it crafted. With {@code needRoom}, it won't craft if the result has no room.
     */
    private static boolean craftOnce(ServerPlayer player, RecipeHolder<CraftingRecipe> holder, RecipeDisplay display, boolean needRoom) {
        CraftingRecipe recipe = holder.value();
        Inventory inventory = player.getInventory();
        StackedItemContents contents = new StackedItemContents();
        inventory.fillStackedContents(contents);
        List<Holder<Item>> chosen = new ArrayList<>();
        if (!contents.canCraft(recipe, chosen::add) || chosen.size() != recipe.placementInfo().ingredients().size()) return false;
        if (needRoom && inventory.getFreeSlot() < 0 && inventory.getSlotWithRemainingSpace(recipe.assemble(previewInput(holder, display, chosen))) < 0) {
            return false;
        }
        // Take one of each chosen item, and lay them out as the recipe wants them.
        List<ItemStack> taken = new ArrayList<>();
        for (Holder<Item> item : chosen) {
            int slot = inventory.findSlotMatchingCraftingIngredient(item, ItemStack.EMPTY);
            if (slot < 0) {
                giveBack(player, taken);
                return false;
            }
            taken.add(inventory.removeItem(slot, 1));
        }
        CraftingInput input = layOut(holder, display, taken);
        if (!recipe.matches(input, player.level())) {
            giveBack(player, taken);
            return false;
        }
        ItemStack result = recipe.assemble(input);
        CommonHooks.setCraftingPlayer(player);
        NonNullList<ItemStack> leftovers = recipe.getRemainingItems(input);
        CommonHooks.setCraftingPlayer(null);
        if (!result.isEmpty()) {
            result.onCraftedBy(player, result.getCount());
            EventHooks.firePlayerCraftingEvent(player, result, new SimpleContainer(input.items().toArray(ItemStack[]::new)));
        }
        player.triggerRecipeCrafted(holder, input.items());
        if (!recipe.isSpecial()) player.awardRecipes(Collections.singleton(holder));
        giveBack(player, List.of(result));
        giveBack(player, leftovers);
        return true;
    }

    /** The grid the recipe's ingredients go in: its own shape for a shaped recipe, else three across. */
    private static CraftingInput layOut(RecipeHolder<CraftingRecipe> holder, RecipeDisplay display, List<ItemStack> items) {
        IntList slots = holder.value().placementInfo().slotsToIngredientIndex();
        int width, height;
        if (display instanceof ShapedCraftingRecipeDisplay shaped && shaped.width() * shaped.height() == slots.size()) {
            width = shaped.width();
            height = shaped.height();
        } else {
            width = Math.min(3, slots.size());
            height = (slots.size() + 2) / 3;
        }
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < width * height; i++) {
            int index = i < slots.size() ? slots.getInt(i) : -1;
            grid.add(index >= 0 && index < items.size() ? items.get(index) : ItemStack.EMPTY);
        }
        return CraftingInput.of(width, height, grid);
    }

    private static CraftingInput previewInput(RecipeHolder<CraftingRecipe> holder, RecipeDisplay display, List<Holder<Item>> chosen) {
        return layOut(holder, display, chosen.stream().map(item -> new ItemStack(item)).toList());
    }

    private static void giveBack(ServerPlayer player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack, false);
        }
    }
}
