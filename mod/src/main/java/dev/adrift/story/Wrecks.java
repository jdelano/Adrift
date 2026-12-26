package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What's in a wreck's captain's chest ({@code world/WreckPiece}): the ship's log, from {@code data/adrift/story/wrecks.txt}
 * (drafts for John to rewrite), a salvaged plan (an iron hook's most often), and a few things.
 */
public final class Wrecks {
    private static final String LOGS = "/data/adrift/story/wrecks.txt";
    private static List<Log> logs;

    record Log(String title, String author, List<String> pages) {}

    private Wrecks() {}

    /** The captain's chest of the wreck with this seed. */
    public static List<ItemStack> captainsChest(long seed) {
        RandomSource random = RandomSource.create(seed * 17 + 3);
        List<ItemStack> items = new ArrayList<>();
        List<Log> all = logs();
        if (!all.isEmpty()) {
            Log log = all.get(Math.floorMod(seed, all.size()));
            items.add(Lights.book(log.title(), log.author(), log.pages()));
        }
        float plan = random.nextFloat();
        items.add(new ItemStack(plan < 0.6F ? ModRegistry.PLAN_IRON_HOOK.get() : plan < 0.85F ? ModRegistry.PLAN_RAIN_CATCHER.get()
                : ModRegistry.PLAN_SQUARE_SAIL.get()));
        items.add(new ItemStack(ModRegistry.SCRAP.get(), 3 + random.nextInt(4)));
        items.add(new ItemStack(Items.STRING, 1 + random.nextInt(3)));
        return items;
    }

    /** The logs, read once: "== " begins one (its title), then "author:", and "---" pages. */
    static synchronized List<Log> logs() {
        if (logs != null) return logs;
        List<Log> read = new ArrayList<>();
        try (InputStream in = Wrecks.class.getResourceAsStream(LOGS)) {
            if (in == null) throw new IllegalStateException("missing " + LOGS);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String title = null, author = "";
            List<String> pages = new ArrayList<>();
            StringBuilder page = null;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                if (line.startsWith("#")) continue;
                if (line.startsWith("== ")) {
                    if (title != null) {
                        if (page != null) pages.add(page.toString().strip());
                        read.add(new Log(title, author, List.copyOf(pages)));
                    }
                    title = line.substring(3).strip();
                    author = "";
                    pages = new ArrayList<>();
                    page = null;
                } else if (line.startsWith("author:")) {
                    author = line.substring(7).strip();
                } else if (line.equals("---")) {
                    if (page != null) pages.add(page.toString().strip());
                    page = new StringBuilder();
                } else if (page != null) {
                    page.append(line).append('\n');
                }
            }
            if (title != null) {
                if (page != null) pages.add(page.toString().strip());
                read.add(new Log(title, author, List.copyOf(pages)));
            }
        } catch (Exception e) {
            Adrift.LOGGER.error("Couldn't read the wrecks' logs", e);
        }
        logs = read;
        return logs;
    }
}
