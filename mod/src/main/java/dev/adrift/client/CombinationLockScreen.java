package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.story.CombinationLockMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The combination lock's screen ({@link CombinationLockMenu}): three brass dials, each turned up or down a figure, and
 * the handle, tried. Its background is drawn by tools/textures.py.
 */
public class CombinationLockScreen extends AbstractContainerScreen<CombinationLockMenu> {
    private static final Identifier BACKGROUND = Adrift.id("textures/gui/combination_lock.png");
    /** The dials' left edge and spacing, and their windows' top. */
    public static final int DIAL_X = 30, DIAL_STEP = 24, DIAL_Y = 34;

    public CombinationLockScreen(CombinationLockMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 84);
    }

    @Override
    public void init() {
        super.init();
        for (int i = 0; i < 3; i++) {
            int id = i;
            addRenderableWidget(Button.builder(Component.literal("+"), button -> press(id))
                    .bounds(leftPos + DIAL_X + i * DIAL_STEP, topPos + DIAL_Y - 15, 14, 12).build());
            addRenderableWidget(Button.builder(Component.literal("-"), button -> press(id + 3))
                    .bounds(leftPos + DIAL_X + i * DIAL_STEP, topPos + DIAL_Y + 21, 14, 12).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.adrift.combination_lock.handle"), button -> press(CombinationLockMenu.HANDLE))
                .bounds(leftPos + 112, topPos + DIAL_Y + 1, 54, 16).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
        for (int i = 0; i < 3; i++) {
            String figure = String.valueOf(menu.dial(i));
            graphics.text(font, figure, DIAL_X + i * DIAL_STEP + 7 - font.width(figure) / 2, DIAL_Y + 5, 0xFF3A2A10, false);
        }
    }
}
