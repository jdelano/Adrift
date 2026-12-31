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
@net.neoforged.fml.common.EventBusSubscriber(modid = dev.adrift.Adrift.MODID)
public final class Lights {
    /** Each light's puzzle so far: the braziers lit or bells rung, in order. */
    private static final Map<Integer, List<Integer>> PROGRESS = new HashMap<>();
    private static final String LOGS = "/data/adrift/story/lighthouses.txt";

    private Lights() {}

    /**
     * A puzzle piece was touched: a brazier lit (value -1), a bell rung (its metal), a lever thrown (up 1, down 0), the
     * signal lamp flashed (long 1, short 0), a vane turned (where it points now).
     */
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
        // A bell rung says its own metal, wherever it hangs (a Second built before she had her own island has hers where
        // that island had them).
        if (piece == null && puzzle.kind() == Lighthouses.Kind.BELLS) piece = new Lighthouses.Piece(pos.getX() - middle.getX(), pos.getZ() - middle.getZ(), value);
        // Likewise a signal lamp's flash, wherever its post stands (a Fourth begun before has hers above the western shore).
        if (piece == null && puzzle.kind() == Lighthouses.Kind.SIGNAL) piece = new Lighthouses.Piece(pos.getX() - middle.getX(), pos.getZ() - middle.getZ(), 0);
        if (piece == null) return;
        switch (puzzle.kind()) {
            case BRAZIERS, BELLS, SIGNAL -> {
                // A sequence: the fires lit, the bells rung or the lamp's flashes, in the keeper's order.
                int entry = puzzle.kind() == Lighthouses.Kind.SIGNAL ? value : piece.value();
                List<Integer> progress = PROGRESS.computeIfAbsent(n, key -> new ArrayList<>());
                progress.add(entry);
                if (!puzzle.answer().subList(0, progress.size()).equals(progress)) {
                    progress.clear();
                    if (puzzle.kind() == Lighthouses.Kind.BRAZIERS) {
                        // Out of order: they all go out.
                        for (Lighthouses.Piece brazier : puzzle.pieces()) {
                            BlockPos at = find(level, middle.offset(brazier.dx(), 0, brazier.dz()), pos.getY(), ModRegistry.BRAZIER.get());
                            if (at != null) level.setBlock(at, level.getBlockState(at).setValue(BrazierBlock.LIT, false), Block.UPDATE_ALL);
                        }
                        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
                    } else if (entry == puzzle.answer().getFirst()) {
                        progress.add(entry);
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
            case VANES -> {
                // Each vane within a third of an eighth (thirty degrees) of its light's bearing.
                for (int i = 0; i < puzzle.pieces().size(); i++) {
                    Lighthouses.Piece vane = puzzle.pieces().get(i);
                    BlockPos at = find(level, middle.offset(vane.dx(), 0, vane.dz()), pos.getY(), ModRegistry.SIGHTING_VANE.get());
                    if (at == null || !sighted(level.getBlockState(at).getValue(SightingVaneBlock.POINT), puzzle.answer().get(i))) return;
                }
                solve(level, n, pos);
            }
            default -> { }
        }
    }

    /** Whether a vane pointing an eighth of the way round (0 north, clockwise) is within thirty degrees of a bearing. */
    public static boolean sighted(int point, int bearing) {
        return Math.abs(Math.floorMod(point * 45 - bearing + 180, 360) - 180) <= 30;
    }

    /**
     * The Ninth's stepping stones: a player stepped on one. One on Maren's way holds, the far bank's opens the vault, and
     * any other sinks, the player dropping into the pond and washed back to the south bank a moment later.
     */
    static void stepped(ServerLevel level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        long seed = level.getSeed();
        int n = Lighthouses.near(seed, pos);
        if (n < 0 || Lighthouses.kind(n) != Lighthouses.Kind.STONES || LightsState.get(level.getServer()).solved(n)) return;
        if (state.getValue(SteppingStoneBlock.END)) {
            solve(level, n, pos);
            return;
        }
        BlockPos middle = Lighthouses.at(seed, n);
        int dx = pos.getX() - middle.getX(), dz = pos.getZ() - middle.getZ();
        if (Lighthouses.puzzle(seed, n).pieces().stream().anyMatch(stone -> stone.dx() == dx && stone.dz() == dz)) return;
        SteppingStoneBlock.sink(level, pos, state);
        double bankX = middle.getX() + (Lighthouses.POND_X0 + Lighthouses.POND_X1) / 2.0 + 0.5, bankZ = middle.getZ() + Lighthouses.POND_Z1 + 1.5;
        later(20, () -> {
            if (player.isRemoved() || player.level() != level) return;
            player.teleportTo(level, bankX, pos.getY() + 1, bankZ, java.util.Set.of(), 180, 20, true);
            player.sendOverlayMessage(Component.translatable("message.adrift.stone_sank"));
        });
    }

    /** The Fifth's vault and its key: whether the key opened it (it opens only its own light's, and only that light's puzzle is its key). */
    static boolean unlockWithKey(ServerLevel level, BlockPos vault) {
        int n = Lighthouses.near(level.getSeed(), vault);
        if (n < 0 || Lighthouses.kind(n) != Lighthouses.Kind.KEY || LightsState.get(level.getServer()).solved(n)) return false;
        solve(level, n, vault);
        return true;
    }

    /** The Sixth's lock tried with three figures: whether they're the vault's number (and if so, it opens). */
    static boolean tryCode(ServerLevel level, BlockPos lock, int[] figures) {
        long seed = level.getSeed();
        int n = Lighthouses.near(seed, lock);
        if (n < 0 || Lighthouses.kind(n) != Lighthouses.Kind.CODE) return false;
        if (LightsState.get(level.getServer()).solved(n)) return true;
        List<Integer> answer = Lighthouses.puzzle(seed, n).answer();
        for (int i = 0; i < 3; i++) if (figures[i] != answer.get(i)) return false;
        solve(level, n, lock);
        return true;
    }

    /** The Eighth's tithe: whether the frames in the hut near {@code pos} hold what Maren asked for (and if so, the vault opens). */
    public static boolean tithe(ServerLevel level, BlockPos pos) {
        long seed = level.getSeed();
        int n = Lighthouses.near(seed, pos);
        if (n < 0 || Lighthouses.kind(n) != Lighthouses.Kind.TITHE || LightsState.get(level.getServer()).solved(n)) return false;
        BlockPos middle = Lighthouses.at(seed, n);
        var hut = new net.minecraft.world.phys.AABB(middle.getX() + Lighthouses.HUT_X0, pos.getY() - 4, middle.getZ() + Lighthouses.HUT_Z0,
                middle.getX() + Lighthouses.HUT_X1 + 1, pos.getY() + 5, middle.getZ() + Lighthouses.HUT_Z1 + 1);
        List<Integer> hung = new ArrayList<>();
        for (var frame : level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class, hut)) {
            var item = frame.getItem();
            if (item.isEmpty()) continue;
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
            int kind = java.util.Arrays.asList(Lighthouses.TITHE).indexOf(id);
            hung.add(kind);
        }
        hung.sort(null);
        if (!hung.equals(Lighthouses.puzzle(seed, n).answer())) return false;
        solve(level, n, pos);
        return true;
    }

    // ---------------------------------------------------------------- a moment later

    private record Later(long due, Runnable task) {}

    private static final List<Later> LATER = new ArrayList<>();
    private static long ticks;

    /** Does something some ticks from now (a player washed back to the pond's bank, the frames checked after one's hung). */
    public static void later(int delay, Runnable task) {
        LATER.add(new Later(ticks + delay, task));
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        ticks++;
        if (ticks % FOG_BELL_EVERY == 0) ringFogBell(event.getServer().overworld());
        if (LATER.isEmpty()) return;
        List<Later> due = LATER.stream().filter(task -> task.due() <= ticks).toList();
        LATER.removeAll(due);
        for (Later task : due) task.task().run();
    }

    /** How often the Third's fog bell rings on the swell, in ticks. */
    private static final int FOG_BELL_EVERY = 110;

    /**
     * Oren's fog bell, on its buoy off the Third's landing (world/ThirdLightPiece), rung on the swell while a player's near
     * enough for its chunk to tick, loud enough to steer for through the fog round her.
     */
    private static void ringFogBell(ServerLevel level) {
        long seed = level.getSeed();
        int[] buoy = dev.adrift.world.ThirdLight.buoy(Lighthouses.islandSeed(seed, 2));
        BlockPos column = Lighthouses.at(seed, 2).offset(buoy[0], 0, buoy[1]);
        if (!level.isLoaded(column) || !level.shouldTickBlocksAt(column)) return;
        BlockPos bell = column.atY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()) - 1);
        if (!(level.getBlockState(bell).getBlock() instanceof net.minecraft.world.level.block.BellBlock block)) return;
        block.attemptToRing(level, bell, net.minecraft.core.Direction.SOUTH);
        level.playSound(null, bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 5.0F, 0.75F);
    }

    /** Something hung in an item frame: the Eighth's tithe checked, a tick later, once it's in. */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onFrameUsed(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel() instanceof ServerLevel level && event.getTarget() instanceof net.minecraft.world.entity.decoration.ItemFrame frame) {
            BlockPos at = frame.blockPosition();
            later(1, () -> tithe(level, at));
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

    /**
     * Each light's lamp and vault as the story has them (lit, solved), set on its island when its chunks load (and by
     * story/Journey for those loaded): they only differ when the story was set by an operator's command, a journey to
     * a later stage (or back to an earlier one).
     */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onChunkLoad(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        var chunk = event.getChunk().getPos();
        long seed = level.getSeed();
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            BlockPos middle = Lighthouses.at(seed, n), vault = middle.offset(Lighthouses.VAULT.getX(), 0, Lighthouses.VAULT.getZ());
            int[] gen = dev.adrift.world.SecondLight.generator();
            BlockPos engine = middle.offset(gen[0], 0, gen[1]);
            if (net.minecraft.world.level.ChunkPos.containing(middle).equals(chunk) || net.minecraft.world.level.ChunkPos.containing(vault).equals(chunk)
                    || n == 1 && net.minecraft.world.level.ChunkPos.containing(engine).equals(chunk)) {
                int light = n;
                later(1, () -> sync(level, light));
            }
        }
    }

    /** Light n's lamp lit and its vault open as the story has them, as far as their chunks are loaded. */
    public static void sync(ServerLevel level, int n) {
        LightsState state = LightsState.get(level.getServer());
        BlockPos middle = Lighthouses.at(level.getSeed(), n);
        if (level.hasChunkAt(middle)) {
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, middle.getX(), middle.getZ());
            BlockPos lamp = find(level, middle, top, ModRegistry.LIGHTHOUSE_LAMP.get());
            if (lamp != null && level.getBlockState(lamp).getValue(LighthouseLampBlock.LIT) != state.lit(n)) {
                // An oil lamp lit by the story has its oil; put out by it (a journey back), it's dry again.
                BlockState burning = level.getBlockState(lamp).setValue(LighthouseLampBlock.LIT, state.lit(n));
                if (burning.getValue(LighthouseLampBlock.OIL)) burning = burning.setValue(LighthouseLampBlock.FUELLED, state.lit(n));
                level.setBlock(lamp, burning, Block.UPDATE_ALL);
            }
        }
        BlockPos column = middle.offset(Lighthouses.VAULT.getX(), 0, Lighthouses.VAULT.getZ());
        if (level.hasChunkAt(column)) {
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
            BlockPos vault = find(level, column, top, ModRegistry.KEEPER_VAULT.get());
            if (vault != null && level.getBlockState(vault).getValue(KeeperVaultBlock.LOCKED) == state.solved(n)) {
                level.setBlock(vault, level.getBlockState(vault).setValue(KeeperVaultBlock.LOCKED, !state.solved(n)), Block.UPDATE_ALL);
            }
        }
        // The Second's generator: running if the story has her powered, salted up again if it was running and the story
        // went back before it (a journey to an earlier stage).
        int[] gen = dev.adrift.world.SecondLight.generator();
        BlockPos engine = middle.offset(gen[0], 0, gen[1]);
        if (n == 1 && level.hasChunkAt(engine)) {
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, engine.getX(), engine.getZ());
            BlockPos at = find(level, engine, top, ModRegistry.STATION_GENERATOR.get());
            if (at != null) {
                BlockState generator = level.getBlockState(at);
                boolean running = generator.getValue(StationGeneratorBlock.RUNNING);
                if (running != state.powered(n)) {
                    level.setBlock(at, generator.setValue(StationGeneratorBlock.RUNNING, !running).setValue(StationGeneratorBlock.SALT, running ? 3 : 0)
                            .setValue(StationGeneratorBlock.CELL, !running), Block.UPDATE_ALL);
                }
            }
        }
    }

    /** Whether the light a lamp belongs to has its current (its generator running again, or the light lit already). */
    static boolean powered(ServerLevel level, BlockPos pos) {
        int n = Lighthouses.near(level.getSeed(), pos);
        return n < 0 || LightsState.get(level.getServer()).powered(n);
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
