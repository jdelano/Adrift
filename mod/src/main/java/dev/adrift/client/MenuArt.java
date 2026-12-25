package dev.adrift.client;

import dev.adrift.Adrift;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The pack's key art (config/fml/adrift-loading.png) in place of Minecraft's spinning panorama, behind every screen
 * shown with no world loaded: the options and all their pages, the accessibility screen on the very first launch, the
 * mod list and the rest. The pack's FancyMenu layouts put the same art behind the title screen, the world and server
 * lists and the loading screens; this covers what they don't, and every menu when the mod runs without the pack.
 * Minecraft still blurs and darkens it, as it does the panorama. With a world loaded nothing changes: menus keep the
 * blurred world behind them. Hooked in by {@code mixin.client.ScreenPanoramaMixin}, as The Eternal Blade does it.
 */
public final class MenuArt {
    /** The art, scaled to 1280 x 720 and drawn smooth. */
    public static final Identifier ART = Adrift.id("textures/gui/menu_art.png");

    private MenuArt() {}

    /** Draws the art fitted to cover a {@code width} x {@code height} screen, cropped evenly on the long side. */
    public static void draw(GuiGraphicsExtractor graphics, int width, int height) {
        int w = width, h = Math.round(width * 9 / 16.0F);
        if (h < height) {
            h = height;
            w = Math.round(height * 16 / 9.0F);
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, ART, (width - w) / 2, (height - h) / 2, 0.0F, 0.0F, w, h, 256, 256, 256, 256,
                0xFFFFFFFF);
    }
}
