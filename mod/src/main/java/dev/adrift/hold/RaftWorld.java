package dev.adrift.hold;

import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.adrift.Adrift;
import dev.adrift.raft.RaftEntity;
import dev.adrift.registry.ModRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * The world's rafts: where each one's hold is and where its ship was last seen. A new world starts with one raft, a 3x3
 * core of planks nothing can break, afloat at the world's spawn; everyone joins it, and comes back to it when they die.
 * Every raft's hold stays loaded, so its machines keep running wherever its players are.
 */
public final class RaftWorld extends SavedData {
    /** A raft: its number (which places its hold) and where its ship was last seen, to find it again. */
    public record Raft(int id, Vec3 lastSeen) {
        static final Codec<Raft> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("id").forGetter(Raft::id),
                Vec3.CODEC.fieldOf("last_seen").forGetter(Raft::lastSeen)
        ).apply(instance, Raft::new));
    }

    private static final Codec<RaftWorld> CODEC = Raft.CODEC.listOf().fieldOf("rafts").codec().xmap(RaftWorld::new, world -> world.rafts);
    private static final SavedDataType<RaftWorld> TYPE = new SavedDataType<>(Adrift.id("rafts"), RaftWorld::new, CODEC);
    /** Keeps every raft's hold loaded and ticking. */
    public static final TicketController TICKETS = new TicketController(Adrift.id("hold"));
    private static final String ABOARD = "adrift.aboard";
    /**
     * How long a boarding player is held on the deck once the ship is sailing and their game has the deck (it says so:
     * RaftNet.Boarded), in ticks: a second, for the server's last word on where they stand to reach them.
     */
    private static final int HOLD_ON_DECK = 20;
    /** The longest a player is held, whatever happens: a minute. */
    private static final int HOLD_AT_MOST = 1200;

    private final List<Raft> rafts;
    /** The ships under sail right now, by raft. Not saved: each ship registers itself as it ticks. */
    private final Map<Integer, RaftEntity> ships = new HashMap<>();
    /** Players waiting to be put on the deck, with how many ticks they'll wait. Not saved. */
    private final Map<java.util.UUID, Integer> boarding = new HashMap<>();
    /** Boarding players whose game has loaded the world and the deck. */
    private final java.util.Set<java.util.UUID> boarded = new java.util.HashSet<>();
    /**
     * When each player's game last said it had the deck (the server tick). A game says so once per joining or
     * respawning, and that can come before the server starts holding the player, or before a second hold starts (a
     * mod's own respawn handling, such as a grave mod's, can send a player aboard twice): either way it counts.
     */
    private final Map<java.util.UUID, Integer> boardedAt = new HashMap<>();

    private RaftWorld() {
        this(List.of());
    }

    private RaftWorld(List<Raft> rafts) {
        this.rafts = new ArrayList<>(rafts);
    }

    public static RaftWorld get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterTicketControllersEvent event) -> event.register(TICKETS));
        gameBus.addListener(RaftWorld::onServerStarted);
        gameBus.addListener(RaftWorld::onLoggedIn);
        gameBus.addListener(RaftWorld::onRespawn);
        gameBus.addListener(RaftWorld::onServerTick);
    }

    // ---------------------------------------------------------------- the current

    /**
     * Where the ocean's current carries an unanchored raft this tick: world/Current, from the seed, as the islands'
     * drift lane is.
     */
    public static Vec3 current(net.minecraft.world.level.Level level) {
        if (!(level instanceof ServerLevel server)) return Vec3.ZERO;
        return dev.adrift.world.Current.at(server.getSeed(), server.getGameTime());
    }

    // ---------------------------------------------------------------- the ships

    /** The first raft's ship, if it's under sail (loaded) right now. */
    public RaftEntity firstShip() {
        RaftEntity ship = ships.get(0);
        return ship == null || ship.isRemoved() ? null : ship;
    }

    /** A ship says it's sailing (each tick), so its hold can find it. */
    public void shipAlive(RaftEntity ship) {
        ships.put(ship.raft(), ship);
    }

    public void shipGone(RaftEntity ship) {
        ships.remove(ship.raft(), ship);
    }

    /** The ship of the raft whose hold holds {@code holdPos}, if it's sailing right now. */
    public @Nullable RaftEntity shipFor(BlockPos holdPos) {
        int raft = Hold.raftAt(holdPos);
        if (raft < 0) return null;
        RaftEntity ship = ships.get(raft);
        return ship != null && !ship.isRemoved() ? ship : null;
    }

    public void seen(RaftEntity ship) {
        for (int i = 0; i < rafts.size(); i++) {
            if (rafts.get(i).id() == ship.raft() && !rafts.get(i).lastSeen().equals(ship.position())) {
                rafts.set(i, new Raft(ship.raft(), ship.position()));
                setDirty();
            }
        }
    }

    // ---------------------------------------------------------------- events

    private static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel hold = server.getLevel(Hold.HOLD);
        if (hold == null) {
            Adrift.LOGGER.error("The hold dimension is missing; rafts can't sail");
            return;
        }
        RaftWorld world = get(server);
        if (world.rafts.isEmpty()) world.launch(server, hold);
        for (Raft raft : world.rafts) keepLoaded(hold, Hold.origin(raft.id()));
    }

    /** Makes the first raft: its core in the hold, its ship at the world's spawn. */
    private void launch(MinecraftServer server, ServerLevel hold) {
        BlockPos origin = Hold.origin(0);
        keepLoaded(hold, origin);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) hold.setBlock(origin.offset(dx, 0, dz), ModRegistry.RAFT_CORE.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        ServerLevel ocean = server.overworld();
        // Health comes back slowly on its own in Adrift, not from a full stomach (see survival/Survival).
        ocean.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.NATURAL_HEALTH_REGENERATION, false, server);
        // Nobody can sleep on the raft yet (beds there are refused until the hammock), so no phantoms for want of sleep.
        ocean.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.SPAWN_PHANTOMS, false, server);
        BlockPos spawn = ocean.getRespawnData().pos();
        BlockPos water = openSea(ocean, spawn);
        BlockPos at;
        if (water != null) {
            // The deck sits in the water's top layer, its top just above the surface, so someone in the sea can climb
            // straight back on.
            at = water;
        } else {
            // No open sea near: the raft sits on the land at spawn, where at least nobody is put inside the ground.
            ocean.getChunk(spawn);
            at = new BlockPos(spawn.getX(), ocean.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()), spawn.getZ());
            Adrift.LOGGER.warn("Found no open sea within {} blocks of the world's spawn: the first raft is on land", SEA_SEARCH);
        }
        RaftEntity ship = new RaftEntity(ModRegistry.RAFT.get(), ocean);
        ship.setRaft(0);
        ship.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        ocean.addFreshEntity(ship);
        // New players' worlds load around the raft, not the land the world chose for its spawn.
        ocean.setRespawnData(LevelData.RespawnData.of(ocean.dimension(), at, 0, 0));
        rafts.add(new Raft(0, ship.position()));
        setDirty();
        Adrift.LOGGER.info("Launched the first raft at {}, {} blocks from the world's spawn, on {}", ship.position(),
                (int) Math.sqrt(at.distSqr(spawn.atY(at.getY()))), ocean.getBlockState(at.below()));
    }

    /** How far from the world's spawn to look for open sea to launch the first raft on, in blocks. */
    private static final int SEA_SEARCH = 6400;

    /**
     * The top water block of open sea nearest to {@code near}: the spot itself if it's open sea, else the nearest
     * ocean on the world's biome map (which generates no chunks), searched there for open water. Null if none.
     */
    static BlockPos openSea(ServerLevel level, BlockPos near) {
        BlockPos here = openWater(level, near.getX(), near.getZ());
        if (here != null) return here;
        var ocean = level.findClosestBiome3d(biome -> biome.is(BiomeTags.IS_OCEAN), near.atY(level.getSeaLevel()), SEA_SEARCH, 32, 64);
        if (ocean == null) return null;
        BlockPos center = ocean.getFirst();
        // The biome map is coarse, and an ocean can hold an island: look around the spot it gave, nearest first.
        for (int r = 0; r <= 96; r += 8) {
            for (int dx = -r; dx <= r; dx += 8) {
                for (int dz = -r; dz <= r; dz += 8) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos found = openWater(level, center.getX() + dx, center.getZ() + dz);
                    if (found != null) return found;
                }
            }
        }
        return null;
    }

    /** How far open sea must reach around the first raft when it's launched, in blocks: room to sail off. */
    private static final int SEA_ROOM = 8;

    /**
     * The top water block at x, z, if the sea around it (17 by 17) is open: an ocean, water at the top, at least 3 deep,
     * the same height throughout, with nothing above it (not ice or land). Else null.
     */
    private static BlockPos openWater(ServerLevel level, int x, int z) {
        // The height of a chunk that isn't loaded reads as the bottom of the world: load (or make) each one first.
        for (int dx = -SEA_ROOM; dx <= SEA_ROOM; dx += 2 * SEA_ROOM) {
            for (int dz = -SEA_ROOM; dz <= SEA_ROOM; dz += 2 * SEA_ROOM) level.getChunk((x + dx) >> 4, (z + dz) >> 4);
        }
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        if (top < level.getSeaLevel() - 2 || !level.getBiome(new BlockPos(x, top, z)).is(BiomeTags.IS_OCEAN)) return null;
        for (int dx = -SEA_ROOM; dx <= SEA_ROOM; dx++) {
            for (int dz = -SEA_ROOM; dz <= SEA_ROOM; dz++) {
                if (level.getHeight(Heightmap.Types.WORLD_SURFACE, x + dx, z + dz) - 1 != top) return null;
                for (int depth = 0; depth < 3; depth++) {
                    BlockPos pos = new BlockPos(x + dx, top - depth, z + dz);
                    if (!level.getBlockState(pos).is(Blocks.WATER)) return null;
                }
            }
        }
        return new BlockPos(x, top, z);
    }

    private static void keepLoaded(ServerLevel hold, BlockPos origin) {
        int reach = (Hold.RADIUS >> 4) + 1;
        for (int cx = (origin.getX() >> 4) - reach; cx <= (origin.getX() >> 4) + reach; cx++) {
            for (int cz = (origin.getZ() >> 4) - reach; cz <= (origin.getZ() >> 4) + reach; cz++) {
                TICKETS.forceChunk(hold, origin, cx, cz, true, false);
            }
        }
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.getPersistentData().getBooleanOr(ABOARD, false)) return;
        player.getPersistentData().putBoolean(ABOARD, true);
        goAboard(player);
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.isEndConquered()) goAboard(player);
    }

    /**
     * Takes a player to where the first raft was last seen (loading the ship there), and puts them on its deck once the
     * ship is sailing and has its blocks: before then there's no deck to stand on, and they'd fall into the sea.
     */
    private static void goAboard(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        RaftWorld world = get(server);
        if (world.rafts.isEmpty()) return;
        Vec3 at = clear(server.overworld(), player, world.rafts.getFirst().lastSeen().add(0, 1, 0));
        player.teleportTo(server.overworld(), at.x, at.y, at.z, Set.of(), player.getYRot(), player.getXRot(), false);
        dev.adrift.Adrift.LOGGER.info("Holding {} on the raft's deck while their game loads", player.getPlainTextName());
        world.boarding.put(player.getUUID(), HOLD_AT_MOST);
        world.boarded.remove(player.getUUID());
        Integer said = world.boardedAt.get(player.getUUID());
        if (said != null && server.getTickCount() - said < 100) world.boarded.add(player.getUUID());
    }

    /**
     * Puts a player on the first raft's deck where it is now (taken there far off: story/Journey) and holds them there,
     * as at joining, until their game has loaded it and says so.
     */
    public static void reboard(ServerPlayer player) {
        RaftWorld world = get(player.level().getServer());
        RaftEntity ship = world.firstShip();
        if (ship == null) return;
        Vec3 at = clear((ServerLevel) ship.level(), player, ship.position().add(0, 1, 0));
        player.teleportTo((ServerLevel) ship.level(), at.x, at.y, at.z, Set.of(), player.getYRot(), player.getXRot(), false);
        player.resetFallDistance();
        world.boarding.put(player.getUUID(), HOLD_AT_MOST);
        world.boarded.remove(player.getUUID());
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new dev.adrift.raft.RaftNet.Reboard());
    }

    /** The top water block at x, z, if the sea around it is open (as for launching the first raft), else null. */
    public static BlockPos openWaterAt(ServerLevel level, int x, int z) {
        return openWater(level, x, z);
    }

    /** A boarding player's game has loaded the world and has the deck: hold them there a little longer, then let go. */
    public static void boarded(ServerPlayer player) {
        RaftWorld world = get(player.level().getServer());
        world.boardedAt.put(player.getUUID(), player.level().getServer().getTickCount());
        if (world.boarding.containsKey(player.getUUID())) world.boarded.add(player.getUUID());
    }

    /**
     * Where to put a player standing at {@code at}: there, or, if they'd be inside blocks there (a raft launched in the
     * wrong place, or something built where the deck should be), on top of the ground above it, so nobody is ever held
     * inside rock.
     */
    private static Vec3 clear(ServerLevel level, ServerPlayer player, Vec3 at) {
        level.getChunk(BlockPos.containing(at));
        if (level.noBlockCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(at))) return at;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
        return new Vec3(at.x, Math.max(at.y, top), at.z);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        RaftWorld world = get(event.getServer());
        if (world.boarding.isEmpty()) return;
        RaftEntity ship = world.ships.get(0);
        boolean sailing = ship != null && !ship.isRemoved() && ship.ready();
        var waiting = world.boarding.entrySet().iterator();
        while (waiting.hasNext()) {
            var entry = waiting.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || entry.getValue() <= 0) {
                if (player != null) dev.adrift.Adrift.LOGGER.info("{} is aboard", player.getPlainTextName());
                world.boarded.remove(entry.getKey());
                waiting.remove();
                continue;
            }
            // Until the ship is sailing and the player's game has loaded and has its deck (a slow computer can take a
            // while, and the raft drifts meanwhile), and for a few seconds after, hold the player where the deck is.
            if (sailing && world.boarded.contains(entry.getKey()) && entry.getValue() > HOLD_ON_DECK) entry.setValue(HOLD_ON_DECK);
            entry.setValue(entry.getValue() - 1);
            Vec3 at = sailing ? ship.position() : world.rafts.getFirst().lastSeen();
            ServerLevel level = sailing ? (ServerLevel) ship.level() : event.getServer().overworld();
            at = clear(level, player, new Vec3(at.x, at.y + 1, at.z));
            player.teleportTo(level, at.x, at.y, at.z, Set.of(), player.getYRot(), player.getXRot(), false);
            player.resetFallDistance();
        }
    }
}
