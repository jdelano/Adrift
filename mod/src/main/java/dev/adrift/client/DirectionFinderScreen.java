package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.story.DirectionFinderBlockEntity;
import dev.adrift.story.DirectionFinderMenu;
import dev.adrift.world.Lighthouses;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The direction finder's screen ({@link DirectionFinderMenu}): on the left its brine cell and its switch; in the middle
 * four dials, a figure of the frequency each, turned up and down; on the right a compass card whose needle points to the
 * station it's tuned to, turned to the way the player faces (straight up is straight ahead); and under them, what it
 * picks up. Its background is drawn by tools/textures.py.
 */
public class DirectionFinderScreen extends AbstractContainerScreen<DirectionFinderMenu> {
    private static final Identifier BACKGROUND = Adrift.id("textures/gui/direction_finder.png");
    /** The dials' left edge and spacing, their windows' top, and the compass card's middle and the needle's length. */
    public static final int DIAL_X = 44, DIAL_STEP = 16, DIAL_Y = 36, CARD_X = 140, CARD_Y = 44, NEEDLE = 17;
    private static final int TEXT = 0xFF9EE8A0, DIM = 0xFF4E8A55;
    private static final String[] SIGNAL = {"none", "faint", "weak", "fair", "strong", "very strong"};
    private Button power;

    public DirectionFinderScreen(DirectionFinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, DirectionFinderMenu.INVENTORY_Y + 82);
    }

    @Override
    public void init() {
        super.init();
        for (int i = 0; i < 4; i++) {
            int id = i;
            addRenderableWidget(Button.builder(Component.literal("+"), button -> press(id))
                    .bounds(leftPos + DIAL_X + i * DIAL_STEP, topPos + DIAL_Y - 14, 12, 12).build());
            addRenderableWidget(Button.builder(Component.literal("-"), button -> press(id + 4))
                    .bounds(leftPos + DIAL_X + i * DIAL_STEP, topPos + DIAL_Y + 18, 12, 12).build());
        }
        power = addRenderableWidget(Button.builder(switchLabel(), button -> press(DirectionFinderMenu.SWITCH))
                .bounds(leftPos + 8, topPos + 20, 26, 14).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private Component switchLabel() {
        return Component.translatable(menu.on() ? "gui.adrift.direction_finder.on" : "gui.adrift.direction_finder.off");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        if (power != null) power.setMessage(switchLabel());
        if (!menu.on()) return;
        // The needle: to the station, turned to the way the player faces; on static, wandering.
        double facing = minecraft != null && minecraft.player != null ? minecraft.player.getYRot() + 180 : 0;
        double angle;
        if (menu.status() == DirectionFinderBlockEntity.Status.TUNED) {
            angle = Math.toRadians(menu.bearing() - facing);
        } else {
            double t = (System.currentTimeMillis() % 100000) / 1000.0;
            angle = Math.sin(t * 1.7) * 2.1 + Math.sin(t * 4.3) * 0.6;
        }
        int cx = leftPos + CARD_X, cy = topPos + CARD_Y;
        double dx = Math.sin(angle), dy = -Math.cos(angle);
        for (int r = -6; r <= NEEDLE; r++) {
            int x = cx + (int) Math.round(dx * r), y = cy + (int) Math.round(dy * r);
            graphics.fill(x, y, x + 1, y + 1, r > 0 ? 0xFFE04030 : 0xFFDDDDDD);
        }
        graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF2A2A2A);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        // The frequency's figures, in their dials' windows.
        String figures = String.format("%04d", menu.frequency());
        for (int i = 0; i < 4; i++) {
            graphics.text(font, figures.substring(i, i + 1), DIAL_X + i * DIAL_STEP + 3, DIAL_Y + 4, menu.on() ? TEXT : DIM, false);
        }
        // The cell's charge, under its slot.
        int charge = menu.charge();
        graphics.text(font, charge < 0 ? "-" : charge + "%", 10, 60, 0xFF404040, false);
        // What it picks up.
        Component first, second = null;
        switch (menu.status()) {
            case OFF -> first = Component.translatable("gui.adrift.direction_finder.status_off");
            case NO_POWER -> first = Component.translatable("gui.adrift.direction_finder.no_power");
            case AERIALS -> {
                first = Component.translatable("gui.adrift.direction_finder.aerials", menu.aerials(), DirectionFinderBlockEntity.AERIALS);
                second = Component.translatable("gui.adrift.direction_finder.aerials_more");
            }
            case STATIC -> first = Component.translatable("gui.adrift.direction_finder.static", figures);
            default -> {
                String name = Lighthouses.stationName(menu.station());
                first = Component.translatable("gui.adrift.direction_finder.tuned", Character.toUpperCase(name.charAt(0)) + name.substring(1));
                int b = menu.bearing();
                second = Component.translatable("gui.adrift.direction_finder.bearing",
                        Lighthouses.direction((int) Math.round(Math.sin(Math.toRadians(b)) * 100), (int) Math.round(-Math.cos(Math.toRadians(b)) * 100)),
                        SIGNAL[Math.max(0, Math.min(5, menu.strength()))]);
            }
        }
        graphics.text(font, first, 10, 72, TEXT, false);
        if (second != null) graphics.text(font, second, 10, 81, TEXT, false);
    }
}
