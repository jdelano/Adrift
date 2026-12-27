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

    /**
     * Sleepers in hammocks lie in them: with no bed under them (a raft's hammock is in the hold), Minecraft would lay a
     * sleeper along their body's turn, wherever their sleeping place is; so each client keeps a hammock sleeper on its
     * sling's middle, following the raft, turned the hammock's way, the raft's turn included (see survival/Hammock).
     */
    /** What the diving mask does, in its tooltip. */
    @SubscribeEvent
    public static void onTooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
        if (event.getItemStack().is(ModRegistry.REINFORCED_RAFT_PLANK_ITEM.get())) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("item.adrift.reinforced_raft_plank.how").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (event.getItemStack().is(ModRegistry.DIVING_MASK.get())) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("item.adrift.diving_mask.how").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (Player player : mc.level.players()) {
            if (!player.isSleeping()) continue;
            Lying lying = lying(mc, player);
            if (lying == null) continue;
            // As Minecraft turns a sleeper in a bed facing that way (LivingEntityRenderer: south 90, west 0, north 270).
            player.yBodyRot = player.yBodyRotO = 90 - lying.facing();
            player.setPos(lying.at().x, lying.at().y + dev.adrift.survival.Hammock.SLING, lying.at().z);
        }
    }

    /** Where a hammock sleeper lies (its sling's middle, at the hammock's foot of the block) and which way it runs. */
    private record Lying(net.minecraft.world.phys.Vec3 at, float facing) {}

    private static Lying lying(Minecraft mc, Player player) {
        var sleeping = player.getSleepingPos().orElse(null);
        if (sleeping != null) {
            var state = mc.level.getBlockState(sleeping);
            if (state.getBlock() instanceof dev.adrift.survival.HammockBlock) {
                var facing = state.getValue(dev.adrift.survival.HammockBlock.FACING);
                var head = dev.adrift.survival.HammockBlock.head(state, sleeping);
                return new Lying(net.minecraft.world.phys.Vec3.atBottomCenterOf(head).add(-facing.getStepX() * 0.5, 0, -facing.getStepZ() * 0.5), facing.toYRot());
            }
        }
        for (var ship : mc.level.getEntitiesOfClass(dev.adrift.raft.RaftEntity.class, player.getBoundingBox().inflate(8))) {
            var local = ship.worldToLocal(player.position());
            for (int dy = 0; dy >= -1; dy--) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        var cell = net.minecraft.core.BlockPos.containing(Math.round(local.x) + dx, Math.floor(local.y) + dy, Math.round(local.z) + dz);
                        var state = ship.blockAt(cell);
                        if (!(state.getBlock() instanceof dev.adrift.survival.HammockBlock)) continue;
                        var facing = state.getValue(dev.adrift.survival.HammockBlock.FACING);
                        var head = dev.adrift.survival.HammockBlock.head(state, cell);
                        var middle = new net.minecraft.world.phys.Vec3(head.getX() - facing.getStepX() * 0.5, head.getY(), head.getZ() - facing.getStepZ() * 0.5);
                        var from = ship.localToWorld(middle);
                        var to = ship.localToWorld(middle.add(facing.getStepX(), 0, facing.getStepZ()));
                        return new Lying(from, (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)));
                    }
                }
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, Adrift.id("thirst"), SurvivalClient::drawThirst);
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, Adrift.id("still"), SurvivalClient::drawStill);
    }

    /**
     * A still looked at, on a raft or ashore: under the crosshair, how its batch is getting on (John's call: it should be
     * clear how long it has left). A bar filling as it boils, and the seconds left; or that it's fresh, empty, or has no
     * fire under it. (Jade can't show it: it looks at the world where a raft's block appears to be, not into the hold.)
     */
    private static void drawStill(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || !(mc.getCameraEntity() instanceof net.minecraft.client.player.LocalPlayer player)) return;
        net.minecraft.world.level.block.state.BlockState state = null;
        dev.adrift.survival.StillBlockEntity still = null;
        var target = RaftInput.aim(mc, player, false);
        if (target != null) {
            state = target.ship().blockAt(target.local());
            if (target.ship().blockEntities().get(target.local()) instanceof dev.adrift.survival.StillBlockEntity be) still = be;
        } else if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            state = mc.level.getBlockState(hit.getBlockPos());
            if (mc.level.getBlockEntity(hit.getBlockPos()) instanceof dev.adrift.survival.StillBlockEntity be) still = be;
        }
        if (still == null || state == null || !state.is(ModRegistry.STILL.get())) return;
        net.minecraft.network.chat.Component line;
        float progress = -1;
        if (state.getValue(dev.adrift.survival.StillBlock.LEVEL) == 0) {
            line = net.minecraft.network.chat.Component.translatable("gui.adrift.still.empty");
        } else if (state.getValue(dev.adrift.survival.StillBlock.FRESH)) {
            line = net.minecraft.network.chat.Component.translatable("gui.adrift.still.fresh");
        } else if (still.fuel() <= 0) {
            line = net.minecraft.network.chat.Component.translatable("gui.adrift.still.cold");
        } else {
            progress = still.progress();
            line = net.minecraft.network.chat.Component.translatable("gui.adrift.still.boiling", Math.round(progress * 100), still.secondsLeft(),
                    (still.fuel() + 19) / 20);
        }
        int x = graphics.guiWidth() / 2, y = graphics.guiHeight() / 2 + 12;
        graphics.centeredText(mc.font, line, x, y, 0xFFFFFFFF);
        if (progress >= 0) {
            int width = 60, left = x - width / 2, top = y + 11;
            graphics.fill(left - 1, top - 1, left + width + 1, top + 4, 0xC0000000);
            graphics.fill(left, top, left + Math.round(width * progress), top + 3, 0xFF5BB8E8);
        }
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
