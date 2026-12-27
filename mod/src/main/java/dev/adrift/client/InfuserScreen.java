package dev.adrift.client;

import dev.adrift.survival.InfuserMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The infuser's screen ({@link InfuserMenu}): a furnace's, its arrow the progress and its flame the carbon gauge. */
public class InfuserScreen extends AbstractContainerScreen<InfuserMenu> {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final Identifier GAUGE = Identifier.withDefaultNamespace("container/furnace/lit_progress");
    private static final Identifier ARROW = Identifier.withDefaultNamespace("container/furnace/burn_progress");

    public InfuserScreen(InfuserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        float carbon = menu.carbon();
        if (carbon > 0) {
            int height = Mth.ceil(carbon * 13.0F) + 1;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GAUGE, 14, 14, 0, 14 - height, x + 56, y + 36 + 14 - height, 14, height);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW, 24, 16, 0, 0, x + 79, y + 34, Mth.ceil(menu.progress() * 24.0F), 16);
    }
}
