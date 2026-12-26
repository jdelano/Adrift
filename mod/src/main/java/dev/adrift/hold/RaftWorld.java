package dev.adrift.hold;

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

    /** How fast the current carries an unanchored raft, in blocks a tick (0.6 blocks a second). */
    public static final double CURRENT_SPEED = 0.03;

    /**
     * Where the ocean's current carries an unanchored raft this tick. It flows one way in each world (from the seed),
     * and slowly swings a little either side of it over a few in-game days.
     */
    public static Vec3 current(net.minecraft.world.level.Level level) {
        if (!(level instanceof ServerLevel server)) return Vec3.ZERO;
        double base = (server.getSeed() & 0xFFFF) / 65536.0 * Math.PI * 2;
        double angle = base + 0.6 * Math.sin(server.getGameTime() / 72000.0 * Math.PI * 2);
        return new Vec3(Math.cos(angle) * CURRENT_SPEED, 0, Math.sin(angle) * CURRENT_SPEED);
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
        BlockPos spawn = ocean.getRespawnData().pos();
        int surface = ocean.getMinY();
        for (int y = ocean.getMaxY(); y > ocean.getMinY(); y--) {
            if (!ocean.getFluidState(new BlockPos(spawn.getX(), y, spawn.getZ())).isEmpty()) {
                surface = y;
                break;
            }
        }
        ocean.getChunk(spawn.getX() >> 4, spawn.getZ() >> 4);
        RaftEntity ship = new RaftEntity(ModRegistry.RAFT.get(), ocean);
        ship.setRaft(0);
        ship.snapTo(spawn.getX() + 0.5, surface + 1, spawn.getZ() + 0.5, 0, 0);
        ocean.addFreshEntity(ship);
        rafts.add(new Raft(0, ship.position()));
        setDirty();
        Adrift.LOGGER.info("Launched the first raft at {}", ship.position());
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
        Vec3 at = world.rafts.getFirst().lastSeen();
        player.teleportTo(server.overworld(), at.x, at.y + 1, at.z, Set.of(), player.getYRot(), player.getXRot(), false);
        world.boarding.put(player.getUUID(), HOLD_AT_MOST);
        world.boarded.remove(player.getUUID());
    }

    /** A boarding player's game has loaded the world and has the deck: hold them there a little longer, then let go. */
    public static void boarded(ServerPlayer player) {
        RaftWorld world = get(player.level().getServer());
        if (world.boarding.containsKey(player.getUUID())) world.boarded.add(player.getUUID());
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
            player.teleportTo(level, at.x, at.y + 1, at.z, Set.of(), player.getYRot(), player.getXRot(), false);
            player.resetFallDistance();
        }
    }
}
