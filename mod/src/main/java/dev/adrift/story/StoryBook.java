package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The book every player starts with, and the only thing (John's call): the story of why they're on the raft. Its text
 * is {@code data/adrift/story/book.txt}, a draft for John to rewrite. It's given once, on a player's first join, and a
 * player who loses it doesn't get another (it goes to their grave with everything else).
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class StoryBook {
    private static final String TEXT = "/data/adrift/story/book.txt";
    private static ItemStack book;

    private StoryBook() {}

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getData(ModRegistry.GOT_STORY_BOOK)) return;
        player.setData(ModRegistry.GOT_STORY_BOOK, true);
        ItemStack copy = forWorld(player.level().getServer());
        if (!player.getInventory().add(copy)) player.drop(copy, false);
    }

    /**
     * The book as this world has it: where it says "{first_light}", where the First Light stands from the world's spawn
     * ("about 700 blocks to the north-east, near 1234, -567").
     */
    public static ItemStack forWorld(net.minecraft.server.MinecraftServer server) {
        ItemStack copy = book().copy();
        var content = copy.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (content == null) return copy;
        var level = server.overworld();
        String first = dev.adrift.world.Lighthouses.bearing(level.getRespawnData().pos(), dev.adrift.world.Lighthouses.at(level.getSeed(), 0));
        List<Filterable<Component>> pages = content.pages().stream()
                .map(page -> Filterable.passThrough((Component) Component.literal(page.raw().getString().replace("{first_light}", first)))).toList();
        copy.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(content.title(), content.author(), content.generation(), pages, true));
        return copy;
    }

    /** The book, read from its text once. */
    public static ItemStack book() {
        if (book == null) book = read();
        return book;
    }

    private static ItemStack read() {
        String title = "Adrift", author = "";
        List<StringBuilder> pages = new ArrayList<>();
        try (InputStream in = StoryBook.class.getResourceAsStream(TEXT)) {
            if (in == null) throw new IOException("missing");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (pages.isEmpty() && line.startsWith("#")) continue;
                if (line.equals("---")) {
                    pages.add(new StringBuilder());
                } else if (pages.isEmpty() && line.startsWith("title:")) {
                    title = line.substring(6).trim();
                } else if (pages.isEmpty() && line.startsWith("author:")) {
                    author = line.substring(7).trim();
                } else if (!pages.isEmpty()) {
                    StringBuilder page = pages.getLast();
                    if (!page.isEmpty()) page.append('\n');
                    page.append(line);
                }
            }
        } catch (IOException e) {
            Adrift.LOGGER.error("Couldn't read the story book's text {}", TEXT, e);
        }
        List<Filterable<Component>> text = pages.stream().map(page -> Filterable.passThrough((Component) Component.literal(page.toString().strip()))).toList();
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title.length() > 32 ? title.substring(0, 32) : title), author, 0, text, true));
        return stack;
    }
}
