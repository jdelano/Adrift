package dev.adrift.story;

import dev.adrift.Adrift;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/**
 * The notes left on the lighthouse islands (data/adrift/story/islands.txt, drafts for John to rewrite): each a written
 * book, by its key ("== key", then title: and author:, then pages after "---").
 */
public final class Notes {
    private static final String FILE = "/data/adrift/story/islands.txt";
    private static Map<String, String[]> heads;
    private static Map<String, List<String>> pages;

    private Notes() {}

    /** The note with this key, as a written book (empty if there's none). */
    public static ItemStack book(String key) {
        read();
        String[] head = heads.get(key);
        return head == null ? ItemStack.EMPTY : Lights.book(head[0], head[1], pages.get(key));
    }

    private static void read() {
        if (heads != null) return;
        Map<String, String[]> readHeads = new HashMap<>();
        Map<String, List<String>> readPages = new HashMap<>();
        try (InputStream in = Notes.class.getResourceAsStream(FILE)) {
            if (in == null) throw new IOException("missing");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String key = null;
            List<StringBuilder> book = new ArrayList<>();
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.startsWith("== ")) {
                    if (key != null) readPages.put(key, book.stream().map(page -> page.toString().strip()).toList());
                    key = line.substring(3).trim();
                    readHeads.put(key, new String[] {"", ""});
                    book = new ArrayList<>();
                } else if (key == null || line.startsWith("#") && book.isEmpty()) {
                    continue;
                } else if (line.equals("---")) {
                    book.add(new StringBuilder());
                } else if (book.isEmpty() && line.startsWith("title:")) {
                    readHeads.get(key)[0] = line.substring(6).trim();
                } else if (book.isEmpty() && line.startsWith("author:")) {
                    readHeads.get(key)[1] = line.substring(7).trim();
                } else if (!book.isEmpty()) {
                    StringBuilder page = book.getLast();
                    if (!page.isEmpty()) page.append('\n');
                    page.append(line);
                }
            }
            if (key != null) readPages.put(key, book.stream().map(page -> page.toString().strip()).toList());
        } catch (IOException e) {
            Adrift.LOGGER.error("Couldn't read the islands' notes {}", FILE, e);
        }
        heads = readHeads;
        pages = readPages;
    }
}
