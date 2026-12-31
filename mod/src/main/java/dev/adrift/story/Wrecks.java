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

    /** The logs of wrecks the story places itself (world/LighthouseStructure: the Tern, on the Third's reef). */
    public static final java.util.Set<String> OWN = java.util.Set.of("Log of the Tern");

    private Wrecks() {}

    /** The captain's chest of the wreck with this seed. */
    public static List<ItemStack> captainsChest(long seed) {
        return captainsChest(seed, "");
    }

    /** The captain's chest of the wreck with this seed, holding the log of this title (or, with none, one by its seed). */
    public static List<ItemStack> captainsChest(long seed, String title) {
        RandomSource random = RandomSource.create(seed * 17 + 3);
        List<ItemStack> items = new ArrayList<>();
        List<Log> all = logs();
        // A wreck of the story's own has her log; any other, one of the logs no such wreck has (the Tern lies off the Third).
        List<Log> loose = all.stream().filter(entry -> !OWN.contains(entry.title())).toList();
        if (!loose.isEmpty()) {
            Log log = all.stream().filter(entry -> entry.title().equals(title)).findFirst().orElse(loose.get(Math.floorMod(seed, loose.size())));
            items.add(Lights.book(log.title(), log.author(), log.pages()));
        }
        float plan = random.nextFloat();
        items.add(new ItemStack(plan < 0.65F ? ModRegistry.PLAN_IRON_HOOK.get() : ModRegistry.PLAN_RAIN_CATCHER.get()));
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
