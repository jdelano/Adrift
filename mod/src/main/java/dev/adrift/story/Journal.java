package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The survivor's journal goes on (John's call: the story book is their own thoughts): as the voyage goes on, each of its
 * milestones writes an entry into the story book, once ({@code data/adrift/story/journal.txt}, drafts for John). The
 * milestones are the voyage's advancements (a sail up, a light's island reached, a keeper's puzzle, each light relit, all
 * nine) and what's found (a wreck's log, the observatory's records, Maren's letter: noticed in the inventory). An entry
 * earned while the book isn't on the player waits until it is.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Journal {
    private static Map<String, List<String>> entries;

    private Journal() {}

    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        var id = event.getAdvancement().id();
        if (event.getEntity() instanceof ServerPlayer player && id.getNamespace().equals(Adrift.MODID) && id.getPath().startsWith("story/")) {
            earn(player, id.getPath().substring("story/".length()));
        }
    }

    /** Every five seconds: what's been found, and the entries waiting for the book. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().overworld().getGameTime() % 100 != 0) return;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                WrittenBookContent book = stack.is(Items.WRITTEN_BOOK) ? stack.get(DataComponents.WRITTEN_BOOK_CONTENT) : null;
                if (book == null) continue;
                String title = book.title().raw();
                if (title.startsWith("Log of the")) earn(player, "wreck_log");
                else if (title.startsWith("Boat's Log")) StoryProgress.award(player, "lost_boat");
                else if (title.equals("The Observatory's Last Report") || title.equals("Night Log, the Day After") || title.equals("A Note on the Lower Lab Door")) {
                    earn(player, "observatory");
                } else if (title.equals("A Letter")) {
                    earn(player, "maren_letter");
                }
            }
            write(player);
        }
    }

    /** A milestone reached: its entry's to be written (now, if the book's on the player). */
    public static void earn(ServerPlayer player, String key) {
        if (!entries().containsKey(key)) return;
        List<String> earned = player.getData(ModRegistry.JOURNAL_EARNED);
        if (earned.contains(key)) return;
        List<String> more = new ArrayList<>(earned);
        more.add(key);
        player.setData(ModRegistry.JOURNAL_EARNED, List.copyOf(more));
        write(player);
    }

    /** Writes the entries earned and not yet written into the story book, if the player has it. */
    public static void write(ServerPlayer player) {
        List<String> earned = player.getData(ModRegistry.JOURNAL_EARNED);
        int written = player.getData(ModRegistry.JOURNAL_WRITTEN);
        if (written >= earned.size()) return;
        ItemStack journal = storyBook(player);
        if (journal == null) return;
        WrittenBookContent content = journal.get(DataComponents.WRITTEN_BOOK_CONTENT);
        List<Filterable<Component>> pages = new ArrayList<>(content.pages());
        for (int i = written; i < earned.size(); i++) {
            for (String page : entries().getOrDefault(earned.get(i), List.of())) {
                if (pages.size() < 100) pages.add(Filterable.passThrough(Component.literal(page)));
            }
        }
        journal.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(content.title(), content.author(), content.generation(), pages, true));
        player.setData(ModRegistry.JOURNAL_WRITTEN, earned.size());
        player.sendOverlayMessage(Component.translatable("message.adrift.journal_written"));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    /** The story book, in the player's inventory (by its title), or null. */
    public static ItemStack storyBook(ServerPlayer player) {
        String title = StoryBook.book().get(DataComponents.WRITTEN_BOOK_CONTENT).title().raw();
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            WrittenBookContent book = stack.is(Items.WRITTEN_BOOK) ? stack.get(DataComponents.WRITTEN_BOOK_CONTENT) : null;
            if (book != null && book.title().raw().equals(title)) return stack;
        }
        return null;
    }

    /** The entries, read once: "== key", then "---" pages. */
    static synchronized Map<String, List<String>> entries() {
        if (entries != null) return entries;
        Map<String, List<String>> read = new LinkedHashMap<>();
        try (InputStream in = Journal.class.getResourceAsStream("/data/adrift/story/journal.txt")) {
            if (in == null) throw new IllegalStateException("missing journal.txt");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String key = null;
            List<String> pages = new ArrayList<>();
            StringBuilder page = null;
            for (String line = reader.readLine(); ; line = reader.readLine()) {
                if (line == null || line.startsWith("== ")) {
                    if (key != null) {
                        if (page != null) pages.add(page.toString().strip());
                        read.put(key, List.copyOf(pages));
                    }
                    if (line == null) break;
                    key = line.substring(3).strip();
                    pages = new ArrayList<>();
                    page = null;
                } else if (line.startsWith("#")) {
                    continue;
                } else if (line.equals("---")) {
                    if (page != null) pages.add(page.toString().strip());
                    page = new StringBuilder();
                } else if (page != null) {
                    page.append(line).append('\n');
                }
            }
        } catch (Exception e) {
            Adrift.LOGGER.error("Couldn't read the journal's entries", e);
        }
        entries = read;
        return entries;
    }
}
