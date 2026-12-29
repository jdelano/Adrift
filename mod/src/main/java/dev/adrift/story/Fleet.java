package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.world.Current;
import dev.adrift.world.Lighthouses;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The four boats of Maren's fleet that didn't come in (Oren: "There were forty boats the day we left the Ninth. Thirty-six
 * came in."): derelicts, swamped and drifting no more, along the way from the Ninth Light to the Rise, two nearer each
 * (never in the drift lane), built by {@code world/DerelictPiece}. Each has a chest with its log ({@code
 * data/adrift/story/fleet.txt}, drafts for John: the crossing, the eel, the crews crossing from boat to boat), and the two
 * nearest the Rise say the way to it from where they lie; and some stores, left for whoever comes after.
 */
public final class Fleet {
    public static final int COUNT = 4;
    /** How far along the way from the Ninth to the Rise each lies, and how far to one side of it. */
    private static final double[] ALONG = {0.12, 0.25, 0.75, 0.88};
    private static final int[] ASIDE = {40, -55, 50, -35};
    /** For the in-game test: boats built where it says, in place of where the world puts them. */
    public static final Map<Integer, BlockPos> TEST_AT = new HashMap<>();
    private static Map<Integer, Log> logs;

    private Fleet() {}

    /** Where boat n lies (at height 0). */
    public static BlockPos at(long seed, int n) {
        BlockPos test = TEST_AT.get(n);
        if (test != null) return test;
        BlockPos ninth = Lighthouses.place(seed, Lighthouses.COUNT - 1), rise = Lighthouses.place(seed, Lighthouses.COUNT);
        double dx = rise.getX() - ninth.getX(), dz = rise.getZ() - ninth.getZ(), length = Math.sqrt(dx * dx + dz * dz);
        double sideX = -dz / length, sideZ = dx / length;
        // Out of the drift lane: further toward its end of the way until it's clear.
        double t = ALONG[n];
        for (int tries = 0; tries < 40; tries++) {
            double x = ninth.getX() + dx * t + sideX * ASIDE[n], z = ninth.getZ() + dz * t + sideZ * ASIDE[n];
            if (!Current.inDriftLane(seed, x, z, 48) || tries == 39) return new BlockPos((int) Math.round(x), 0, (int) Math.round(z));
            t += n < 2 ? -0.01 : 0.01;
        }
        return ninth;
    }

    /** Which boat lies within reach of pos (its hull and a little more), or -1. */
    public static int near(long seed, BlockPos pos, int reach) {
        for (int n = 0; n < COUNT; n++) {
            BlockPos at = at(seed, n);
            double dx = pos.getX() - at.getX(), dz = pos.getZ() - at.getZ();
            if (dx * dx + dz * dz <= reach * reach) return n;
        }
        return -1;
    }

    /** What boat n's chest holds: her log, the way to the Rise in it where she says, and some stores. */
    public static List<ItemStack> chest(long seed, int n) {
        List<ItemStack> items = new ArrayList<>();
        Log log = logs().get(n);
        if (log != null) {
            BlockPos at = at(seed, n);
            String rise = Lighthouses.bearing(at, Survivors.at(seed));
            items.add(Lights.book(log.title(), log.author(), log.pages().stream().map(page -> page.replace("{rise}", rise)).toList()));
        }
        items.add(new ItemStack(Items.BREAD, 2 + n % 2));
        items.add(new ItemStack(Items.DRIED_KELP, 4));
        items.add(new ItemStack(dev.adrift.registry.ModRegistry.DRIFTWOOD.get(), 3));
        if (n == 2) items.add(new ItemStack(Items.COOKED_COD, 3));
        return items;
    }

    private record Log(String title, String author, List<String> pages) {}

    /** The logs, read once: "== n", then "title:" and "author:", and "---" pages. */
    private static synchronized Map<Integer, Log> logs() {
        if (logs != null) return logs;
        Map<Integer, Log> read = new HashMap<>();
        try (InputStream in = Fleet.class.getResourceAsStream("/data/adrift/story/fleet.txt")) {
            if (in == null) throw new IllegalStateException("missing fleet.txt");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            int n = -1;
            String title = "", author = "";
            List<String> pages = new ArrayList<>();
            StringBuilder page = null;
            for (String line = reader.readLine(); ; line = reader.readLine()) {
                if (line == null || line.startsWith("== ")) {
                    if (n >= 0) {
                        if (page != null) pages.add(page.toString().strip());
                        read.put(n, new Log(title, author, List.copyOf(pages)));
                    }
                    if (line == null) break;
                    n = Integer.parseInt(line.substring(3).strip());
                    title = "";
                    author = "";
                    pages = new ArrayList<>();
                    page = null;
                } else if (line.startsWith("#")) {
                    continue;
                } else if (page == null && line.startsWith("title:")) {
                    title = line.substring(6).strip();
                } else if (page == null && line.startsWith("author:")) {
                    author = line.substring(7).strip();
                } else if (line.equals("---")) {
                    if (page != null) pages.add(page.toString().strip());
                    page = new StringBuilder();
                } else if (page != null) {
                    page.append(line).append('\n');
                }
            }
        } catch (Exception e) {
            Adrift.LOGGER.error("Couldn't read the fleet's logs", e);
        }
        logs = read;
        return logs;
    }
}
