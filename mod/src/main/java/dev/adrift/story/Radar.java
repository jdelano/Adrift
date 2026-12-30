package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.world.Current;
import dev.adrift.world.IslandPiece;
import dev.adrift.world.Lighthouses;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The direction finder's radar (John's call: a radar-like screen showing the islands round the raft as blips, all the
 * way round, each marked with how far it is; the one whose beacon it's tuned to glowing brighter, closing on the middle
 * as the raft nears it): what it sees, sent to the screens open on a finder ({@link Scan}). The islands within
 * {@link #REACH}: the small ones, found as the world places them (the same spread, and the same checks: out of the drift
 * lane, clear of a light, sea deep enough), the nine lights' and the Rise; and the station it's tuned to, however far.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Radar {
    /**
     * What a blip is: a small island, a light's island (dark or lit), or the Rise; or a storm (Storms' weather, when it's
     * loaded: {@link #STORM} plus {@code raft/Weather}'s kind, its station its radius in blocks).
     */
    public static final int ISLAND = 0, LIGHT = 1, LIT = 2, RISE = 3, STORM = 10;
    /** How far it sees, at most (its widest range). */
    public static final int REACH = 2000;
    /** How many of the small islands not yet worked out it works out a scan (each asks the terrain how deep the sea is). */
    private static final int NEW_PER_SCAN = 24;
    private static final ResourceKey<StructureSet> ISLANDS = ResourceKey.create(Registries.STRUCTURE_SET, Adrift.id("islands"));
    /** The small islands worked out, by their spread's cell (and the world's seed they're for). */
    private static final Map<Long, Optional<BlockPos>> FOUND = new ConcurrentHashMap<>();
    private static long foundFor;

    private Radar() {}

    /** A blip: where its island is, what it is, and its station's number (or -1). */
    public record Blip(int x, int z, int kind, int station) {
        static final StreamCodec<ByteBuf, Blip> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Blip::x, ByteBufCodecs.VAR_INT, Blip::z,
                ByteBufCodecs.VAR_INT, Blip::kind, ByteBufCodecs.VAR_INT, Blip::station, Blip::new);
    }

    /** A scan, to a screen: where the finder was (for one off a raft), the station tuned to (or -1), and the blips. */
    public record Scan(int x, int z, int tuned, List<Blip> blips) implements CustomPacketPayload {
        public static final Type<Scan> TYPE = new Type<>(Adrift.id("radar_scan"));
        public static final StreamCodec<ByteBuf, Scan> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Scan::x, ByteBufCodecs.VAR_INT, Scan::z,
                ByteBufCodecs.VAR_INT, Scan::tuned, Blip.CODEC.apply(ByteBufCodecs.list()), Scan::blips, Scan::new);

        @Override
        public Type<Scan> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Scan.TYPE, Scan.STREAM_CODEC);
    }

    /** What a finder at {@code from} (on the ocean) sees, tuned to station {@code tuned} (or -1). */
    public static Scan scan(ServerLevel any, BlockPos from, int tuned) {
        ServerLevel overworld = any.getServer().overworld();
        long seed = overworld.getSeed();
        LightsState state = LightsState.get(any.getServer());
        List<Blip> blips = new ArrayList<>();
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            BlockPos at = Lighthouses.at(seed, n);
            if (n == tuned || within(from, at)) blips.add(new Blip(at.getX(), at.getZ(), state.lit(n) ? LIT : LIGHT, n));
        }
        BlockPos rise = Survivors.at(seed);
        if (tuned == Lighthouses.RISE || within(from, rise)) blips.add(new Blip(rise.getX(), rise.getZ(), RISE, Lighthouses.RISE));
        for (BlockPos island : islands(overworld, from)) blips.add(new Blip(island.getX(), island.getZ(), ISLAND, -1));
        // And the storms about (John's call: storms at sea), so a crew can steer round a hurricane.
        for (dev.adrift.raft.Weather.Storm storm : dev.adrift.raft.Weather.storms(overworld)) {
            double dx = storm.x() - from.getX(), dz = storm.z() - from.getZ();
            if (Math.sqrt(dx * dx + dz * dz) - storm.radius() > REACH) continue;
            blips.add(new Blip((int) Math.round(storm.x()), (int) Math.round(storm.z()), STORM + storm.kind(), (int) Math.round(storm.radius())));
        }
        return new Scan(from.getX(), from.getZ(), tuned, blips);
    }

    private static boolean within(BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        return dx * dx + dz * dz <= (double) REACH * REACH;
    }

    /** The small islands within reach that are worked out (the nearest first, a few more each scan). */
    private static List<BlockPos> islands(ServerLevel overworld, BlockPos from) {
        long seed = overworld.getSeed();
        if (foundFor != seed) {
            FOUND.clear();
            foundFor = seed;
        }
        var set = overworld.getServer().registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).get(ISLANDS);
        if (set.isEmpty() || !(set.get().value().placement() instanceof RandomSpreadStructurePlacement placement)) return List.of();
        int spacing = placement.spacing();
        int x0 = Math.floorDiv((from.getX() - REACH) >> 4, spacing), x1 = Math.floorDiv((from.getX() + REACH) >> 4, spacing);
        int z0 = Math.floorDiv((from.getZ() - REACH) >> 4, spacing), z1 = Math.floorDiv((from.getZ() + REACH) >> 4, spacing);
        List<long[]> cells = new ArrayList<>();
        for (int rx = x0; rx <= x1; rx++) {
            for (int rz = z0; rz <= z1; rz++) {
                double cx = (rx + 0.5) * spacing * 16 - from.getX(), cz = (rz + 0.5) * spacing * 16 - from.getZ();
                cells.add(new long[] {rx, rz, (long) (cx * cx + cz * cz)});
            }
        }
        cells.sort(Comparator.comparingLong(cell -> cell[2]));
        List<BlockPos> islands = new ArrayList<>();
        int worked = 0;
        for (long[] cell : cells) {
            long key = cell[0] << 32 ^ (cell[1] & 0xFFFFFFFFL);
            Optional<BlockPos> island = FOUND.get(key);
            if (island == null) {
                if (worked++ >= NEW_PER_SCAN) continue;
                island = island(overworld, placement, seed, (int) cell[0] * spacing, (int) cell[1] * spacing);
                FOUND.put(key, island);
            }
            island.filter(at -> within(from, at)).ifPresent(islands::add);
        }
        return islands;
    }

    /**
     * The small island in a spread cell, if one's there: worked out as {@code world/IslandStructure} places it (its
     * chunk from the spread, its spot and size from the structure's own random, the drift lane and the lights kept
     * clear, and sea deep enough under it).
     */
    private static Optional<BlockPos> island(ServerLevel overworld, RandomSpreadStructurePlacement placement, long seed, int chunkX, int chunkZ) {
        ChunkPos chunk = placement.getPotentialStructureChunk(seed, chunkX, chunkZ);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureSeed(seed, chunk.x(), chunk.z());
        int x = chunk.getBlockX(random.nextInt(16)), z = chunk.getBlockZ(random.nextInt(16));
        float a = 6 + random.nextFloat() * 8;
        if (Current.inDriftLane(seed, x, z, a * IslandPiece.SKIRT + 16) || Lighthouses.crowds(seed, x, z)) return Optional.empty();
        var source = overworld.getChunkSource();
        int surface = source.getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, overworld, source.randomState());
        int floor = source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, overworld, source.randomState());
        return surface - 1 - floor < 4 ? Optional.empty() : Optional.of(new BlockPos(x, 0, z));
    }
}
