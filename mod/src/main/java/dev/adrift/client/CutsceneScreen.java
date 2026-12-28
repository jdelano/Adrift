package dev.adrift.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * The epilogue's screen, over the world as the camera films it (see {@code story/Epilogue}): cinema bars top and bottom
 * that slide in, the fades to and from black, and the captions in the lower bar ({@link EpilogueClient} keeps their
 * state, so the screen can be opened again after the game loads the scene's dimension). It doesn't pause the game, won't
 * close on Escape, and takes the keys and mouse so nothing disturbs the shot.
 */
public class CutsceneScreen extends Screen {
    public CutsceneScreen() {
        super(Component.empty());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        long now = Util.getMillis();
        int bar = (int) (height / 9.0F * Mth.clamp((now - EpilogueClient.since) / 900.0F, 0, 1));
        graphics.fill(0, 0, width, bar, 0xFF000000);
        graphics.fill(0, height - bar, width, height, 0xFF000000);
        if (now < EpilogueClient.titleEnd && !EpilogueClient.title.isEmpty()) {
            float in = Mth.clamp((now - EpilogueClient.titleStart) / 1500.0F, 0, 1), out = Mth.clamp((EpilogueClient.titleEnd - now) / 1500.0F, 0, 1);
            int alpha = (int) (Math.min(in, out) * 255);
            if (alpha > 8) {
                Component big = Component.translatable(EpilogueClient.title), small = Component.translatable(EpilogueClient.subtitle);
                graphics.pose().pushMatrix();
                graphics.pose().translate(width / 2.0F, height / 2.0F - 22);
                graphics.pose().scale(4.0F, 4.0F);
                graphics.text(font, big, -font.width(big) / 2, -4, alpha << 24 | 0xFFFFFF, true);
                graphics.pose().popMatrix();
                graphics.pose().pushMatrix();
                graphics.pose().translate(width / 2.0F, height / 2.0F + 16);
                graphics.pose().scale(1.6F, 1.6F);
                graphics.text(font, small, -font.width(small) / 2, -4, alpha << 24 | 0xF0E8D8, true);
                graphics.pose().popMatrix();
            }
        }
        int fade = (int) (Mth.clamp(EpilogueClient.fadeNow(), 0, 1) * 255);
        if (fade > 0) graphics.fill(0, 0, width, height, fade << 24);
        String caption = EpilogueClient.caption;
        if (now < EpilogueClient.captionEnd && !caption.isEmpty()) {
            float in = Mth.clamp((now - EpilogueClient.captionStart) / 700.0F, 0, 1), out = Mth.clamp((EpilogueClient.captionEnd - now) / 700.0F, 0, 1);
            int alpha = (int) (Math.min(in, out) * 255);
            if (alpha > 8) {
                var lines = font.split(Component.literal(caption), Math.min(width - 40, 360));
                int y = height - bar / 2 - lines.size() * 5;
                for (var line : lines) {
                    graphics.text(font, line, (width - font.width(line)) / 2, y, alpha << 24 | 0xF0E8D8, false);
                    y += 10;
                }
            }
        }
    }
}
