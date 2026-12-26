package dev.adrift.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.adrift.Adrift;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Opening the crafting picker: a key (R, unless rebound in Controls) and a button on the inventory screen. */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class CraftPickerClient {
    public static final KeyMapping OPEN = new KeyMapping("key.adrift.craft", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R, KeyMapping.Category.INVENTORY);
    /** Where the button sits on the inventory screen: below the crafting grid, beside the recipe book's button. */
    private static final int BUTTON_X = 126, BUTTON_Y = 61;
    private static Button button;

    private CraftPickerClient() {}

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN.consumeClick()) {
            if (mc.player != null && mc.screen == null) CraftPickerScreen.open();
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen inventory) {
            button = new IconButton(inventory.getGuiLeft() + BUTTON_X, inventory.getGuiTop() + BUTTON_Y, new ItemStack(Items.CRAFTING_TABLE),
                    Component.translatable("gui.adrift.craft.open"), pressed -> CraftPickerScreen.open());
            button.setTooltip(Tooltip.create(Component.translatable("gui.adrift.craft.open")));
            event.addListener(button);
        }
    }

    /** Keeps the button in place when the recipe book opens or closes beside the inventory, which moves it. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof InventoryScreen inventory && button != null) {
            button.setPosition(inventory.getGuiLeft() + BUTTON_X, inventory.getGuiTop() + BUTTON_Y);
        }
    }

    /** A small button showing an item. */
    private static final class IconButton extends Button {
        private final ItemStack icon;

        IconButton(int x, int y, ItemStack icon, Component message, OnPress onPress) {
            super(x, y, 20, 18, message, onPress, DEFAULT_NARRATION);
            this.icon = icon;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            extractDefaultSprite(graphics);
            graphics.item(icon, getX() + 2, getY() + 1);
        }
    }
}
