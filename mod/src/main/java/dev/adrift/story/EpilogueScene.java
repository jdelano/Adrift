package dev.adrift.story;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * The epilogue's scene (John's calls: the closing cutscene, made in Minecraft; and its panorama a vast valley emerging
 * from the receding water, plant life spreading across a vast plain, with no hill closing it in): a plain the sea
 * drowned, built in blocks in the epilogue's own dimension, around {@code origin}. At first the sea fills it to
 * {@link #SEA}, only the Rise's island above the water with the survivors on it. The plain lies just under the sea far
 * out and slopes gently down to a river winding along its middle, so as the water goes down a layer at a time
 * ({@link #drainStep}) the far plain emerges first, and the shore moves in across it toward the river, leaving lakes in
 * its hollows. Then, as the camera pans across it, the years pass: plant life spreads out from the Rise, along the river
 * first and on across the whole plain ({@link #years}): grass and meadows of flowers, lone trees and groves, and villages
 * and a town by the river.
 *
 * <p>It's built far past what the camera can see, and the dimension beyond it is a grass plain level with the sea's top
 * (its generator's), so no edge of it shows. Coordinates here are relative to the origin: x runs along the valley (the
 * camera pans toward +x), z across it (north is -z), y is height.
 */
final class EpilogueScene {
    static final int SEA = 56, RIVER = 41, X0 = -230, X1 = 460, Z0 = -260, Z1 = 90;
    private static final int WIDTH = X1 - X0 + 1, DEPTH = Z1 - Z0 + 1;
    /** Half the river's width; and how far in from the scene's edges its plain rises to meet the land beyond. */
    private static final double HALF = 4.5, RIM = 56;
    /** How far the years' greening has reached (see {@link #greening}) when the pan is nearly over. */
    private static final double REACH = 430;
    /** The Rise: its middle, and the height of its flat top. */
    static final int ISLAND_X = 10, ISLAND_Z = -30, ISLAND_TOP = 71;
    /** Where villages are built (x along the valley), the last being the town. */
    static final int[] SITES = {52, 104, 152, 204};
    /** The lakes the sea leaves in the plain's hollows: their middles and sizes (the water's height worked out). */
    private static final Lake[] LAKES = lakes(new int[][] {{70, -78, 17}, {168, -112, 24}, {-62, -104, 21}, {268, -72, 15}, {345, -135, 28},
            {22, -172, 26}, {-150, -40, 18}});
    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), WATER = Blocks.WATER.defaultBlockState();
    /** setBlock's flags: send to clients, and no neighbour shape updates (so the water never flows). */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    private final BlockPos origin;
    /** Each column's ground, and the height its water stays at once the sea's gone (the river's, a lake's, or none). */
    private final int[] grounds = new int[WIDTH * DEPTH], kept = new int[WIDTH * DEPTH];
    /** The columns, and the trees' places, in the order the years green them (see {@link #greening}), and how far each has got. */
    private final long[] order;
    private final long[] trees;
    private int greened, grown;
    /** The chunks not yet built, and whether the whole scene is. */
    private java.util.ArrayDeque<net.minecraft.world.level.ChunkPos> unbuilt;
    private boolean builtAll;
    /** The next layer of water to drain, from the sea's top down, and the slice of it next. */
    int drainLayer = SEA;
    private int drainSlice;
    /** What's waiting to be built, a part a tick (see {@link #work}). */
    private final java.util.ArrayDeque<Runnable> pending = new java.util.ArrayDeque<>();
    private int sitesBuilt;

    EpilogueScene(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
        order = new long[WIDTH * DEPTH];
        for (int c = 0; c < WIDTH * DEPTH; c++) {
            int x = X0 + c % WIDTH, z = Z0 + c / WIDTH;
            grounds[c] = shape(x, z);
            Lake lake = lake(x, z, 1);
            kept[c] = fromRiver(x, z) < HALF ? RIVER : lake != null ? lake.level : Integer.MIN_VALUE;
            order[c] = (long) (greening(x, z) * 8) << 32 | c;
        }
        java.util.Arrays.sort(order);
        // Trees: one in some of the plain's five-block cells, few in its meadows and many in its groves.
        List<Long> placed = new ArrayList<>();
        RandomSource random = RandomSource.create(1234);
        for (int x = X0 + 4; x < X1 - 4; x += 5) {
            for (int z = Z0 + 4; z < Z1 - 4; z += 5) {
                int tx = x + random.nextInt(4), tz = z + random.nextInt(4);
                double grove = soft(tx, tz, 38, 10);
                float chance = grove > 0.62 ? 0.9F : grove > 0.52 ? 0.35F : 0.09F;
                if (random.nextFloat() < chance && treeAllowed(tx, tz)) placed.add((long) (greening(tx, tz) * 8) << 32 | index(tx, tz));
            }
        }
        trees = placed.stream().mapToLong(Long::longValue).sorted().toArray();
    }

    // ---------------------------------------------------------------- the shape of it

    /** A lake: its middle, its size (its shore wavering round it), and its water's height. */
    private record Lake(int x, int z, double size, int salt, int level) {
        /** How far out a place is, toward its shore: under 1 in the lake. */
        double out(int px, int pz) {
            double dx = px - x, dz = pz - z, angle = Math.atan2(dz, dx);
            return Math.sqrt(dx * dx + dz * dz) / (size * (1 + 0.22 * Math.sin(3 * angle + salt) + 0.12 * Math.sin(5 * angle + 2 * salt)));
        }
    }

    /** The lakes, each one's water a block below the lowest of the plain round it, so it never stands higher than its banks. */
    private static Lake[] lakes(int[][] places) {
        Lake[] lakes = new Lake[places.length];
        for (int i = 0; i < places.length; i++) {
            Lake shape = new Lake(places[i][0], places[i][1], places[i][2], i, 0);
            double lowest = Double.MAX_VALUE;
            for (int k = 0; k < 96; k++) {
                double angle = k / 96.0 * Math.PI * 2;
                double radius = shape.size * (1 + 0.22 * Math.sin(3 * angle + i) + 0.12 * Math.sin(5 * angle + 2 * i));
                for (double reach : new double[] {1.0, 1.08, 1.16, 1.25}) {
                    lowest = Math.min(lowest, plain(shape.x + Math.cos(angle) * radius * reach, shape.z + Math.sin(angle) * radius * reach));
                }
            }
            lakes[i] = new Lake(shape.x, shape.z, shape.size, i, (int) Math.floor(lowest) - 1);
        }
        return lakes;
    }

    /** The lake a place is in (within its shore times reach), if any. */
    private static Lake lake(int x, int z, double reach) {
        for (Lake lake : LAKES) if (Math.abs(x - lake.x) < lake.size * 1.6 && Math.abs(z - lake.z) < lake.size * 1.6 && lake.out(x, z) < reach) return lake;
        return null;
    }

    /** Where the river winds: its middle across the valley at x. */
    static double riverZ(double x) {
        return 12 + 14 * Math.sin(x / 37.0) + 7 * Math.sin(x / 17.0 + 1);
    }

    static double fromRiver(double x, double z) {
        return Math.abs(z - riverZ(x));
    }

    /**
     * The plain, before its lakes and the Rise: the river's bed, and from its banks the ground rising slowly, by less and
     * less, to just under the sea's top far out, in low swells; and near the scene's edges, up to meet the land beyond.
     */
    private static double plain(double x, double z) {
        double d = fromRiver(x, z);
        if (d < HALF) return RIVER - 3;
        double away = d - HALF;
        double swell = 1.1 * Math.sin(x / 27.0 + 1.1 * Math.sin(z / 43.0)) * Math.cos(z / 23.0 - x / 61.0)
                + 0.7 * Math.sin((x + z) / 19.0) * Math.sin((x - z) / 31.0);
        double h = RIVER + 1 + 13 * (1 - Math.exp(-away / 85.0)) + swell * Math.min(1, away / 10.0);
        // Two blocks under the sea at least, so no shoal breaks the water before it begins to fall.
        if (h > SEA - 2.5) h = SEA - 2.5 + (h - (SEA - 2.5)) * 0.3;
        double edge = Math.min(Math.min(x - X0, X1 - x), Math.min(z - Z0, Z1 - z));
        if (edge < RIM) {
            double t = 1 - Math.max(0, edge) / RIM;
            h += (SEA - 1 - h) * t * t * (3 - 2 * t);
        }
        return h;
    }

    /** The ground's top at x, z: the plain, its lakes' beds, and the Rise. */
    static int shape(int x, int z) {
        double h = plain(x, z);
        Lake lake = lake(x, z, 1);
        if (lake != null) h = Math.min(h, lake.level - 1 - 3 * (1 - lake.out(x, z)));
        double r2 = (x - ISLAND_X) * (x - ISLAND_X) + (z - ISLAND_Z) * (z - ISLAND_Z);
        h = Math.max(h, r2 <= 25 ? ISLAND_TOP : ISLAND_TOP + 25 / 40.0 - r2 / 40.0);
        return (int) Math.floor(h);
    }

    private static int index(int x, int z) {
        return (z - Z0) * WIDTH + (x - X0);
    }

    private static boolean inside(int x, int z) {
        return x >= X0 && x <= X1 && z >= Z0 && z <= Z1;
    }

    /** The ground's top at x, z (worked out once for the scene's columns). */
    int ground(int x, int z) {
        return inside(x, z) ? grounds[index(x, z)] : shape(x, z);
    }

    /** Whether a column's ground lies under water once the sea's gone (the river's or a lake's). */
    private boolean wet(int x, int z) {
        return inside(x, z) && kept[index(x, z)] >= grounds[index(x, z)];
    }

    /**
     * When the years green a place (in blocks of the greening's reach): out from the Rise, where the survivors stand, along
     * the river sooner than away from it, its edge ragged.
     */
    private static double greening(int x, int z) {
        double fromRise = Math.sqrt((x - ISLAND_X) * (double) (x - ISLAND_X) + (z - ISLAND_Z) * (double) (z - ISLAND_Z));
        return fromRise + 0.45 * fromRiver(x, z) + 26 * soft(x, z, 11, 9) + 6 * roll(x, z, 8);
    }

    private static long hash(int x, int z) {
        long h = x * 3129871L ^ z * 116129781L;
        return h * h * 42317861L + h * 11L;
    }

    private static float roll(int x, int z, int salt) {
        return (float) ((hash(x + salt * 7919, z - salt * 104729) >>> 16 & 0xFFFF) / 65536.0);
    }

    /** Smooth noise from 0 to 1, changing over about {@code scale} blocks. */
    private static double soft(double x, double z, double scale, int salt) {
        double fx = x / scale, fz = z / scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double north = roll(ix, iz, salt) + (roll(ix + 1, iz, salt) - roll(ix, iz, salt)) * tx;
        double south = roll(ix, iz + 1, salt) + (roll(ix + 1, iz + 1, salt) - roll(ix, iz + 1, salt)) * tx;
        return north + (south - north) * tz;
    }

    private static int siteZ(int site, boolean north) {
        return (int) Math.round(riverZ(SITES[site]) + (north ? -17 : 15));
    }

    private boolean treeAllowed(int x, int z) {
        if (fromRiver(x, z) < 8 || !inside(x, z) || lake(x, z, 1.2) != null) return false;
        int g = ground(x, z);
        if (g >= SEA || g < RIVER + 1) return false;
        if ((x - ISLAND_X) * (x - ISLAND_X) + (z - ISLAND_Z) * (z - ISLAND_Z) < 64) return false;
        for (int site = 0; site < SITES.length; site++) {
            int reach = site == SITES.length - 1 ? 22 : 15;
            for (boolean north : new boolean[] {true, false}) {
                int dx = x - SITES[site], dz = z - siteZ(site, north);
                if (dx * dx + dz * dz < reach * reach) return false;
            }
            if (Math.abs(x - SITES[site]) < 4) return false;
        }
        return true;
    }

    private BlockPos at(int x, int y, int z) {
        return origin.offset(x, y, z);
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(at(x, y, z), state, FLAGS);
    }

    private BlockState get(int x, int y, int z) {
        return level.getBlockState(at(x, y, z));
    }

    // ---------------------------------------------------------------- building it, drowned

    /** The chunks the scene covers (for keeping them loaded while it plays). */
    List<net.minecraft.world.level.ChunkPos> chunks() {
        List<net.minecraft.world.level.ChunkPos> chunks = new ArrayList<>();
        for (int cx = (origin.getX() + X0) >> 4; cx <= (origin.getX() + X1) >> 4; cx++) {
            for (int cz = (origin.getZ() + Z0) >> 4; cz <= (origin.getZ() + Z1) >> 4; cz++) chunks.add(new net.minecraft.world.level.ChunkPos(cx, cz));
        }
        return chunks;
    }

    /**
     * Builds the scene's chunks the server has loaded (they load in the background, forced), until the time is up
     * (nanoseconds from now), so it never waits for one; whether the whole scene is built.
     */
    boolean buildSome(long budgetNanos) {
        if (unbuilt == null) unbuilt = new java.util.ArrayDeque<>(chunks());
        long end = System.nanoTime() + budgetNanos;
        int passed = 0;
        while (!unbuilt.isEmpty() && passed < unbuilt.size() && System.nanoTime() < end) {
            net.minecraft.world.level.ChunkPos chunk = unbuilt.poll();
            if (level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null) {
                unbuilt.add(chunk);
                passed++;
                continue;
            }
            passed = 0;
            int ox = chunk.getMinBlockX() - origin.getX(), oz = chunk.getMinBlockZ() - origin.getZ();
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) if (inside(ox + dx, oz + dz)) column(ox + dx, oz + dz);
            }
        }
        if (unbuilt.isEmpty() && !builtAll) {
            camp();
            builtAll = true;
        }
        return builtAll;
    }

    private void column(int x, int z) {
        int g = ground(x, z);
        int low = g;
        for (Direction side : Direction.Plane.HORIZONTAL) low = Math.min(low, ground(x + side.getStepX(), z + side.getStepZ()));
        double d = fromRiver(x, z);
        float r = roll(x, z, 1);
        BlockState top, under;
        if (g >= SEA) {
            top = Blocks.GRASS_BLOCK.defaultBlockState();
            under = Blocks.DIRT.defaultBlockState();
        } else if (d < HALF) {
            top = r < 0.3F ? Blocks.CLAY.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
            under = Blocks.GRAVEL.defaultBlockState();
        } else if (wet(x, z)) {
            top = r < 0.4F ? Blocks.CLAY.defaultBlockState() : r < 0.55F ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
            under = Blocks.SAND.defaultBlockState();
        } else {
            // The old seabed: sand, with flats of clay, and gravel strewn on it.
            double flats = soft(x, z, 21, 14);
            top = r < 0.07F ? Blocks.GRAVEL.defaultBlockState() : flats > 0.7 || flats < 0.24 ? Blocks.CLAY.defaultBlockState()
                    : Blocks.SAND.defaultBlockState();
            under = Blocks.SAND.defaultBlockState();
        }
        // The dimension's own ground (stone, dirt and grass up to the sea's top) lies beneath: only the top few blocks are
        // laid, down the side wherever a neighbour's lower, and the Rise's stone above it.
        int from = g < SEA ? Math.min(g - 2, low + 1) : Math.min(SEA + 1, g - 2);
        for (int y = from; y < g; y++) set(x, y, z, y >= g - 2 || g < SEA ? under : Blocks.STONE.defaultBlockState());
        set(x, g, z, top);
        for (int y = g + 1; y <= SEA; y++) set(x, y, z, WATER);
        // The Rise, above the sea all along, has grass and a few trees of its own.
        if (g >= SEA && g < SEA + 12 && roll(x, z, 2) < 0.015F && (x - ISLAND_X) * (x - ISLAND_X) + (z - ISLAND_Z) * (z - ISLAND_Z) > 49) {
            tree(x, g + 1, z, roll(x, z, 3));
        } else if (g >= SEA && roll(x, z, 4) < 0.25F) {
            set(x, g + 1, z, Blocks.SHORT_GRASS.defaultBlockState());
        }
    }

    /** The survivors' camp on the Rise's top: its fire, two tents, and its signal fires (lit: it's over). */
    private void camp() {
        int y = ISLAND_TOP + 1;
        set(ISLAND_X, y, ISLAND_Z - 3, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        for (int[] tent : new int[][] {{-4, -4}, {4, -4}}) {
            for (int dz = 0; dz < 3; dz++) {
                set(ISLAND_X + tent[0] - 1, y, ISLAND_Z + tent[1] - dz, Blocks.WHITE_WOOL.defaultBlockState());
                set(ISLAND_X + tent[0] + 1, y, ISLAND_Z + tent[1] - dz, Blocks.WHITE_WOOL.defaultBlockState());
                set(ISLAND_X + tent[0], y + 1, ISLAND_Z + tent[1] - dz, Blocks.WHITE_WOOL.defaultBlockState());
            }
        }
        for (int[] post : new int[][] {{-5, 3}, {5, 3}}) {
            set(ISLAND_X + post[0], y, ISLAND_Z + post[1], Blocks.STONE_BRICK_WALL.defaultBlockState());
            set(ISLAND_X + post[0], y + 1, ISLAND_Z + post[1], Blocks.HAY_BLOCK.defaultBlockState());
            set(ISLAND_X + post[0], y + 2, ISLAND_Z + post[1], Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true)
                    .setValue(CampfireBlock.SIGNAL_FIRE, true));
        }
    }

    /** Where the survivors and players stand on the Rise: n places in a row, facing south (toward the camera). */
    List<net.minecraft.world.phys.Vec3> standing(int n) {
        List<net.minecraft.world.phys.Vec3> places = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double offset = (i - (n - 1) / 2.0) * 1.15;
            places.add(new net.minecraft.world.phys.Vec3(origin.getX() + ISLAND_X + 0.5 + offset, origin.getY() + ISLAND_TOP + 1,
                    origin.getZ() + ISLAND_Z + 1.5 + Math.abs(offset) * 0.25));
        }
        return places;
    }

    // ---------------------------------------------------------------- the sea going down

    /**
     * Takes away one slice of a layer of the sea (all but the river's and the lakes'), from the top down: a layer in
     * {@code slices} calls, a band across the plain at a time, so the work (and the games' redrawing) is spread evenly;
     * whether any is left to drain.
     */
    boolean drainStep(int slices) {
        if (drainLayer <= RIVER) return false;
        int y = drainLayer, width = (WIDTH + slices - 1) / slices;
        for (int i = drainSlice * width; i < Math.min(WIDTH, (drainSlice + 1) * width); i++) {
            for (int j = 0; j < DEPTH; j++) {
                int c = j * WIDTH + i;
                if (grounds[c] < y && kept[c] < y && get(X0 + i, y, Z0 + j).is(Blocks.WATER)) set(X0 + i, y, Z0 + j, AIR);
            }
        }
        if (++drainSlice >= slices) {
            drainSlice = 0;
            drainLayer--;
        }
        return drainLayer > RIVER;
    }

    /** Does what's waiting to be built (the villages, a part at a time), for up to a few milliseconds a tick. */
    void work() {
        long end = System.nanoTime() + 4_000_000L;
        do {
            Runnable next = pending.poll();
            if (next == null) return;
            next.run();
        } while (System.nanoTime() < end);
    }

    // ---------------------------------------------------------------- years passing

    /**
     * The years, a share {@code f} of the way through: the plant life spreads as far as that, out from the Rise and along
     * the river first (see {@link #greening}): the old seabed greens, with grasses and meadows of flowers (the river's
     * banks stay sand), trees grow a little behind, and the villages the green has passed are built.
     */
    void years(double f) {
        double front = f * REACH;
        while (greened < order.length && (order[greened] >> 32) < front * 8) {
            int c = (int) order[greened++];
            greenColumn(X0 + c % WIDTH, Z0 + c / WIDTH);
        }
        while (grown < trees.length && (trees[grown] >> 32) < (front - 30) * 8) {
            int c = (int) trees[grown++];
            int x = X0 + c % WIDTH, z = Z0 + c / WIDTH;
            tree(x, ground(x, z) + 1, z, roll(x, z, 7));
        }
        while (sitesBuilt < SITES.length && greening(SITES[sitesBuilt], (int) riverZ(SITES[sitesBuilt])) + 40 < front) {
            village(sitesBuilt, sitesBuilt == SITES.length - 1);
            sitesBuilt++;
        }
    }

    private void greenColumn(int x, int z) {
        int g = ground(x, z);
        if (g >= SEA || fromRiver(x, z) < HALF + 1.5 || wet(x, z)) return;
        set(x, g, z, Blocks.GRASS_BLOCK.defaultBlockState());
        set(x, g - 1, z, Blocks.DIRT.defaultBlockState());
        float r = roll(x, z, 5);
        // Meadows here and there, thick with flowers.
        float flowers = 0.025F + 0.16F * (float) Math.max(0, soft(x, z, 17, 12) - 0.56) / 0.44F;
        if (r < 0.26F) {
            set(x, g + 1, z, Blocks.SHORT_GRASS.defaultBlockState());
        } else if (r < 0.29F) {
            set(x, g + 1, z, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
            set(x, g + 2, z, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        } else if (r < 0.29F + flowers) {
            Block[] kinds = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY};
            // Each meadow mostly of one or two kinds.
            set(x, g + 1, z, kinds[(int) ((soft(x, z, 23, 13) * 2 + roll(x, z, 6) * 0.9) * kinds.length / 2.9) % kinds.length].defaultBlockState());
        }
    }

    private void tree(int x, int y, int z, float kind) {
        ResourceKey<ConfiguredFeature<?, ?>> key = kind < 0.68F ? TreeFeatures.OAK : kind < 0.93F ? TreeFeatures.BIRCH : TreeFeatures.FANCY_OAK;
        BlockPos pos = at(x, y, z);
        // A sapling's place: its own block clear of the grass that may stand there.
        level.setBlock(pos, AIR, FLAGS);
        level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).get(key).ifPresent(feature -> feature.value()
                .place(level, level.getChunkSource().getGenerator(), RandomSource.create(hash(x, z)), pos));
    }

    // ---------------------------------------------------------------- villages and the town

    /** A village on both banks at a site, with a bridge between them; the last, a town, bigger, with a bell tower. */
    private void village(int site, boolean town) {
        int x = SITES[site];
        RandomSource random = RandomSource.create(site * 977L + 31);
        pending.add(() -> bridge(x));
        for (boolean north : new boolean[] {true, false}) {
            int z = siteZ(site, north);
            int g = ground(x, z);
            // The square: a path, a lamp, and on the town's north bank, its bell tower.
            pending.add(() -> {
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) flatten(x + dx, z + dz, g, Blocks.DIRT_PATH.defaultBlockState());
                path(x, z, x, (int) Math.round(riverZ(x) + (north ? -4 : 4)), g);
                if (town && north) {
                    tower(x, z, g);
                } else {
                    lamp(x + 2, g + 1, z + 2);
                }
            });
            int houses = town ? 6 : 3;
            for (int i = 0; i < houses; i++) {
                double angle = (i + 0.5) / houses * Math.PI * (town ? 2 : 1) + (north ? Math.PI : 0) + random.nextFloat() * 0.3;
                int distance = town ? 12 + (i % 2) * 4 : 10;
                int hx = x + (int) Math.round(Math.cos(angle) * distance), hz = z - (int) Math.round(Math.sin(angle) * distance * (north ? 1 : -1));
                if (fromRiver(hx, hz) < 9 || Math.abs(hz) > 54) continue;
                Direction door = Math.abs(hx - x) > Math.abs(hz - z) ? (hx > x ? Direction.WEST : Direction.EAST) : (hz > z ? Direction.NORTH : Direction.SOUTH);
                boolean big = town && i % 3 == 0;
                long seed = random.nextLong();
                pending.add(() -> {
                    house(hx, hz, ground(hx, hz), door, RandomSource.create(seed), big);
                    path(x, z, hx, hz, g);
                });
            }
            // A field beside it.
            int fx = x + (north ? -14 : 13), fz = z + (north ? 2 : -3);
            if (fromRiver(fx, fz) > 8) pending.add(() -> field(fx, fz, ground(fx, fz)));
        }
        // People in it.
        long people = random.nextLong();
        pending.add(() -> {
            RandomSource placed = RandomSource.create(people);
            for (int i = 0; i < (town ? 6 : 3); i++) {
                var villager = net.minecraft.world.entity.EntityType.VILLAGER.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
                if (villager == null) continue;
                int vz = siteZ(site, i % 2 == 0);
                villager.snapTo(origin.getX() + x + 0.5 + placed.nextInt(5) - 2, origin.getY() + ground(x, vz) + 1, origin.getZ() + vz + 0.5, placed.nextFloat() * 360, 0);
                villager.addTag(Epilogue.TAG);
                villager.setPersistenceRequired();
                level.addFreshEntity(villager);
            }
        });
    }

    /** Levels a column to height g, its top the given block, cleared above. */
    private void flatten(int x, int z, int g, BlockState top) {
        int was = ground(x, z);
        for (int y = Math.min(was, g) - 2; y < g; y++) set(x, y, z, Blocks.DIRT.defaultBlockState());
        set(x, g, z, top);
        for (int y = g + 1; y <= Math.max(was, g) + 3; y++) set(x, y, z, AIR);
    }

    /** A dirt path from one place to another (straight, along x then z), on the ground as it lies. */
    private void path(int x0, int z0, int x1, int z1, int g) {
        int x = x0, z = z0;
        while (x != x1 || z != z1) {
            if (x != x1) x += Integer.signum(x1 - x);
            else z += Integer.signum(z1 - z);
            if (fromRiver(x, z) < 4) break;
            int top = topSolid(x, z);
            BlockState here = get(x, top, z);
            if (here.is(Blocks.GRASS_BLOCK) || here.is(Blocks.SAND) || here.is(Blocks.DIRT)) {
                set(x, top, z, Blocks.DIRT_PATH.defaultBlockState());
                BlockState above = get(x, top + 1, z);
                if (!above.isAir() && !above.is(Blocks.LANTERN)) {
                    if (above.is(Blocks.TALL_GRASS)) set(x, top + 2, z, AIR);
                    if (above.is(Blocks.SHORT_GRASS) || above.is(Blocks.TALL_GRASS) || above.getBlock() instanceof net.minecraft.world.level.block.FlowerBlock) set(x, top + 1, z, AIR);
                }
            }
        }
    }

    private int topSolid(int x, int z) {
        int g = ground(x, z);
        for (int y = g + 4; y >= g - 4; y--) {
            BlockState state = get(x, y, z);
            if (!state.isAir() && state.isSolid()) return y;
        }
        return g;
    }

    private void lamp(int x, int y, int z) {
        set(x, y, z, Blocks.OAK_FENCE.defaultBlockState());
        set(x, y + 1, z, Blocks.OAK_FENCE.defaultBlockState());
        set(x, y + 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
    }

    /** A bridge of planks across the river at x, railed. */
    private void bridge(int x) {
        int middle = (int) Math.round(riverZ(x));
        for (int z = middle - 6; z <= middle + 6; z++) {
            for (int dx = -1; dx <= 1; dx++) {
                set(x + dx, RIVER + 1, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = RIVER + 2; y <= RIVER + 4; y++) if (!get(x + dx, y, z).is(Blocks.LANTERN)) set(x + dx, y, z, AIR);
            }
            set(x - 2, RIVER + 2, z, Blocks.SPRUCE_FENCE.defaultBlockState());
            set(x + 2, RIVER + 2, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
    }

    /** A field of wheat with a ditch of water down its middle. */
    private void field(int x, int z, int g) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                flatten(x + dx, z + dz, g, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7));
                if (dz == 0) {
                    set(x + dx, g, z + dz, WATER);
                } else {
                    set(x + dx, g + 1, z + dz, ((CropBlock) Blocks.WHEAT).getStateForAge(4 + Math.floorMod(dx + dz, 4)));
                }
            }
        }
    }

    /** A cottage: a floor at g, walls three high (cobblestone footing, logs at the corners, glass windows), a door, a gabled roof. */
    private void house(int cx, int cz, int g, Direction door, RandomSource random, boolean big) {
        int w = big ? 4 : 3, d = big ? 3 : 2;
        boolean alongX = door.getAxis() == Direction.Axis.Z;
        int hw = alongX ? w : d, hd = alongX ? d : w;
        BlockState[][] palettes = {
                {Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.SPRUCE_STAIRS.defaultBlockState(), Blocks.SPRUCE_PLANKS.defaultBlockState()},
                {Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_LOG.defaultBlockState(), Blocks.DARK_OAK_STAIRS.defaultBlockState(), Blocks.DARK_OAK_PLANKS.defaultBlockState()},
                {Blocks.BIRCH_PLANKS.defaultBlockState(), Blocks.BIRCH_LOG.defaultBlockState(), Blocks.STONE_BRICK_STAIRS.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState()},
                {Blocks.WHITE_TERRACOTTA.defaultBlockState(), Blocks.STRIPPED_OAK_LOG.defaultBlockState(), Blocks.BRICK_STAIRS.defaultBlockState(), Blocks.BRICKS.defaultBlockState()}};
        BlockState[] palette = palettes[random.nextInt(palettes.length)];
        BlockState wall = palette[0], corner = palette[1].setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), stair = palette[2], gable = palette[3];
        for (int dx = -hw - 1; dx <= hw + 1; dx++) for (int dz = -hd - 1; dz <= hd + 1; dz++) flatten(cx + dx, cz + dz, g, Blocks.GRASS_BLOCK.defaultBlockState());
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -hd; dz <= hd; dz++) {
                boolean edgeX = Math.abs(dx) == hw, edgeZ = Math.abs(dz) == hd;
                set(cx + dx, g, cz + dz, Blocks.COBBLESTONE.defaultBlockState());
                for (int y = 1; y <= 3; y++) {
                    BlockState state;
                    if (edgeX && edgeZ) state = corner;
                    else if (edgeX || edgeZ) state = y == 1 ? Blocks.COBBLESTONE.defaultBlockState() : y == 2 && (dx + dz) % 2 == 0 ? Blocks.GLASS.defaultBlockState() : wall;
                    else state = AIR;
                    set(cx + dx, g + y, cz + dz, state);
                }
                if (!edgeX && !edgeZ) set(cx + dx, g, cz + dz, palette[3].is(Blocks.STONE_BRICKS) || palette[3].is(Blocks.BRICKS) ? Blocks.SPRUCE_PLANKS.defaultBlockState() : palette[3]);
            }
        }
        // The door, at the middle of the side facing the square.
        int doorX = cx + door.getStepX() * hw, doorZ = cz + door.getStepZ() * hd;
        BlockState doorState = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, door);
        set(doorX, g + 1, doorZ, doorState.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(doorX, g + 2, doorZ, doorState.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(doorX + door.getStepX(), g, doorZ + door.getStepZ(), Blocks.DIRT_PATH.defaultBlockState());
        set(doorX + door.getStepX() + door.getClockWise().getStepX(), g + 1, doorZ + door.getStepZ() + door.getClockWise().getStepZ(),
                Blocks.LANTERN.defaultBlockState());
        // Inside: a bed and a table.
        Direction in = door.getOpposite();
        BlockPos bedFoot = new BlockPos(cx + door.getClockWise().getStepX() * (Math.max(hw, hd) - 1) * (alongX ? 1 : 0),
                g + 1, cz + door.getClockWise().getStepZ() * (Math.max(hw, hd) - 1) * (alongX ? 0 : 1));
        set(bedFoot.getX(), bedFoot.getY(), bedFoot.getZ(), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, in).setValue(BedBlock.PART, BedPart.FOOT));
        set(bedFoot.getX() + in.getStepX(), bedFoot.getY(), bedFoot.getZ() + in.getStepZ(),
                Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, in).setValue(BedBlock.PART, BedPart.HEAD));
        set(cx, g + 3, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // The roof: a gable, its ridge along the house's longer side, overhanging the walls by one; its ends filled.
        boolean ridgeAlongX = hw >= hd;
        int span = ridgeAlongX ? hd : hw, length = ridgeAlongX ? hw : hd;
        for (int k = 0; ; k++) {
            int y = g + 4 + k, near = -span - 1 + k, far = span + 1 - k;
            if (near > far) break;
            for (int along = -length - 1; along <= length + 1; along++) {
                if (near == far) {
                    roof(cx, cz, ridgeAlongX, along, near, y, slab(stair));
                } else {
                    roof(cx, cz, ridgeAlongX, along, near, y, stair.setValue(StairBlock.FACING, ridgeAlongX ? Direction.SOUTH : Direction.EAST)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
                    roof(cx, cz, ridgeAlongX, along, far, y, stair.setValue(StairBlock.FACING, ridgeAlongX ? Direction.NORTH : Direction.WEST)
                            .setValue(StairBlock.HALF, Half.BOTTOM));
                }
            }
            for (int across = near + 1; across < far; across++) {
                roof(cx, cz, ridgeAlongX, -length, across, y, gable);
                roof(cx, cz, ridgeAlongX, length, across, y, gable);
            }
            if (near == far) break;
        }
    }

    /** A block of a roof, at a place along its ridge and across it. */
    private void roof(int cx, int cz, boolean ridgeAlongX, int along, int across, int y, BlockState state) {
        if (ridgeAlongX) set(cx + along, y, cz + across, state);
        else set(cx + across, y, cz + along, state);
    }

    private static BlockState slab(BlockState stair) {
        Block block = stair.is(Blocks.SPRUCE_STAIRS) ? Blocks.SPRUCE_SLAB : stair.is(Blocks.DARK_OAK_STAIRS) ? Blocks.DARK_OAK_SLAB
                : stair.is(Blocks.STONE_BRICK_STAIRS) ? Blocks.STONE_BRICK_SLAB : Blocks.BRICK_SLAB;
        return block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    /** The town's bell tower: stone, five across and fourteen high, with its bell in an open top under a pyramid roof. */
    private void tower(int x, int z, int g) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2, corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                for (int y = 1; y <= 14; y++) {
                    boolean open = y >= 11 && y <= 13 && edge && !corner;
                    boolean window = y % 4 == 2 && edge && !corner && (dx == 0 || dz == 0);
                    set(x + dx, g + y, z + dz, !edge || open ? AIR : window ? Blocks.GLASS.defaultBlockState()
                            : corner ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                }
                set(x + dx, g + 10, z + dz, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        set(x, g + 13, z, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
                net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        for (int k = 0; k < 3; k++) {
            int r = 3 - k;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) set(x + dx, g + 14 + k, z + dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
            }
        }
        set(x, g + 17, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
        set(x, g + 18, z, Blocks.LIGHTNING_ROD.defaultBlockState());
    }
}
