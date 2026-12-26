package dev.adrift.client;

import dev.adrift.craft.CraftPicker;
import dev.adrift.raft.RaftNet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The crafting picker's screen (see {@link CraftPicker}): what the player can make, as icons, from the crafting recipes in
 * their recipe book; the one picked, with what it needs (have / need), where each ingredient goes in a crafting grid
 * (so the recipe can be learned), and a Craft button (shift-click for as many as can be made).
 */
public class CraftPickerScreen extends Screen {
    private static final int WIDTH = 320, HEIGHT = 210;
    private static final int COLUMNS = 10, ROWS = 9, CELL = 18;
    private static final int TEXT = 0xFF404040, GREEN = 0xFF1E7A1E, RED = 0xFFB02020, GOLD = 0xFF9A6400, DIM = 0xFF6A6A6A;

    /** A recipe the picker shows. */
    private static final class Entry {
        final RecipeDisplayEntry recipe;
        final ItemStack result;
        final boolean fits;
        final String name;
        /** Whether the inventory holds its ingredients. */
        boolean have;

        Entry(RecipeDisplayEntry recipe, ItemStack result) {
            this.recipe = recipe;
            this.result = result;
            this.fits = CraftPicker.fitsInventory(recipe.display());
            this.name = result.getHoverName().getString().toLowerCase(Locale.ROOT);
        }
    }

    /** One kind of ingredient of the picked recipe: what will do, and how many it needs. */
    private record Need(List<ItemStack> choices, int count) {}

    private final List<Entry> all = new ArrayList<>();
    private List<Entry> shown = List.of();
    private Entry selected;
    /** The picked recipe's grid, 3 by 3, each cell's choices (empty for an empty cell). */
    private final List<List<ItemStack>> grid = new ArrayList<>();
    private final List<Need> needs = new ArrayList<>();
    private int scroll;
    private boolean onlyMakeable;
    private boolean tableNear;
    private int ticks;
    private EditBox search;
    private Button filter;
    private Button craft;
    private int left, top;

    public CraftPickerScreen() {
        super(Component.translatable("gui.adrift.craft.title"));
    }

    /** Opens the picker, closing the inventory first (its 2×2 grid goes back into it, ready to be crafted from). */
    public static void open() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.screen != null) mc.player.closeContainer();
        mc.setScreen(new CraftPickerScreen());
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        if (all.isEmpty()) collect();
        String query = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 8, top + 20, 120, 14, Component.translatable("gui.adrift.craft.search"));
        search.setHint(Component.translatable("gui.adrift.craft.search"));
        search.setValue(query);
        search.setResponder(text -> refilter());
        addRenderableWidget(search);
        filter = addRenderableWidget(Button.builder(filterLabel(), button -> {
            onlyMakeable = !onlyMakeable;
            button.setMessage(filterLabel());
            refilter();
        }).bounds(left + 132, top + 19, 58, 16).build());
        craft = addRenderableWidget(Button.builder(Component.translatable("gui.adrift.craft.craft"), button -> craftSelected())
                .bounds(left + 196, top + 186, 116, 18).tooltip(Tooltip.create(Component.translatable("gui.adrift.craft.craft_many"))).build());
        update();
    }

    private Component filterLabel() {
        return Component.translatable(onlyMakeable ? "gui.adrift.craft.makeable" : "gui.adrift.craft.all");
    }

    /** The crafting recipes in the player's recipe book, as Minecraft's recipe book groups them. */
    private void collect() {
        ContextMap context = SlotDisplayContext.fromLevel(minecraft.level);
        Set<RecipeDisplayId> seen = new HashSet<>();
        for (RecipeCollection collection : minecraft.player.getRecipeBook().getCollections()) {
            for (RecipeDisplayEntry recipe : collection.getRecipes()) {
                if (!CraftPicker.isCrafting(recipe.display()) || !seen.add(recipe.id())) continue;
                ItemStack result = recipe.display().result().resolveForFirstStack(context);
                if (!result.isEmpty()) all.add(new Entry(recipe, result));
            }
        }
    }

    /** Checks again what the inventory can make, and whether a crafting table is near. */
    private void update() {
        StackedItemContents contents = new StackedItemContents();
        minecraft.player.getInventory().fillStackedContents(contents);
        tableNear = CraftPicker.tableNear(minecraft.player);
        for (Entry entry : all) entry.have = entry.recipe.canCraft(contents);
        refilter();
    }

    private boolean ready(Entry entry) {
        return entry.have && (entry.fits || tableNear);
    }

    private void refilter() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        shown = all.stream().filter(entry -> (!onlyMakeable || ready(entry)) && (query.isEmpty() || entry.name.contains(query))).toList();
        scroll = Mth.clamp(scroll, 0, maxScroll());
        if (craft != null) craft.active = selected != null && ready(selected);
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    private void select(Entry entry) {
        selected = entry;
        grid.clear();
        needs.clear();
        ContextMap context = SlotDisplayContext.fromLevel(minecraft.level);
        for (int i = 0; i < 9; i++) grid.add(List.of());
        RecipeDisplay display = entry.recipe.display();
        List<SlotDisplay> ingredients = List.of();
        if (display instanceof ShapedCraftingRecipeDisplay shaped) {
            ingredients = shaped.ingredients();
            for (int row = 0; row < shaped.height(); row++) {
                for (int col = 0; col < shaped.width(); col++) {
                    grid.set(row * 3 + col, shaped.ingredients().get(row * shaped.width() + col).resolveForStacks(context));
                }
            }
        } else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
            ingredients = shapeless.ingredients();
            int across = ingredients.size() <= 4 ? 2 : 3;
            for (int i = 0; i < ingredients.size() && i < 9; i++) {
                grid.set((i / across) * 3 + i % across, ingredients.get(i).resolveForStacks(context));
            }
        }
        Map<SlotDisplay, Integer> counts = new LinkedHashMap<>();
        for (SlotDisplay slot : ingredients) {
            if (!(slot instanceof SlotDisplay.Empty)) counts.merge(slot, 1, Integer::sum);
        }
        counts.forEach((slot, count) -> needs.add(new Need(slot.resolveForStacks(context), count)));
        if (craft != null) craft.active = ready(entry);
    }

    /** How many of an ingredient the inventory holds (any of its choices). */
    private int have(Need need) {
        int count = 0;
        for (ItemStack stack : minecraft.player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && need.choices().stream().anyMatch(choice -> ItemStack.isSameItem(choice, stack))) count += stack.getCount();
        }
        return count;
    }

    private void craftSelected() {
        if (selected != null && ready(selected)) {
            ClientPacketDistributor.sendToServer(new RaftNet.Craft(selected.recipe.id(), minecraft.hasShiftDown()));
            ticks = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        // The inventory changes when the server's crafted (and as the player picks things up): look again now and then.
        if (++ticks % 5 == 0) update();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        int index = cellAt(event.x(), event.y());
        if (index >= 0 && index < shown.size()) {
            Entry entry = shown.get(index);
            if (doubleClick && entry == selected) {
                craftSelected();
            } else {
                select(entry);
            }
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return false;
    }

    /** Which of the shown recipes is under a point, or -1. */
    private int cellAt(double x, double y) {
        int col = Mth.floor((x - (left + 8)) / CELL), row = Mth.floor((y - (top + 40)) / CELL);
        if (col < 0 || col >= COLUMNS || row < 0 || row >= ROWS) return -1;
        return (scroll + row) * COLUMNS + col;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!search.isFocused() && (CraftPickerClient.OPEN.matches(event) || minecraft.options.keyInventory.matches(event))) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // The panel, in Minecraft's container colours.
        graphics.outline(left - 1, top - 1, WIDTH + 2, HEIGHT + 2, 0xFF000000);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFFC6C6C6);
        graphics.fill(left, top, left + WIDTH, top + 1, 0xFFFFFFFF);
        graphics.fill(left, top, left + 1, top + HEIGHT, 0xFFFFFFFF);
        graphics.fill(left, top + HEIGHT - 1, left + WIDTH, top + HEIGHT, 0xFF555555);
        graphics.fill(left + WIDTH - 1, top, left + WIDTH, top + HEIGHT, 0xFF555555);
        graphics.text(font, title, left + 8, top + 7, TEXT, false);
        super.extractRenderState(graphics, mouseX, mouseY, a);
        extractList(graphics, mouseX, mouseY);
        extractPicked(graphics, mouseX, mouseY);
    }

    private void extractList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x0 = left + 8, y0 = top + 40;
        graphics.fill(x0 - 1, y0 - 1, x0 + COLUMNS * CELL + 1, y0 + ROWS * CELL + 1, 0xFF8B8B8B);
        if (shown.isEmpty()) {
            Component message = Component.translatable(all.isEmpty() ? "gui.adrift.craft.empty" : "gui.adrift.craft.none_shown");
            graphics.textWithWordWrap(font, message, x0 + 6, y0 + 8, COLUMNS * CELL - 12, 0xFFFFFFFF);
            return;
        }
        int first = scroll * COLUMNS;
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = first; i < shown.size() && i < first + COLUMNS * ROWS; i++) {
            Entry entry = shown.get(i);
            int x = x0 + (i - first) % COLUMNS * CELL, y = y0 + (i - first) / COLUMNS * CELL;
            int back = ready(entry) ? 0xFF86A872 : entry.have ? 0xFFC0A060 : 0xFF6E6E6E;
            graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, back);
            graphics.item(entry.result, x + 1, y + 1);
            if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) hovered = entry.result;
        }
        // Over the icons: what can't be made now is dimmed, and the one picked is outlined.
        graphics.nextStratum();
        for (int i = first; i < shown.size() && i < first + COLUMNS * ROWS; i++) {
            Entry entry = shown.get(i);
            int x = x0 + (i - first) % COLUMNS * CELL, y = y0 + (i - first) / COLUMNS * CELL;
            if (!entry.have) graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x88505050);
            if (entry == selected) graphics.outline(x, y, CELL, CELL, 0xFFFFFFFF);
        }
        int rows = (shown.size() + COLUMNS - 1) / COLUMNS;
        if (rows > ROWS) {
            int trackX = x0 + COLUMNS * CELL + 2, trackH = ROWS * CELL;
            int thumbH = Math.max(10, trackH * ROWS / rows);
            int thumbY = y0 + (trackH - thumbH) * scroll / Math.max(1, rows - ROWS);
            graphics.fill(trackX, y0, trackX + 4, y0 + trackH, 0xFF8B8B8B);
            graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, 0xFFEEEEEE);
        }
        if (!hovered.isEmpty()) graphics.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
    }

    private void extractPicked(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x0 = left + 196;
        if (selected == null) {
            graphics.textWithWordWrap(font, Component.translatable("gui.adrift.craft.pick"), x0, top + 44, 116, DIM, false);
            return;
        }
        graphics.item(selected.result, x0, top + 20);
        graphics.itemDecorations(font, selected.result, x0, top + 20);
        List<FormattedCharSequence> name = font.split(selected.result.getHoverName(), 94);
        for (int i = 0; i < name.size() && i < 2; i++) {
            graphics.text(font, name.get(i), x0 + 20, top + 20 + i * 9 + (name.size() == 1 ? 4 : 0), TEXT, false);
        }
        ItemStack hovered = ItemStack.EMPTY;
        // Where each ingredient goes in a crafting grid.
        int gy = top + 42;
        for (int i = 0; i < 9; i++) {
            int x = x0 + i % 3 * CELL, y = gy + i / 3 * CELL;
            graphics.fill(x, y, x + CELL, y + CELL, 0xFF8B8B8B);
            graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, selected.fits && (i % 3 == 2 || i / 3 == 2) ? 0xFFAAAAAA : 0xFF9A9A9A);
            ItemStack stack = cycle(grid.get(i));
            if (!stack.isEmpty()) {
                graphics.item(stack, x + 1, y + 1);
                if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) hovered = stack;
            }
        }
        // What it needs, and how many of each the inventory holds.
        for (int i = 0; i < needs.size() && i < 7; i++) {
            Need need = needs.get(i);
            int x = i < 3 ? x0 + 60 : x0 + (i - 3) % 2 * 58, y = i < 3 ? gy + i * CELL : gy + 56 + (i - 3) / 2 * CELL;
            ItemStack stack = cycle(need.choices());
            graphics.item(stack, x, y);
            int have = have(need);
            graphics.text(font, have + "/" + need.count(), x + 18, y + 5, have >= need.count() ? GREEN : RED, false);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) hovered = stack;
        }
        Component status = !selected.have ? Component.translatable("gui.adrift.craft.missing")
                : !selected.fits && !tableNear ? Component.translatable("gui.adrift.craft.needs_table")
                : Component.translatable("gui.adrift.craft.ready");
        int color = !selected.have ? RED : !selected.fits && !tableNear ? GOLD : GREEN;
        graphics.textWithWordWrap(font, status, x0, top + 140, 116, color, false);
        graphics.textWithWordWrap(font, Component.translatable(selected.fits ? "gui.adrift.craft.small" : "gui.adrift.craft.big"), x0, top + 162, 116, DIM, false);
        if (!hovered.isEmpty()) graphics.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
    }

    /** One of an ingredient's choices, a new one each second, as the recipe book shows them. */
    private ItemStack cycle(List<ItemStack> choices) {
        if (choices.isEmpty()) return ItemStack.EMPTY;
        return choices.get((int) (System.currentTimeMillis() / 1000 % choices.size()));
    }

    // ---------------------------------------------------------------- for the in-game test

    /** Picks the shown recipe for an item, if it's shown; whether it was. */
    public boolean pick(net.minecraft.world.item.Item item) {
        for (Entry entry : all) {
            if (entry.result.is(item)) {
                select(entry);
                return true;
            }
        }
        return false;
    }

    /** Presses Craft (shift-clicked, for many). */
    public void pressCraft(boolean many) {
        if (selected != null && ready(selected)) ClientPacketDistributor.sendToServer(new RaftNet.Craft(selected.recipe.id(), many));
    }

    /** Sends Craft for the picked recipe whatever the screen thinks, to see the server refuse what it should. */
    public void forceCraft() {
        if (selected != null) ClientPacketDistributor.sendToServer(new RaftNet.Craft(selected.recipe.id(), false));
    }

    /** What the picker says of the picked recipe, and how many recipes it shows. */
    public String describe() {
        if (selected == null) return all.size() + " recipes, none picked";
        return all.size() + " recipes; picked " + selected.result.getHoverName().getString() + ": have " + selected.have + ", fits the 2x2 grid "
                + selected.fits + ", table near " + tableNear + ", craft button " + (craft != null && craft.active);
    }
}
