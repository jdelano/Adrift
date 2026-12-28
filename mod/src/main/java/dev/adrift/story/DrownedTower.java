package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import dev.adrift.world.Lighthouses;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The drowned tower west of the Fifth Light (its keeper's log: "the institute's old deep-sea observatory ... its top just
 * under the surface now. On calm nights its emergency lights still glow down there, and the swell rings its warning
 * bells"): the observatory, flooded when the coast fell, built by {@code world/DrownedTowerPiece}. Its hall holds its
 * last records ({@code data/adrift/story/drowned.txt}, drafts for John: what happened, and the sealed lower lab with
 * the data), and on calm nights its bells toll for anyone near.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class DrownedTower {
    /** How far west of the Fifth Light it stands. */
    public static final int WEST = 120;
    /** Its walls' radius (outside), and the hollow inside. */
    public static final double OUTER = 5.5, INNER = 4.5;
    /** For the in-game test: built here, in place of where the world puts it. */
    public static BlockPos testAt;
    private static List<ItemStack> tablets;

    private DrownedTower() {}

    /** Where its middle stands (at height 0). */
    public static BlockPos at(long seed) {
        if (testAt != null) return testAt;
        return Lighthouses.at(seed, 4).offset(-WEST, 0, 0);
    }

    /** Whether pos is inside its walls (where the eel doesn't come: Predator). */
    public static boolean inside(long seed, BlockPos pos) {
        BlockPos at = at(seed);
        double dx = pos.getX() - at.getX(), dz = pos.getZ() - at.getZ();
        return dx * dx + dz * dz <= OUTER * OUTER;
    }

    /** What's in the chest in its hall: the records, and the observatory's stores (gold for its instruments). */
    public static List<ItemStack> hall() {
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack tablet : tablets()) items.add(tablet.copy());
        // Dr. Varga's pass, which opens the lower lab (Teodor: "She always left it there").
        items.add(new ItemStack(dev.adrift.registry.ModRegistry.OBSERVATORY_PASS.get()));
        items.add(new ItemStack(Items.GOLD_INGOT, 6));
        items.add(new ItemStack(Items.IRON_INGOT, 3));
        items.add(new ItemStack(Items.GOLDEN_APPLE));
        return items;
    }

    /** On calm nights its bells toll, every twelve seconds or so, for anyone within a hundred blocks. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (level.getGameTime() % 240 != 0 || level.isRaining()) return;
        long time = level.getOverworldClockTime() % 24000;
        if (time < 13000 || time > 23000) return;
        BlockPos at = at(level.getSeed());
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - at.getX(), dz = player.getZ() - at.getZ();
            if (dx * dx + dz * dz > 100 * 100) continue;
            // From the tower's way, a little off (or from under the water, close by).
            double distance = Math.sqrt(dx * dx + dz * dz), toward = Math.min(distance, Math.max(0, distance - 12));
            double sx = player.getX() - dx / Math.max(1, distance) * toward, sz = player.getZ() - dz / Math.max(1, distance) * toward;
            level.playSound(null, sx, player.getY() - 4, sz, SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.5F, 0.5F);
            level.playSound(null, sx, player.getY() - 4, sz, SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 0.8F, 0.6F);
        }
    }

    /** The records as books, read once: "== " begins one (its title), then "author:", and "---" pages. */
    static synchronized List<ItemStack> tablets() {
        if (tablets != null) return tablets;
        List<ItemStack> read = new ArrayList<>();
        try (InputStream in = DrownedTower.class.getResourceAsStream("/data/adrift/story/drowned.txt")) {
            if (in == null) throw new IllegalStateException("missing drowned.txt");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String title = null, author = "";
            List<String> pages = new ArrayList<>();
            StringBuilder page = null;
            for (String line = reader.readLine(); ; line = reader.readLine()) {
                if (line == null || line.startsWith("== ")) {
                    if (title != null) {
                        if (page != null) pages.add(page.toString().strip());
                        read.add(Lights.book(title, author, pages));
                    }
                    if (line == null) break;
                    title = line.substring(3).strip();
                    author = "";
                    pages = new ArrayList<>();
                    page = null;
                } else if (line.startsWith("#")) {
                    continue;
                } else if (line.startsWith("author:")) {
                    author = line.substring(7).strip();
                } else if (line.equals("---")) {
                    if (page != null) pages.add(page.toString().strip());
                    page = new StringBuilder();
                } else if (page != null) {
                    page.append(line).append('\n');
                }
            }
        } catch (Exception e) {
            Adrift.LOGGER.error("Couldn't read the drowned tower's tablets", e);
        }
        tablets = read;
        return tablets;
    }
}
