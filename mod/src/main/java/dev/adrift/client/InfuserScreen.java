package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.survival.InfuserBlock;
import dev.adrift.survival.InfuserMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * The infuser's screen ({@link InfuserMenu}; John's call: like a compressor's): what's to be infused above, what to
 * infuse it with below, and between them a bar that fills as each piece infuses, the colour of what it's infused with.
 * Over the bar, what the infuser holds. Its background is drawn by tools/textures.py.
 */
public class InfuserScreen extends AbstractContainerScreen<InfuserMenu> {
    private static final Identifier BACKGROUND = Adrift.id("textures/gui/infuser.png");
    /** The bar, inside its frame, from the screen's corner. */
    public static final int BAR_X = 60, BAR_Y = 36, BAR_W = 8, BAR_H = 14;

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
        // The bar, from the background's own fills beside the screen (carbon's at 176 across, carbon steel's at 184), as
        // the furnace draws its flame: filled from below as far as the piece has gone.
        int filled = Mth.ceil(menu.progress() * BAR_H);
        if (filled > 0) {
            float u = menu.using() == InfuserBlock.Material.STEEL ? 184 : 176;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x + BAR_X, y + BAR_Y + BAR_H - filled, u, 0, BAR_W, filled, 256, 256);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        int bx = leftPos + BAR_X, by = topPos + BAR_Y;
        if (mouseX >= bx - 1 && mouseX < bx + BAR_W + 1 && mouseY >= by - 1 && mouseY < by + BAR_H + 1) {
            java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
            if (menu.carbon() == 0 && menu.steel() == 0) {
                lines.add(Component.translatable("gui.adrift.infuser.empty").getVisualOrderText());
            } else {
                lines.add(Component.translatable("gui.adrift.infuser.carbon", menu.carbon()).getVisualOrderText());
                lines.add(Component.translatable("gui.adrift.infuser.steel", menu.steel()).getVisualOrderText());
            }
            lines.add((menu.fuel() > 0 ? Component.translatable("gui.adrift.infuser.fire", (menu.fuel() + 19) / 20)
                    : Component.translatable("gui.adrift.infuser.no_fire")).getVisualOrderText());
            graphics.setTooltipForNextFrame(lines, mouseX, mouseY);
        }
    }
}
