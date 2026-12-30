package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.world.Lighthouses;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * A letter in a bottle (the story's side letters, DESIGN "The lighthouses"): now and then one floats by as flotsam.
 * Right-click to open it: it gives the letter, one of the drafts in {@code data/adrift/story/bottles.txt}, and the empty
 * bottle. On the letter's back, in another hand, is where the next dark light stands from where it was opened (the
 * first light not yet relit), so a crew that's lost its chart still finds its way.
 */
public class MessageBottleItem extends Item {
    private static final String LETTERS = "/data/adrift/story/bottles.txt";
    private static List<Letter> letters;

    private record Letter(String title, String author, List<String> pages) {}

    public MessageBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            List<Letter> all = letters();
            ItemStack letter = all.isEmpty() ? new ItemStack(Items.PAPER)
                    : read(server, player, all.get(server.getRandom().nextInt(all.size())));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.8F, 1.2F);
            stack.consume(1, player);
            for (ItemStack given : List.of(letter, new ItemStack(Items.GLASS_BOTTLE))) {
                if (!player.getInventory().add(given)) player.drop(given, false);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The letter as a book, with where the next dark light stands written on its back. */
    private static ItemStack read(ServerLevel level, Player player, Letter letter) {
        List<String> pages = new ArrayList<>(letter.pages());
        LightsState state = LightsState.get(level.getServer());
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            if (state.lit(n)) continue;
            String name = Lighthouses.name(n);
            pages.add("On the back, in another hand:\n\n" + Character.toUpperCase(name.charAt(0)) + name.substring(1) + " is still dark, "
                    + Lighthouses.way(player.blockPosition(), Lighthouses.at(level.getSeed(), n)) + ". Her beacon sends on "
                    + Lighthouses.frequency(level.getSeed(), n) + ".");
            break;
        }
        return Lights.book(letter.title(), letter.author(), pages);
    }

    /** The letters, read once: "== " begins one (its title), then "author:", and "---" pages, as the keepers' logbooks. */
    private static List<Letter> letters() {
        if (letters != null) return letters;
        List<Letter> read = new ArrayList<>();
        try (InputStream in = MessageBottleItem.class.getResourceAsStream(LETTERS)) {
            if (in == null) throw new IOException("missing");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String title = null, author = "";
            List<StringBuilder> pages = new ArrayList<>();
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.startsWith("== ")) {
                    if (title != null) read.add(new Letter(title, author, pages.stream().map(page -> page.toString().strip()).toList()));
                    title = line.substring(3).trim();
                    author = "";
                    pages = new ArrayList<>();
                } else if (title == null || line.startsWith("#") && pages.isEmpty()) {
                    continue;
                } else if (line.equals("---")) {
                    pages.add(new StringBuilder());
                } else if (pages.isEmpty() && line.startsWith("author:")) {
                    author = line.substring(7).trim();
                } else if (!pages.isEmpty()) {
                    StringBuilder page = pages.getLast();
                    if (!page.isEmpty()) page.append('\n');
                    page.append(line);
                }
            }
            if (title != null) read.add(new Letter(title, author, pages.stream().map(page -> page.toString().strip()).toList()));
        } catch (IOException e) {
            Adrift.LOGGER.error("Couldn't read the letters in bottles {}", LETTERS, e);
        }
        letters = read;
        return read;
    }
}
