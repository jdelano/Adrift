package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.story.DirectionFinderBlockEntity;
import dev.adrift.story.DirectionFinderMenu;
import dev.adrift.story.Radar;
import dev.adrift.world.Lighthouses;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The direction finder's screen ({@link DirectionFinderMenu}; John's call: a radar-like screen, the islands round the
 * raft as blips all the way round, each with how far it is in blocks, the one with the tuned beacon glowing brighter
 * and closing on the middle as the raft nears it, and it's for the player to work out which way to steer). On the left
 * the switch, the brine cell, four dials for the frequency, the radar's range and what it picks up; on the right the
 * radar: round the raft, turned so straight up is the way the raft points (north marked on the rim), a sweep going
 * round, rings for a quarter, a half, three quarters and all of its range, and a blip for each island, marked with its
 * distance; the tuned station's brighter and pulsing, or, past the range, pinned to the rim. Its background is drawn by
 * tools/textures.py.
 */
public class DirectionFinderScreen extends AbstractContainerScreen<DirectionFinderMenu> {
    private static final Identifier BACKGROUND = Adrift.id("textures/gui/direction_finder.png");
    /** The dials' left edge and spacing, and their windows' top; the radar's middle and radius. */
    public static final int DIAL_X = 8, DIAL_STEP = 18, DIAL_Y = 52, RADAR_X = 186, RADAR_Y = 70, RADIUS = 58;
    /** The radar's ranges, in blocks, and which it's on (kept between openings). */
    public static final int[] RANGES = {250, 500, 1000, 2000};
    public static int range = 2;
    private static final int TEXT = 0xFF9EE8A0, DIM = 0xFF4E8A55, BLIP = 0xFF6FC078, BRIGHT = 0xFFE8FFE0;
    private Button power, zoom;

    public DirectionFinderScreen(DirectionFinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 252, DirectionFinderMenu.INVENTORY_Y + 82);
        inventoryLabelY = DirectionFinderMenu.INVENTORY_Y - 11;
        RadarClient.clear();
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
                .bounds(leftPos + 8, topPos + 18, 26, 14).build());
        zoom = addRenderableWidget(Button.builder(rangeLabel(), button -> {
            range = (range + 1) % RANGES.length;
            button.setMessage(rangeLabel());
        }).bounds(leftPos + 8, topPos + 85, 72, 14).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private Component switchLabel() {
        return Component.translatable(menu.on() ? "gui.adrift.direction_finder.on" : "gui.adrift.direction_finder.off");
    }

    private static Component rangeLabel() {
        return Component.translatable("gui.adrift.direction_finder.range", RANGES[range]);
    }

    /** Whether it's seeing: switched on, with a charged cell and its aerials. */
    private boolean seeing() {
        var status = menu.status();
        return status == DirectionFinderBlockEntity.Status.STATIC || status == DirectionFinderBlockEntity.Status.TUNED;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        if (power != null) power.setMessage(switchLabel());
        if (zoom != null) zoom.setMessage(rangeLabel());
        int cx = leftPos + RADAR_X, cy = topPos + RADAR_Y;
        if (!seeing() || minecraft == null) return;
        RadarClient.View view = RadarClient.view(minecraft, a);
        double time = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        // The sweep, a turn every four seconds, with a fading trail.
        double sweep = (time / 4.0 % 1.0) * Math.PI * 2;
        for (int k = 0; k < 6; k++) {
            int alpha = 0x70 - k * 0x12;
            line(graphics, cx, cy, sweep - k * 0.05, 1, RADIUS - 1, alpha << 24 | 0x6FC078);
        }
        if (view == null) return;
        // North, on the rim (with the raft's heading up).
        double north = Math.toRadians(-view.heading());
        int nx = cx + (int) Math.round(Math.sin(north) * (RADIUS - 6)), ny = cy - (int) Math.round(Math.cos(north) * (RADIUS - 6));
        small(graphics, "N", nx - 2, ny - 3, 0xFFE04030, 1.0F);
        // The rings' distances, up the right of the ahead line.
        int scale = RANGES[range];
        for (int ring = 1; ring <= 4; ring++) {
            small(graphics, String.valueOf(scale * ring / 4), cx + 2, cy - RADIUS * ring / 4 + 1, DIM, 0.6F);
        }
        // The storms first, under the islands: a patch shaded over the scope for each, blue for rain, red for a hurricane
        // (its calm eye marked), grey for another.
        List<RadarClient.Seen> seen = new ArrayList<>(RadarClient.seen(view));
        // Labels drawn (where, how big), so none covers another; the storms' names are drawn last, over the islands.
        List<int[]> labels = new ArrayList<>();
        List<Runnable> names = new ArrayList<>();
        for (RadarClient.Seen storm : seen) {
            if (storm.blip().kind() < Radar.STORM) continue;
            int kind = storm.blip().kind() - Radar.STORM;
            double r = storm.distance() / scale * (RADIUS - 3);
            int sx = cx + (int) Math.round(Math.sin(storm.angle()) * r), sy = cy - (int) Math.round(Math.cos(storm.angle()) * r);
            int sr = (int) Math.round(storm.blip().station() / (double) scale * (RADIUS - 3));
            int colour = kind == dev.adrift.raft.Weather.HURRICANE ? 0x80E05848 : kind == dev.adrift.raft.Weather.RAIN ? 0x706A9FE8 : 0x60C0C0B0;
            for (int dy = -sr; dy <= sr; dy++) {
                for (int dx = -sr + Math.floorMod(dy, 2); dx <= sr; dx += 2) {
                    int px = sx + dx, py = sy + dy;
                    if (dx * dx + dy * dy > sr * sr || (px - cx) * (px - cx) + (py - cy) * (py - cy) > (RADIUS - 2) * (RADIUS - 2)) continue;
                    graphics.fill(px, py, px + 1, py + 1, colour);
                }
            }
            // Its edge, as far as it's on the scope; and in its middle, its eye (a hurricane's) and what it is.
            int edge = colour | 0xB0000000, points = Math.max(32, (int) (sr * 2 * Math.PI));
            for (int k = 0; k < points; k++) {
                double t = k / (double) points * Math.PI * 2;
                int px = sx + (int) Math.round(Math.sin(t) * sr), py = sy - (int) Math.round(Math.cos(t) * sr);
                if ((px - cx) * (px - cx) + (py - cy) * (py - cy) <= (RADIUS - 2) * (RADIUS - 2)) graphics.fill(px, py, px + 1, py + 1, edge);
            }
            if ((sx - cx) * (sx - cx) + (sy - cy) * (sy - cy) < (RADIUS - 12) * (RADIUS - 12)) {
                if (kind == dev.adrift.raft.Weather.HURRICANE) ring(graphics, sx, sy, Math.max(2, sr / 12), 0xC0F0F0F0);
                String name = net.minecraft.client.resources.language.I18n.get("gui.adrift.direction_finder.storm." + kind);
                int width = (int) Math.ceil(font.width(name) * 0.6F), tx = sx - width / 2, ty = sy + Math.max(3, sr / 12) + 2, tint = colour | 0xFF000000;
                labels.add(new int[] {tx, ty, width, 6});
                names.add(() -> small(graphics, name, tx, ty, tint, 0.6F, true));
            }
        }
        seen.removeIf(blip -> blip.blip().kind() >= Radar.STORM);
        // The blips, the tuned station's last (on top): each at its distance and bearing, marked with how far it is.
        seen.sort((x, y) -> Boolean.compare(x.tuned(), y.tuned()));
        for (RadarClient.Seen blip : seen) {
            boolean beyond = blip.distance() > scale;
            if (beyond && !blip.tuned()) continue;
            double r = Math.min(1, blip.distance() / scale) * (RADIUS - 3);
            int bx = cx + (int) Math.round(Math.sin(blip.angle()) * r), by = cy - (int) Math.round(Math.cos(blip.angle()) * r);
            // Brightest just after the sweep has passed it.
            double since = ((sweep - blip.angle()) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2) / (Math.PI * 2);
            int glow = (int) (0x48 + 0x90 * (1 - since));
            int size = blip.blip().kind() == Radar.ISLAND ? 1 : 2;
            if (blip.tuned()) {
                // The station it's tuned to: bright, pulsing, ringed; past the range, a marker on the rim pointing out.
                int pulse = (int) (0xA0 + 0x5F * (0.5 + 0.5 * Math.sin(time * 6)));
                if (beyond) {
                    for (int t = 0; t < 4; t++) line(graphics, cx, cy, blip.angle(), RADIUS - 6 + t, RADIUS - 5 + t, pulse << 24 | 0xE8FFE0);
                    for (int w = -2; w <= 2; w++) line(graphics, cx, cy, blip.angle() + w * 0.025, RADIUS - 6, RADIUS - 4, pulse << 24 | 0xE8FFE0);
                } else {
                    // A ping spreading out from it every second, a ring round it, and a bright core, outlined.
                    double ping = time % 1.0;
                    ring(graphics, bx, by, 4 + (int) Math.round(ping * 9), (int) (0xE0 * (1 - ping)) << 24 | 0xB4F5B8);
                    ring(graphics, bx, by, 4, 0xC0 << 24 | 0xB4F5B8);
                    graphics.fill(bx - 3, by - 3, bx + 4, by + 4, 0xFF0E1A12);
                    graphics.fill(bx - 2, by - 2, bx + 3, by + 3, pulse << 24 | 0xFFFFF0);
                }
            } else {
                graphics.fill(bx - size, by - size, bx + size + 1, by + size + 1, glow << 24 | (BLIP & 0xFFFFFF));
            }
            // Its distance beside it, unless that would cover another's.
            String label = String.valueOf(Math.round(blip.distance() / 10) * 10);
            float textScale = blip.tuned() ? 1.0F : 0.6F;
            int lw = (int) Math.ceil(font.width(label) * textScale), lh = (int) Math.ceil(9 * textScale);
            int lx = bx + (blip.tuned() ? 7 : 4), ly = by - lh / 2;
            if (lx + lw > cx + RADIUS + 4) lx = bx - (blip.tuned() ? 7 : 4) - lw;
            boolean clear = true;
            for (int[] other : labels) {
                if (lx < other[0] + other[2] && lx + lw > other[0] && ly < other[1] + other[3] && ly + lh > other[1]) clear = false;
            }
            if (clear || blip.tuned()) {
                labels.add(new int[] {lx, ly, lw, lh});
                small(graphics, label, lx, ly, blip.tuned() ? BRIGHT : TEXT, textScale, blip.tuned());
            }
        }
        names.forEach(Runnable::run);
        // The raft at the middle, pointing up (off a raft, a dot).
        graphics.fill(cx, cy - 2, cx + 1, cy + 3, 0xFFFFFFFF);
        if (view.aboard()) graphics.fill(cx - 1, cy - 1, cx + 2, cy, 0xFFFFFFFF);
    }

    /** A line out from the radar's middle along an angle (from straight up, clockwise), from one radius to another. */
    private static void line(GuiGraphicsExtractor graphics, int cx, int cy, double angle, int from, int to, int colour) {
        double dx = Math.sin(angle), dy = -Math.cos(angle);
        for (int r = from; r <= to; r++) {
            int x = cx + (int) Math.round(dx * r), y = cy + (int) Math.round(dy * r);
            graphics.fill(x, y, x + 1, y + 1, colour);
        }
    }

    private static void ring(GuiGraphicsExtractor graphics, int x, int y, int radius, int colour) {
        for (int k = 0; k < 32; k++) {
            double t = k / 32.0 * Math.PI * 2;
            int px = x + (int) Math.round(Math.sin(t) * radius), py = y - (int) Math.round(Math.cos(t) * radius);
            graphics.fill(px, py, px + 1, py + 1, colour);
        }
    }

    private void small(GuiGraphicsExtractor graphics, String text, int x, int y, int colour, float scale) {
        small(graphics, text, x, y, colour, scale, false);
    }

    private void small(GuiGraphicsExtractor graphics, String text, int x, int y, int colour, float scale, boolean shadow) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, colour, shadow);
        graphics.pose().popMatrix();
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        // The frequency's figures, in their dials' windows.
        String figures = String.format("%04d", menu.frequency());
        for (int i = 0; i < 4; i++) {
            graphics.text(font, figures.substring(i, i + 1), DIAL_X + i * DIAL_STEP + 3, DIAL_Y + 4, menu.on() ? TEXT : DIM, false);
        }
        // The cell's charge, beside its slot.
        int charge = menu.charge();
        graphics.text(font, charge < 0 ? "-" : charge + "%", 62, 22, 0xFF404040, false);
        // What it picks up.
        Component first, second = null;
        switch (menu.status()) {
            case OFF -> first = Component.translatable("gui.adrift.direction_finder.status_off");
            case NO_POWER -> {
                first = Component.translatable("gui.adrift.direction_finder.no_power");
                second = Component.translatable("gui.adrift.direction_finder.no_power_more");
            }
            case AERIALS -> {
                first = Component.translatable("gui.adrift.direction_finder.aerials", menu.aerials(), DirectionFinderBlockEntity.AERIALS);
                second = Component.translatable("gui.adrift.direction_finder.aerials_more");
            }
            case STATIC -> {
                first = Component.translatable("gui.adrift.direction_finder.static", figures);
                second = Component.translatable("gui.adrift.direction_finder.static_more");
            }
            default -> {
                String name = Lighthouses.stationName(menu.station()).replaceFirst("^the ", "");
                first = Component.translatable("gui.adrift.direction_finder.tuned", Character.toUpperCase(name.charAt(0)) + name.substring(1));
                double distance = -1;
                if (minecraft != null) {
                    RadarClient.View view = RadarClient.view(minecraft, 1.0F);
                    if (view != null) {
                        for (RadarClient.Seen blip : RadarClient.seen(view)) if (blip.tuned()) distance = blip.distance();
                    }
                }
                second = distance < 0 ? null : Component.translatable("gui.adrift.direction_finder.distance", Math.round(distance / 10) * 10);
            }
        }
        graphics.text(font, first, 10, 105, TEXT, false);
        if (second != null) graphics.text(font, second, 10, 115, TEXT, false);
    }
}
