package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.KeeperLeverBlock;
import dev.adrift.story.LighthouseLampBlock;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
import dev.adrift.story.StationBeaconBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The Third Light, Oren Sallow's station, on her own island ({@link ThirdLight}: John's calls, no two lighthouse islands
 * alike and a chain of things to do on each, from its keeper's logbook). On the high moor north of the rift, her tower in a
 * red and white spiral under a green copper roof, its lamp an oil lamp, dry ({@link LighthouseLampBlock#OIL}: the Tern was
 * bringing the oil), his four levers before its door, and his house of grey stone under a red tiled roof beside it: his
 * bed, his chart table, his chest (the logbook), the station's beacon and his vault. His path runs down to the rift, where
 * the bridge broke when the south half slumped: its two ends stand out over the water at different heights, its span lies
 * fallen just under the water, and rungs climb each cliff. South of the rift his path runs down to the landing, steps cut
 * down the cliff to a stage at the water where the jetty was (its stumps in the water), his boat shed with his note and the
 * empty oil barrels, and off it his fog bell on its buoy (rung on the swell by story/Lights). Round the Tern's wreck on the
 * reef, the casks of oil she put over the side.
 *
 * <p>The chain: his note says the lamp's dry and the bridge is down, and the Tern was bringing the oil; a cask from round her
 * wreck fills the lamp; the lens lights it (and the fog round her lifts: client/ThirdFog); his levers, set as his logbook
 * says, open the vault.
 */
public class ThirdLightPiece extends StructurePiece {
    private final int x, z, water;
    private final long seed;

    public ThirdLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.THIRD_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public ThirdLightPiece(CompoundTag tag) {
        super(ModRegistry.THIRD_LIGHT_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.seed = tag.getLongOr("Seed", 0);
    }

    private static BoundingBox box(int x, int z, int water) {
        int reach = StoryIsland.reach() + 12;
        return new BoundingBox(x - reach, water - 32, z - reach, x + reach, Lighthouses.towerFloor(water) + 22, z + reach);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putLong("Seed", seed);
    }

    private long island() {
        return Lighthouses.islandSeed(seed, 2);
    }

    private int ground(int dx, int dz) {
        return ThirdLight.height(island(), water, dx, dz);
    }

    /** Where the Tern's oil casks lie on the seabed round her (offsets from the tower). */
    public static int[][] casks(long seed, int water) {
        int[] tern = ThirdLight.tern(Lighthouses.islandSeed(seed, 2), water);
        return new int[][] {{tern[0] + 9, tern[1] + 2}, {tern[0] - 3, tern[1] + 9}, {tern[0] - 8, tern[1] - 7}};
    }

    private boolean put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (!chunk.isInside(pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }

    private BlockState flood(int y) {
        return y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        tower(level, chunk);
        house(level, chunk);
        levers(level, chunk);
        int[] edges = ThirdLight.riftEdges(island());
        int north = path(level, chunk, StoryIsland.SUMMIT_RADIUS, water + StoryIsland.SUMMIT, edges[0]);
        int landing = ThirdLight.southShore(island()) - 6;
        int south = path(level, chunk, landing, ground(0, landing), edges[1]);
        bridge(level, chunk, edges, north, south);
        landing(level, chunk, landing, ground(0, landing));
        casks(level, chunk);
    }

    // ---------------------------------------------------------------- the tower

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                // Where round the shaft a block is, of twelve: the spiral climbs a step a course.
                int around = Math.floorMod((int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (2 * Math.PI) * 12), 12);
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    BlockState shaft = up < 2 ? Blocks.STONE_BRICKS.defaultBlockState()
                            : (around + up) / 3 % 2 == 0 ? Blocks.RED_TERRACOTTA.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
                    boolean door = dx == 0 && dz == 2 && up < 2;
                    if (!door) put(level, chunk, dx, y, dz, wall ? shaft : Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, 0, base, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, 0, base + 1, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = base; y <= base + 16; y++) put(level, chunk, 0, y, -1, ladder);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
                if (ring == 3) put(level, chunk, dx, base + 17, dz, railing(dx, dz));
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.OXIDIZED_CUT_COPPER_SLAB.defaultBlockState());
            }
        }
        // His lamp, an oil lamp, dry.
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState().setValue(LighthouseLampBlock.OIL, true));
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static BlockState railing(int dx, int dz) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (Math.abs(dx) == 3) bars = bars.setValue(CrossCollisionBlock.NORTH, dz > -3).setValue(CrossCollisionBlock.SOUTH, dz < 3);
        if (Math.abs(dz) == 3) bars = bars.setValue(CrossCollisionBlock.WEST, dx > -3).setValue(CrossCollisionBlock.EAST, dx < 3);
        return bars;
    }

    /** His four levers before the tower door, west to east, all down (the puzzle's pieces: {@link Lighthouses#puzzle}). */
    private void levers(WorldGenLevel level, BoundingBox chunk) {
        for (Lighthouses.Piece piece : Lighthouses.puzzle(seed, 2).pieces()) {
            put(level, chunk, piece.dx(), ground(piece.dx(), piece.dz()) + 1, piece.dz(),
                    ModRegistry.KEEPER_LEVER.get().defaultBlockState().setValue(KeeperLeverBlock.UP, false));
        }
    }

    // ---------------------------------------------------------------- Oren's house

    /**
     * Oren's house, east of the tower: grey stone on spruce corner posts, a red tiled roof running north and south, a
     * chimney; inside, his bed, his chart table, a shelf, a barrel of the last flour, a lantern, and against the back wall
     * his chest, the station's beacon and his vault.
     */
    private void house(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = -4, z1 = 3;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    put(level, chunk, dx, y, dz, corner ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : wall ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, wall ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
            for (int step = 0; step < 3; step++) {
                put(level, chunk, x0 - 1 + step, floor + 3 + step, dz, Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                put(level, chunk, x1 + 1 - step, floor + 3 + step, dz, Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
            put(level, chunk, (x0 + x1) / 2, floor + 6, dz, Blocks.BRICK_SLAB.defaultBlockState());
        }
        for (int dz : new int[] {z0, z1}) {
            for (int dx = x0 + 1; dx < x1; dx++) put(level, chunk, dx, floor + 4, dz, Blocks.POLISHED_ANDESITE.defaultBlockState());
            put(level, chunk, (x0 + x1) / 2, floor + 5, dz, Blocks.POLISHED_ANDESITE.defaultBlockState());
        }
        for (int y = ground(5, z0 - 1) + 1; y <= floor + 6; y++) put(level, chunk, 5, y, z0 - 1, Blocks.COBBLESTONE.defaultBlockState());
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, x0, floor, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, x0, floor + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState alongZ = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true);
        BlockState alongX = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        put(level, chunk, x0, floor + 1, -2, alongZ);
        put(level, chunk, x0, floor + 1, 2, alongZ);
        put(level, chunk, x1, floor + 1, -3, alongZ);
        put(level, chunk, x1, floor + 1, 2, alongZ);
        put(level, chunk, 6, floor + 1, z0, alongX);
        put(level, chunk, 6, floor + 1, z1, alongX);
        put(level, chunk, 5, floor, -2, Blocks.GRAY_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, 5, floor, -3, Blocks.GRAY_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        put(level, chunk, 5, floor, 2, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        put(level, chunk, 6, floor, 2, Blocks.BOOKSHELF.defaultBlockState());
        if (put(level, chunk, 7, floor, 2, Blocks.BARREL.defaultBlockState())) {
            fill(level, new BlockPos(x + 7, floor, z + 2), List.of(new ItemStack(Items.BREAD, 3), new ItemStack(Items.WHEAT, 4)));
        }
        put(level, chunk, 6, floor, -1, Blocks.GRAY_CARPET.defaultBlockState());
        put(level, chunk, 6, floor, 1, Blocks.GRAY_CARPET.defaultBlockState());
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 2));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 2));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 2));
        }
    }

    // ---------------------------------------------------------------- the paths and the broken bridge

    /**
     * His path along the tower's line, three wide, from one row to another (south down from the summit, or north up from
     * the landing), following the ground but never more than a block up or down a row, built up or cut down where it
     * can't, a stair where it climbs. Returns its height at the far end.
     */
    private int path(WorldGenLevel level, BoundingBox chunk, int from, int height, int to) {
        int dir = Integer.signum(to - from);
        int[] heights = new int[Math.abs(to - from) + 1];
        int h = height;
        for (int i = 0; i < heights.length; i++) {
            int dz = from + i * dir;
            h = i == 0 ? h : Math.max(h - 1, Math.min(h + 1, ground(0, dz)));
            heights[i] = h;
        }
        RandomSource stones = RandomSource.create(seed * 41 + from);
        for (int i = 0; i < heights.length; i++) {
            int dz = from + i * dir, top = heights[i];
            boolean climbsAway = i + 1 < heights.length && heights[i + 1] == top + 1;
            boolean climbsBack = i > 0 && heights[i - 1] == top + 1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int y = ground(dx, dz) + 1; y < top; y++) put(level, chunk, dx, y, dz, Blocks.STONE.defaultBlockState());
                BlockState stone = stones.nextFloat() < 0.3F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
                Direction up = climbsAway ? (dir > 0 ? Direction.SOUTH : Direction.NORTH) : climbsBack ? (dir > 0 ? Direction.NORTH : Direction.SOUTH) : null;
                put(level, chunk, dx, top, dz, up == null ? stone : Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up));
                for (int y = top + 1; y <= top + 4; y++) put(level, chunk, dx, y, dz, flood(y));
            }
        }
        return heights[heights.length - 1];
    }

    /**
     * The bridge, broken where the south half slumped: its ends out over the rift at their two heights, its span fallen
     * just under the water between them (a way across, wading), and rungs up each cliff beside the ends.
     */
    private void bridge(WorldGenLevel level, BoundingBox chunk, int[] edges, int north, int south) {
        int zn = edges[0], zs = edges[1];
        RandomSource wreck = RandomSource.create(seed * 43 + 7);
        for (int dx = -1; dx <= 1; dx++) {
            // The ends: planks out from each side, the north one broken short at its east corner.
            for (int k = 1; k <= 2; k++) {
                if (!(k == 2 && dx == 1)) put(level, chunk, dx, north, zn + k, Blocks.SPRUCE_PLANKS.defaultBlockState());
                if (!(k == 2 && dx == -1)) put(level, chunk, dx, south, zs - k, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            // The fallen span, just under the water, gapped.
            for (int dz = zn + 1; dz < zs; dz++) {
                if (wreck.nextFloat() < 0.15F) continue;
                put(level, chunk, dx, water - 1, dz, (wreck.nextFloat() < 0.3F ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z) : Blocks.SPRUCE_PLANKS.defaultBlockState()));
            }
        }
        // Rungs up each cliff, east of the ends, on rock built up to the ends' height.
        for (int y = ground(2, zn) + 1; y <= north; y++) put(level, chunk, 2, y, zn, Blocks.STONE.defaultBlockState());
        for (int y = ground(2, zs) + 1; y <= south; y++) put(level, chunk, 2, y, zs, Blocks.STONE.defaultBlockState());
        for (int y = water - 1; y <= north; y++) {
            put(level, chunk, 2, y, zn + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH).setValue(LadderBlock.WATERLOGGED, y <= water));
        }
        for (int y = water - 1; y <= south; y++) {
            put(level, chunk, 2, y, zs - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH).setValue(LadderBlock.WATERLOGGED, y <= water));
        }
        for (int y = north + 1; y <= north + 3; y++) put(level, chunk, 2, y, zn + 1, Blocks.AIR.defaultBlockState());
        for (int y = south + 1; y <= south + 3; y++) put(level, chunk, 2, y, zs - 1, Blocks.AIR.defaultBlockState());
    }

    // ---------------------------------------------------------------- the landing

    /**
     * The landing: steps cut down the cliff to a stage at the water, the jetty's stumps beside it, Oren's boat shed by the
     * steps' head (his note, the empty oil barrels), and his fog bell on its buoy off the stage.
     */
    private void landing(WorldGenLevel level, BoundingBox chunk, int head, int top) {
        int dz = head, h = top;
        while (h > water) {
            dz++;
            h--;
            for (int dx = -1; dx <= 1; dx++) {
                for (int y = Math.min(ground(dx, dz), h) - 1; y < h; y++) put(level, chunk, dx, y, dz, Blocks.STONE.defaultBlockState());
                put(level, chunk, dx, h, dz, h == water ? Blocks.STONE_BRICKS.defaultBlockState()
                        : Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
                for (int y = h + 1; y <= h + 4; y++) put(level, chunk, dx, y, dz, flood(y));
            }
        }
        // The stage, at the water.
        int stage = dz;
        for (int k = 1; k <= 3; k++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int y = ground(dx, stage + k) - 1; y < water; y++) put(level, chunk, dx, y, stage + k, Blocks.STONE.defaultBlockState());
                put(level, chunk, dx, water, stage + k, (k == 3 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState());
                for (int y = water + 1; y <= water + 3; y++) put(level, chunk, dx, y, stage + k, Blocks.AIR.defaultBlockState());
            }
        }
        // The jetty's stumps, east of the stage, out into the water.
        for (int k = 0; k < 4; k++) {
            int sz = stage + 1 + k * 3;
            for (int sx : new int[] {3, 6}) {
                int top2 = k < 2 ? water : water - 1;
                for (int y = ground(sx, sz) + 1; y <= top2; y++) {
                    put(level, chunk, sx, y, sz, Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.WATERLOGGED, y <= water));
                }
            }
        }
        // His boat shed, west of the steps' head.
        int sx0 = -8, sx1 = -3, sz0 = head - 5, sz1 = head;
        int floor = ground(-5, head - 2) + 1;
        for (int bx = sx0; bx <= sx1; bx++) {
            for (int bz = sz0; bz <= sz1; bz++) {
                for (int y = ground(bx, bz) + 1; y < floor; y++) put(level, chunk, bx, y, bz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = bx == sx0 || bx == sx1 || bz == sz0 || bz == sz1;
                boolean corner = (bx == sx0 || bx == sx1) && (bz == sz0 || bz == sz1);
                put(level, chunk, bx, floor - 1, bz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    boolean doorway = bx == sx1 && bz == head - 2 && y < floor + 2;
                    put(level, chunk, bx, y, bz, doorway ? Blocks.AIR.defaultBlockState() : corner ? Blocks.SPRUCE_LOG.defaultBlockState()
                            : wall ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, bx, floor + 3, bz, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        if (put(level, chunk, sx0 + 1, floor, head - 3, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.EAST).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + sx0 + 1, floor, z + head - 3)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("third_note"));
        }
        for (int bx = sx0 + 1; bx <= sx0 + 3; bx++) put(level, chunk, bx, floor, sz0 + 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        put(level, chunk, sx1 - 1, floor + 2, sz0 + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // The fog bell on its buoy, moored by a chain.
        int[] buoy = ThirdLight.buoy(island());
        for (int y = ground(buoy[0], buoy[1]) + 1; y < water; y++) {
            put(level, chunk, buoy[0], y, buoy[1], Blocks.IRON_CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.WATERLOGGED, true));
        }
        put(level, chunk, buoy[0], water, buoy[1], Blocks.RED_CONCRETE.defaultBlockState());
        put(level, chunk, buoy[0], water + 1, buoy[1], Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR)
                .setValue(BellBlock.FACING, Direction.SOUTH));
    }

    /** The Tern's oil casks, put over the side as she drifted onto the reef: on the seabed round her, the two inshore still sound. */
    private void casks(WorldGenLevel level, BoundingBox chunk) {
        int[][] casks = casks(seed, water);
        for (int i = 0; i < casks.length; i++) {
            int bed = ground(casks[i][0], casks[i][1]);
            if (bed == Integer.MIN_VALUE || bed >= water - 1) continue;
            if (put(level, chunk, casks[i][0], bed + 1, casks[i][1], Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, i == 1 ? Direction.EAST : Direction.UP))
                    && i > 0) {
                fill(level, new BlockPos(x + casks[i][0], bed + 1, z + casks[i][1]), List.of(new ItemStack(ModRegistry.LAMP_OIL.get())));
            }
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
