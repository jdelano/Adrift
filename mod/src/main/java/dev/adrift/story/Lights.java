package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import dev.adrift.world.Lighthouses;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The story's lights at play (see {@link Lighthouses} for where they stand and what their puzzles are): a puzzle piece
 * touched, a lamp relit, the keepers' logbooks and charts, and the ending when all nine burn.
 */
public final class Lights {
    /** Each light's puzzle so far: the braziers lit or bells rung, in order. */
    private static final Map<Integer, List<Integer>> PROGRESS = new HashMap<>();
    private static final String LOGS = "/data/adrift/story/lighthouses.txt";

    private Lights() {}

    /** A puzzle piece was touched: a brazier lit (value -1), a bell rung (its metal), a lever thrown (up 1, down 0). */
    static void touched(ServerLevel level, BlockPos pos, int value) {
        long seed = level.getSeed();
        int n = Lighthouses.near(seed, pos);
        if (n < 0) return;
        LightsState state = LightsState.get(level.getServer());
        if (state.solved(n)) return;
        Lighthouses.Puzzle puzzle = Lighthouses.puzzle(seed, n);
        BlockPos middle = Lighthouses.at(seed, n);
        Lighthouses.Piece piece = puzzle.pieces().stream()
                .filter(p -> p.dx() == pos.getX() - middle.getX() && p.dz() == pos.getZ() - middle.getZ()).findFirst().orElse(null);
        if (piece == null) return;
        switch (puzzle.kind()) {
            case BRAZIERS, BELLS -> {
                List<Integer> progress = PROGRESS.computeIfAbsent(n, key -> new ArrayList<>());
                progress.add(piece.value());
                if (!puzzle.answer().subList(0, progress.size()).equals(progress)) {
                    progress.clear();
                    if (puzzle.kind() == Lighthouses.Kind.BRAZIERS) {
                        // Out of order: they all go out.
                        for (Lighthouses.Piece brazier : puzzle.pieces()) {
                            BlockPos at = find(level, middle.offset(brazier.dx(), 0, brazier.dz()), pos.getY(), ModRegistry.BRAZIER.get());
                            if (at != null) level.setBlock(at, level.getBlockState(at).setValue(BrazierBlock.LIT, false), Block.UPDATE_ALL);
                        }
                        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
                    } else if (piece.value() == puzzle.answer().getFirst()) {
                        progress.add(piece.value());
                    }
                } else if (progress.size() == puzzle.answer().size()) {
                    solve(level, n, pos);
                }
            }
            case LEVERS -> {
                for (Lighthouses.Piece lever : puzzle.pieces()) {
                    BlockPos at = find(level, middle.offset(lever.dx(), 0, lever.dz()), pos.getY(), ModRegistry.KEEPER_LEVER.get());
                    if (at == null || (level.getBlockState(at).getValue(KeeperLeverBlock.UP) ? 1 : 0) != puzzle.answer().get(lever.value())) return;
                }
                solve(level, n, pos);
            }
        }
    }

    /**
     * The block of a kind in a column, near a height (a puzzle's pieces stand about the island, on its hills or down by
     * the shore, and the vault on its summit: as far apart in height as the island is high).
     */
    private static BlockPos find(ServerLevel level, BlockPos column, int nearY, Block block) {
        for (int dy = 0; dy <= dev.adrift.world.StoryIsland.SUMMIT + 8; dy++) {
            for (int y : new int[] {nearY + dy, nearY - dy}) {
                BlockPos at = column.atY(y);
                if (level.getBlockState(at).is(block)) return at;
            }
        }
        return null;
    }

    /** Light n's puzzle is solved: its vault opens. */
    private static void solve(ServerLevel level, int n, BlockPos near) {
        LightsState.get(level.getServer()).solve(n);
        PROGRESS.remove(n);
        BlockPos middle = Lighthouses.at(level.getSeed(), n);
        BlockPos vault = find(level, middle.offset(Lighthouses.VAULT.getX(), 0, Lighthouses.VAULT.getZ()), near.getY(), ModRegistry.KEEPER_VAULT.get());
        if (vault != null) {
            BlockState state = level.getBlockState(vault);
            level.setBlock(vault, state.setValue(KeeperVaultBlock.LOCKED, false), Block.UPDATE_ALL);
            level.playSound(null, vault, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(near.getX(), near.getY(), near.getZ()) < 64 * 64) {
                player.sendSystemMessage(Component.translatable("message.adrift.vault_open"));
                StoryProgress.award(player, "keepers_secret");
            }
        }
    }

    /** A lamp was relit (it holds its lens now): if it's one of the nine, say so, and when it's the last, the ending. */
    static void lit(ServerLevel level, BlockPos pos) {
        int n = Lighthouses.near(level.getSeed(), pos);
        if (n < 0) return;
        LightsState state = LightsState.get(level.getServer());
        if (state.lit(n)) return;
        state.light(n);
        int count = state.litCount();
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 1.0F);
        StoryProgress.lit(level.getServer(), n, count);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.translatable("message.adrift.light_lit", capitalise(Lighthouses.name(n)), count));
        }
        if (count == Lighthouses.COUNT) {
            // All nine burn: the road is lit, and it leads to the Rise (the ending is there: the survivors, and the resonator).
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.adrift.ending_title")));
                player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message.adrift.ending_subtitle")));
                player.sendSystemMessage(Component.translatable("message.adrift.ending"));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1.0F, 1.0F);
            }
        }
    }

    // ---------------------------------------------------------------- the books

    /** Light n's keeper's logbook: their story, and the hint to their puzzle. */
    public static ItemStack logbook(long seed, int n) {
        Section section = sections().get(n);
        if (section == null) return ItemStack.EMPTY;
        String clue = Lighthouses.puzzle(seed, n).clue();
        String next = n + 1 < Lighthouses.COUNT ? Lighthouses.name(n + 1) : "";
        List<String> pages = section.pages().stream().map(page -> page.replace("{clue}", clue).replace("{next}", next)).toList();
        return book(section.title(), section.author(), pages);
    }

    /** What light n's vault holds: the next light's lens and the keeper's chart to find it (the last light's, a letter). */
    public static List<ItemStack> vault(long seed, int n) {
        List<ItemStack> items = new ArrayList<>();
        Section section = sections().get(n);
        String author = section == null ? "the Keeper" : section.author();
        if (n + 1 < Lighthouses.COUNT) {
            items.add(new ItemStack(ModRegistry.LAMP_LENS.get()));
            // The way, roughly, and her beacon's frequency (John's call: the way to each island is found by radio): the
            // chart says no more of where she stands, so it's the direction finder that brings a crew to her.
            String where = Lighthouses.way(Lighthouses.at(seed, n), Lighthouses.at(seed, n + 1));
            String name = Lighthouses.name(n + 1);
            items.add(book("Keeper's Chart", author, List.of(
                    capitalise(name) + " stands " + where + ".\n\nWe left the stations' beacons sending when we went. Hers is on "
                            + Lighthouses.frequency(seed, n + 1) + ": tune a direction finder to it, and its needle will bring you to her.",
                    "Her lens was in my keeping. It's here with this chart: set it in her lamp.",
                    "Watch the water on the way. Something follows the boats out here, and it doesn't like the light.",
                    "The protocol left me one more thing: a part of the institute's last resort. It's here too. Keep it with the others.")));
        } else {
            items.add(book("A Letter", author, List.of(
                    "If you're reading this, you came all this way, and lit what I couldn't.",
                    "When the last lamp turns, look along the beams. Where they meet is where we've gone.\n\nCome and find us.\n\n- M.",
                    "The road ends at the Rise, " + Lighthouses.way(Lighthouses.at(seed, n), Survivors.at(seed))
                            + ". We keep a set listening at the camp, on " + Lighthouses.frequency(seed, Lighthouses.RISE)
                            + ". The ninth part's with this letter. Bring them all.")));
        }
        // And each keeper's part of the Fault Resonator (John's call: nine parts, one on each island).
        items.add(new ItemStack(ModRegistry.RESONATOR_PARTS.get(n).get()));
        // Each vault's plan: what helps reach the next light (the first, an engine, for the long sail to the second).
        if (n == 0) items.add(new ItemStack(ModRegistry.PLAN_PADDLE_WHEEL.get()));
        // And a direction finder's, for the chart's frequency: the radio that finds each next station.
        if (n == 0) items.add(new ItemStack(ModRegistry.PLAN_DIRECTION_FINDER.get()));
        // The second, a chart table: the way to the next dark light from wherever the raft is.
        if (n == 1) items.add(new ItemStack(ModRegistry.PLAN_CHART_TABLE.get()));
        // The third, a diving mask: for the drowned tower west of the Fifth.
        if (n == 2) items.add(new ItemStack(ModRegistry.PLAN_DIVING_MASK.get()));
        // The fourth, a fish trap: food where land is far apart; the fifth, the infuser, for carbon-infused planks the eel
        // can't bite and carbon alloy tools that never wear out.
        if (n == 3) items.add(new ItemStack(ModRegistry.PLAN_FISH_TRAP.get()));
        if (n == 4) items.add(new ItemStack(ModRegistry.PLAN_INFUSER.get()));
        // The sixth, a planter: food that sails with the raft; the seventh, a warding lantern, whose light the eel shuns.
        if (n == 5) items.add(new ItemStack(ModRegistry.PLAN_PLANTER.get()));
        if (n == 6) items.add(new ItemStack(ModRegistry.PLAN_WARD_LANTERN.get()));
        items.add(new ItemStack(Items.BREAD, 3));
        items.add(new ItemStack(Items.IRON_INGOT, 2 + n % 3));
        return items;
    }

    /** What light n's keeper's chest holds: the logbook, some supplies, and (the first) its own lens. */
    public static List<ItemStack> chest(long seed, int n) {
        List<ItemStack> items = new ArrayList<>();
        items.add(logbook(seed, n));
        if (n == 0) {
            items.add(new ItemStack(ModRegistry.LAMP_LENS.get()));
            items.add(new ItemStack(ModRegistry.PLAN_RAIN_CATCHER.get()));
        }
        items.add(new ItemStack(Items.TORCH, 4));
        items.add(new ItemStack(Items.STRING, 3));
        items.add(new ItemStack(Items.DRIED_KELP, 6));
        return items;
    }

    private static String capitalise(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public static ItemStack book(String title, String author, List<String> pages) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> text = pages.stream().map(page -> Filterable.passThrough((Component) Component.literal(page))).toList();
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title.length() > 32 ? title.substring(0, 32) : title), author, 0, text, true));
        return stack;
    }

    private record Section(String title, String author, List<String> pages) {}

    private static Map<Integer, Section> sections;

    /** The keepers' logbooks, read once from {@link #LOGS}: "== n" begins light n's, then title:, author:, and "---" pages. */
    private static Map<Integer, Section> sections() {
        if (sections != null) return sections;
        Map<Integer, Section> read = new HashMap<>();
        try (InputStream in = Lights.class.getResourceAsStream(LOGS)) {
            if (in == null) throw new IOException("missing");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            int n = -1;
            String title = "", author = "";
            List<StringBuilder> pages = new ArrayList<>();
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.startsWith("== ")) {
                    if (n >= 0) read.put(n, new Section(title, author, pages.stream().map(page -> page.toString().strip()).toList()));
                    n = Integer.parseInt(line.substring(3).trim()) - 1;
                    title = "";
                    author = "";
                    pages = new ArrayList<>();
                } else if (n < 0 || line.startsWith("#") && pages.isEmpty()) {
                    continue;
                } else if (line.equals("---")) {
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
            if (n >= 0) read.put(n, new Section(title, author, pages.stream().map(page -> page.toString().strip()).toList()));
        } catch (IOException | NumberFormatException e) {
            Adrift.LOGGER.error("Couldn't read the keepers' logbooks {}", LOGS, e);
        }
        sections = read;
        return read;
    }
}
