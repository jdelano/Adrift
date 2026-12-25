package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import dev.adrift.survival.Survival;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The client's side of surviving: the thirst bar, a row of droplets just above the hunger bar (pushing the air bubbles
 * up, as the hunger bar does), and fresh water drawn as Minecraft draws water, in its everyday blue (the sea, being
 * Minecraft's own water, is a lighter blue: see SaltSea).
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class SurvivalClient {
    private static final Identifier FULL = Adrift.id("hud/thirst_full");
    private static final Identifier HALF = Adrift.id("hud/thirst_half");
    private static final Identifier EMPTY = Adrift.id("hud/thirst_empty");
    /** Minecraft's own water colour, where no biome tints it. */
    private static final int WATER_BLUE = 0xFF3F76E4;

    private SurvivalClient() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, Adrift.id("thirst"), SurvivalClient::drawThirst);
    }

    private static void drawThirst(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        if (!(mc.getCameraEntity() instanceof Player player)) return;
        // Where the hunger bar gives way to a mount's hearts, so does this.
        if (player.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth()) return;
        int thirst = Math.round(Survival.thirst(player));
        int right = graphics.guiWidth() / 2 + 91;
        int y = graphics.guiHeight() - mc.gui.rightHeight;
        for (int i = 0; i < 10; i++) {
            int x = right - i * 8 - 9;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY, x, y, 9, 9);
            if (i * 2 + 1 < thirst) graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FULL, x, y, 9, 9);
            else if (i * 2 + 1 == thirst) graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HALF, x, y, 9, 9);
        }
        mc.gui.rightHeight += 10;
    }

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        event.register(new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                new Material(Identifier.withDefaultNamespace("block/water_overlay")),
                FluidTintSources.constant(WATER_BLUE)), ModRegistry.FRESH_WATER, ModRegistry.FLOWING_FRESH_WATER);
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            private static final Identifier UNDERWATER = Identifier.withDefaultNamespace("textures/misc/underwater.png");

            @Override
            public Identifier getRenderOverlayTexture(Minecraft mc) {
                return UNDERWATER;
            }
        }, ModRegistry.FRESH_WATER_TYPE.get());
    }
}
