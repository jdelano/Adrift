package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
import dev.adrift.story.StationBeaconBlock;
import dev.adrift.story.SteppingStoneBlock;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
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
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The Ninth Light, Maren Tal's muster island, on her own island ({@link NinthLight}: John's calls, no two lighthouse islands
 * alike and a chain of things to do on each, from its keeper's logbook). On the hill's top, her tower of dark slate under a
 * green copper cap, her hut with the station's beacon and her vault, and her pond with its stepping stones. On the meadow,
 * what's left of the forty-one: their camp's tents in a ring, cold fires between them, the long hall where they mustered
 * (her chest with the logbook at its head), the storehouse all but empty, the signal mast on the shore she signalled the
 * Eighth from. At the landing, the boatyard they left from: three slipways into the sea, all empty, the ribs of a hull they
 * never finished, timber, and the yard's shed with her note.
 *
 * <p>The chain: her note in the boatyard's shed says they've gone, and where her log is; the log, in the hall, which of the
 * pond's stones hold; across the pond by it (a wrong stone sinks) the vault opens, with her letter. The lens from the
 * Eighth's vault lights the last lamp.
 */
public class NinthLightPiece extends StructurePiece {
    private final int x, z, water;
    private final long seed;

    public NinthLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.NINTH_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public NinthLightPiece(CompoundTag tag) {
        super(ModRegistry.NINTH_LIGHT_PIECE.get(), tag);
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

    private static long island(long seed) {
        return Lighthouses.islandSeed(seed, 8);
    }

    private int ground(int dx, int dz) {
        return NinthLight.height(island(seed), water, dx, dz);
    }

    private static int[] toward(double angle, double r) {
        return new int[] {(int) Math.round(Math.cos(angle) * r), (int) Math.round(Math.sin(angle) * r)};
    }

    private static double landing(long seed) {
        return NinthLight.landingAngle(island(seed));
    }

    /** The cardinal way nearest a bearing. */
    private static Direction cardinal(double angle) {
        return EighthLight.toward(angle);
    }

    // ---------------------------------------------------------------- where things are (for the test, too)

    /** The shore on the landing's bearing: the first block of the beach, out from the hill. */
    public static int[] shore(long seed, int water) {
        Direction out = cardinal(landing(seed));
        long island = island(seed);
        int dx = out.getStepX() * StoryIsland.HILL_RADIUS, dz = out.getStepZ() * StoryIsland.HILL_RADIUS;
        for (int step = 0; step < 60 && NinthLight.height(island, water, dx, dz) > water; step++) {
            dx += out.getStepX();
            dz += out.getStepZ();
        }
        return new int[] {dx, dz};
    }

    /** The boatyard's shed's middle: on the meadow behind the slipways, to one side. */
    public static int[] shed(long seed, int water) {
        int[] beach = shore(seed, water);
        Direction out = cardinal(landing(seed)), side = out.getClockWise();
        return new int[] {beach[0] - out.getStepX() * 9 + side.getStepX() * 10, beach[1] - out.getStepZ() * 9 + side.getStepZ() * 10};
    }

    /** Where her note's lectern stands in the shed: at its open front. */
    public static int[] noteLectern(long seed, int water) {
        int[] at = shed(seed, water);
        Direction out = cardinal(landing(seed));
        return new int[] {at[0] + out.getStepX(), at[1] + out.getStepZ()};
    }

    /** The long hall's middle, on the meadow across the hill from the landing. */
    public static int[] hall(long seed) {
        return toward(landing(seed) + Math.PI, 32);
    }

    /** The hall's way in toward the hill (its door's in its long side that faces it). */
    private static Direction hallIn(long seed) {
        int[] at = hall(seed);
        return cardinal(Math.atan2(-at[1], -at[0]));
    }

    /** Where her chest stands, at the hall's head. */
    public static int[] hallChest(long seed) {
        int[] at = hall(seed);
        Direction in = hallIn(seed), along = in.getClockWise();
        return new int[] {at[0] + along.getStepX() * 6, at[1] + along.getStepZ() * 6};
    }

    private boolean put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (!chunk.isInside(pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        tower(level, chunk);
        hut(level, chunk);
        pond(level, chunk);
        hallBuilding(level, chunk);
        storehouse(level, chunk);
        camp(level, chunk);
        mast(level, chunk);
        boatyard(level, chunk);
    }

    // ---------------------------------------------------------------- the tower, the hut, the pond

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    BlockState shaft = up == 0 || up == 8 || up == 15 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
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
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                if (ring == 3) {
                    put(level, chunk, dx, base + 17, dz, Blocks.IRON_BARS.defaultBlockState()
                            .setValue(CrossCollisionBlock.NORTH, Math.abs(dx) == 3 && dz > -3).setValue(CrossCollisionBlock.SOUTH, Math.abs(dx) == 3 && dz < 3)
                            .setValue(CrossCollisionBlock.WEST, Math.abs(dz) == 3 && dx > -3).setValue(CrossCollisionBlock.EAST, Math.abs(dz) == 3 && dx < 3));
                }
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState());
            }
        }
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** Her hut on the hill's top, east of the tower: slate-walled, her bed, the beacon, her vault. */
    private void hut(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = Lighthouses.HUT_Z0, z1 = Lighthouses.HUT_Z1;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    put(level, chunk, dx, y, dz, !wall ? Blocks.AIR.defaultBlockState() : corner ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, x0, floor, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, x0, floor + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        put(level, chunk, 6, floor + 1, z0, Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true));
        put(level, chunk, 6, floor + 1, z1, Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true));
        put(level, chunk, 5, floor, 0, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, 5, floor, -1, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 7, floor, -1, Blocks.BARREL.defaultBlockState());
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 8));
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 8));
        }
    }

    /** Her pond in the yard, west of the tower: its stepping stones, and on the far bank the stone that opens her vault. */
    private void pond(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        for (int dx = Lighthouses.POND_X0 - 1; dx <= Lighthouses.POND_X1 + 1; dx++) {
            for (int dz = Lighthouses.POND_Z0 - 1; dz <= Lighthouses.POND_Z1 + 1; dz++) {
                boolean rim = dx < Lighthouses.POND_X0 || dx > Lighthouses.POND_X1 || dz < Lighthouses.POND_Z0 || dz > Lighthouses.POND_Z1;
                for (int y = floor; y <= floor + 2; y++) put(level, chunk, dx, y, dz, Blocks.AIR.defaultBlockState());
                if (rim) {
                    put(level, chunk, dx, floor - 1, dz, (dx + dz & 3) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    continue;
                }
                put(level, chunk, dx, floor - 1, dz, ModRegistry.STEPPING_STONE.get().defaultBlockState().setValue(SteppingStoneBlock.WATERLOGGED, true));
                put(level, chunk, dx, floor - 2, dz, Blocks.WATER.defaultBlockState());
                put(level, chunk, dx, floor - 3, dz, Blocks.WATER.defaultBlockState());
                put(level, chunk, dx, floor - 4, dz, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        Lighthouses.Puzzle puzzle = Lighthouses.puzzle(seed, 8);
        Lighthouses.Piece end = puzzle.pieces().get(puzzle.pieces().size() - 1);
        put(level, chunk, end.dx(), floor - 1, end.dz(), ModRegistry.STEPPING_STONE.get().defaultBlockState().setValue(SteppingStoneBlock.END, true));
        // Lily pads and reeds at its edges.
        put(level, chunk, Lighthouses.POND_X0 - 1, floor, Lighthouses.POND_Z1 + 1, Blocks.FERN.defaultBlockState());
        put(level, chunk, Lighthouses.POND_X1 + 1, floor, Lighthouses.POND_Z0 - 1, Blocks.FERN.defaultBlockState());
    }

    // ---------------------------------------------------------------- the meadow

    /** The highest ground over a rectangle, for a building's floor. */
    private int highest(int cx, int cz, int hx, int hz) {
        int top = Integer.MIN_VALUE;
        for (int dx = -hx; dx <= hx; dx++) for (int dz = -hz; dz <= hz; dz++) top = Math.max(top, ground(cx + dx, cz + dz));
        return top;
    }

    /**
     * The long hall where the forty-one mustered: spruce on a stone footing under a dark roof, long along the hill's curve,
     * its door toward the hill; a long table down it with benches either side, lanterns, and at its head her chest (the
     * logbook, with the way across her pond).
     */
    private void hallBuilding(WorldGenLevel level, BoundingBox chunk) {
        int[] at = hall(seed);
        Direction in = hallIn(seed), along = in.getClockWise();
        int half = 7, deep = 3;
        int floor = along.getAxis() == Direction.Axis.X ? highest(at[0], at[1], half, deep) + 1 : highest(at[0], at[1], deep, half) + 1;
        for (int a = -half; a <= half; a++) {
            for (int b = -deep; b <= deep; b++) {
                int px = at[0] + along.getStepX() * a + in.getStepX() * b, pz = at[1] + along.getStepZ() * a + in.getStepZ() * b;
                for (int y = ground(px, pz) + 1; y < floor - 1; y++) put(level, chunk, px, y, pz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = Math.abs(a) == half || Math.abs(b) == deep;
                boolean post = Math.abs(b) == deep && (a % 3 == 0 || Math.abs(a) == half) || Math.abs(a) == half && b == 0;
                put(level, chunk, px, floor - 1, pz, wall ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 4; y++) {
                    BlockState side = y == floor ? Blocks.COBBLESTONE.defaultBlockState() : post ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
                    boolean window = !post && y == floor + 2 && Math.abs(b) == deep && (a & 1) == 0 && Math.abs(a) < half - 1;
                    put(level, chunk, px, y, pz, !wall ? Blocks.AIR.defaultBlockState() : window ? Blocks.GLASS_PANE.defaultBlockState()
                            .setValue(CrossCollisionBlock.NORTH, along.getAxis() == Direction.Axis.Z).setValue(CrossCollisionBlock.SOUTH, along.getAxis() == Direction.Axis.Z)
                            .setValue(CrossCollisionBlock.EAST, along.getAxis() == Direction.Axis.X).setValue(CrossCollisionBlock.WEST, along.getAxis() == Direction.Axis.X) : side);
                }
                for (int y = floor + 4; y < floor + 9; y++) put(level, chunk, px, y, pz, Blocks.AIR.defaultBlockState());
            }
        }
        // The roof, its ridge along the hall.
        for (int a = -half - 1; a <= half + 1; a++) {
            for (int b = -deep - 1; b <= deep + 1; b++) {
                int px = at[0] + along.getStepX() * a + in.getStepX() * b, pz = at[1] + along.getStepZ() * a + in.getStepZ() * b;
                int step = Math.min(b + deep + 1, deep + 1 - b);
                int y = floor + 3 + step;
                Direction up = b < 0 ? in : in.getOpposite();
                BlockState roof = step == deep + 1 ? Blocks.DARK_OAK_SLAB.defaultBlockState() : Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
                put(level, chunk, px, y, pz, roof);
                if (Math.abs(a) == half && step >= 1) {
                    for (int g = floor + 4; g < y; g++) put(level, chunk, px, g, pz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
        }
        // The door, in the long side toward the hill.
        int dx0 = at[0] + in.getStepX() * deep, dz0 = at[1] + in.getStepZ() * deep;
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, in.getOpposite()).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, dx0, floor, dz0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, dx0, floor + 1, dz0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // The long table and its benches, lanterns over it.
        for (int a = -half + 2; a <= half - 3; a++) {
            int px = at[0] + along.getStepX() * a, pz = at[1] + along.getStepZ() * a;
            put(level, chunk, px, floor, pz, Blocks.SPRUCE_FENCE.defaultBlockState()
                    .setValue(along.getAxis() == Direction.Axis.X ? CrossCollisionBlock.EAST : CrossCollisionBlock.SOUTH, a < half - 3)
                    .setValue(along.getAxis() == Direction.Axis.X ? CrossCollisionBlock.WEST : CrossCollisionBlock.NORTH, a > -half + 2));
            put(level, chunk, px, floor + 1, pz, Blocks.SPRUCE_SLAB.defaultBlockState());
            for (int b : new int[] {-2, 2}) {
                put(level, chunk, px + in.getStepX() * b, floor, pz + in.getStepZ() * b, Blocks.SPRUCE_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, b < 0 ? in.getOpposite() : in));
            }
            if ((a & 3) == 0) put(level, chunk, px, floor + 3, pz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        int[] chest = hallChest(seed);
        if (put(level, chunk, chest[0], floor, chest[1], Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, along.getOpposite()))) {
            fill(level, new BlockPos(x + chest[0], floor, z + chest[1]), Lights.chest(seed, 8));
        }
        put(level, chunk, chest[0] + in.getStepX(), floor, chest[1] + in.getStepZ(), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        put(level, chunk, chest[0] - in.getStepX(), floor, chest[1] - in.getStepZ(), Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
    }

    /** The storehouse beside the hall: stone, its barrels empty but for one loaf. */
    private void storehouse(WorldGenLevel level, BoundingBox chunk) {
        int[] at = toward(landing(seed) + Math.PI + 0.55, 32);
        int floor = highest(at[0], at[1], 2, 2) + 1;
        Direction in = cardinal(Math.atan2(-at[1], -at[0]));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int px = at[0] + dx, pz = at[1] + dz;
                for (int y = ground(px, pz) + 1; y < floor - 1; y++) put(level, chunk, px, y, pz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                put(level, chunk, px, floor - 1, pz, Blocks.COBBLESTONE.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) put(level, chunk, px, y, pz, wall ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                put(level, chunk, px, floor + 3, pz, Blocks.STONE_BRICK_SLAB.defaultBlockState());
            }
        }
        put(level, chunk, at[0] + in.getStepX() * 2, floor, at[1] + in.getStepZ() * 2, Blocks.AIR.defaultBlockState());
        put(level, chunk, at[0] + in.getStepX() * 2, floor + 1, at[1] + in.getStepZ() * 2, Blocks.AIR.defaultBlockState());
        Direction along = in.getClockWise();
        for (int k = -1; k <= 1; k++) {
            int px = at[0] - in.getStepX() + along.getStepX() * k, pz = at[1] - in.getStepZ() + along.getStepZ() * k;
            if (put(level, chunk, px, floor, pz, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP)) && k == 0) {
                fill(level, new BlockPos(x + px, floor, z + pz), List.of(new ItemStack(Items.BREAD)));
            }
        }
    }

    /** The camp: tents in a ring round the hill on the meadow, a cold fire between each two. */
    private void camp(WorldGenLevel level, BoundingBox chunk) {
        double[] offsets = {0.8, 1.2, 1.6, 2.0, -0.8, -1.2, -1.6, -2.0};
        for (int i = 0; i < offsets.length; i++) {
            int[] at = toward(landing(seed) + Math.PI + offsets[i], 31);
            tent(level, chunk, at, i);
            if (i % 4 != 3) {
                int[] fire = toward(landing(seed) + Math.PI + offsets[i] + Math.signum(offsets[i]) * 0.2, 27);
                put(level, chunk, fire[0], ground(fire[0], fire[1]) + 1, fire[1], Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
            }
        }
    }

    /** A tent: a wool A-frame over a bedroll, its ends open, its ridge pole out at each end. */
    private void tent(WorldGenLevel level, BoundingBox chunk, int[] at, int which) {
        int floor = highest(at[0], at[1], 2, 2) + 1;
        Block cloth = which % 3 == 2 ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL;
        for (int dx = -2; dx <= 1; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int px = at[0] + dx, pz = at[1] + dz;
                for (int y = ground(px, pz) + 1; y < floor; y++) put(level, chunk, px, y, pz, Blocks.DIRT.defaultBlockState());
                put(level, chunk, px, floor + 2 - Math.abs(dz), pz, cloth.defaultBlockState());
            }
        }
        for (int dx : new int[] {-3, 2}) {
            for (int y = floor; y <= floor + 2; y++) put(level, chunk, at[0] + dx, y, at[1], Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        put(level, chunk, at[0] - 1, floor, at[1], Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST).setValue(BedBlock.PART, BedPart.HEAD));
        put(level, chunk, at[0], floor, at[1], Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST).setValue(BedBlock.PART, BedPart.FOOT));
    }

    /** The signal mast on the shore she signalled the Eighth from, three long, three short: its lamp dark. */
    private void mast(WorldGenLevel level, BoundingBox chunk) {
        double angle = landing(seed) - 1.4;
        long island = island(seed);
        int[] at = toward(angle, 30);
        for (double r = 30; r < 70; r += 1) {
            int[] here = toward(angle, r);
            if (StoryIsland.distance(island, here[0], here[1]) > 0.86F) break;
            at = here;
        }
        int top = ground(at[0], at[1]);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) put(level, chunk, at[0] + dx, top + 1, at[1] + dz, Blocks.COBBLESTONE.defaultBlockState());
        for (int y = top + 2; y <= top + 11; y++) put(level, chunk, at[0], y, at[1], Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        put(level, chunk, at[0], top + 12, at[1], Blocks.WAXED_COPPER_BULB.defaultBlockState());
        for (int k : new int[] {-1, 1}) put(level, chunk, at[0] + k, top + 10, at[1], Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(k < 0 ? CrossCollisionBlock.EAST : CrossCollisionBlock.WEST, true));
    }

    // ---------------------------------------------------------------- the boatyard

    /**
     * The boatyard at the landing: three slipways down the beach into the sea, their keel blocks bare, the ribs of the hull
     * they never finished on the middle one, timber stacked, and the yard's shed with her note.
     */
    private void boatyard(WorldGenLevel level, BoundingBox chunk) {
        Direction out = cardinal(landing(seed)), side = out.getClockWise();
        int[] beach = shore(seed, water);
        for (int slip = -1; slip <= 1; slip++) {
            for (int k = -7; k <= 8; k++) {
                int deck = water + 3 - Math.floorDiv(k + 7, 2);
                for (int w = -1; w <= 1; w++) {
                    int px = beach[0] + out.getStepX() * k + side.getStepX() * (slip * 6 + w), pz = beach[1] + out.getStepZ() * k + side.getStepZ() * (slip * 6 + w);
                    for (int y = Math.min(ground(px, pz), deck) - 1; y < deck; y++) put(level, chunk, px, y, pz, Blocks.STONE_BRICKS.defaultBlockState());
                    put(level, chunk, px, deck, pz, (k + w & 3) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    for (int y = deck + 1; y <= deck + 4; y++) put(level, chunk, px, y, pz, y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
                    // The keel blocks down its middle.
                    if (w == 0 && (k & 1) == 0 && deck + 1 > water) {
                        put(level, chunk, px, deck + 1, pz, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis()));
                    }
                }
                // The unfinished hull's ribs on the middle slipway.
                if (slip == 0 && k >= -6 && k <= 0 && (k & 1) == 0) {
                    for (int w : new int[] {-2, 2}) {
                        int px = beach[0] + out.getStepX() * k + side.getStepX() * w, pz = beach[1] + out.getStepZ() * k + side.getStepZ() * w;
                        for (int y = deck + 1; y <= deck + 3; y++) put(level, chunk, px, y, pz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
                    }
                    for (int w = -1; w <= 1; w++) {
                        int px = beach[0] + out.getStepX() * k + side.getStepX() * w, pz = beach[1] + out.getStepZ() * k + side.getStepZ() * w;
                        put(level, chunk, px, deck + 4, pz, Blocks.SPRUCE_SLAB.defaultBlockState());
                    }
                }
            }
        }
        // Timber stacked beside the yard.
        for (int k = -6; k <= -3; k++) {
            for (int h = 0; h < 2; h++) {
                int px = beach[0] + out.getStepX() * k - side.getStepX() * 10, pz = beach[1] + out.getStepZ() * k - side.getStepZ() * 10;
                int g = ground(px, pz);
                put(level, chunk, px, g + 1 + h, pz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            }
        }
        // The shed: spruce, open toward the slipways; her note on a lectern at its front, the yard's tools and nails.
        int[] at = shed(seed, water);
        int floor = highest(at[0], at[1], 2, 2) + 1;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int px = at[0] + dx, pz = at[1] + dz;
                for (int y = ground(px, pz) + 1; y < floor - 1; y++) put(level, chunk, px, y, pz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean front = out.getStepX() != 0 ? dx * out.getStepX() == 2 : dz * out.getStepZ() == 2;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                put(level, chunk, px, floor - 1, pz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    put(level, chunk, px, y, pz, corner ? Blocks.SPRUCE_LOG.defaultBlockState() : wall && !front ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, px, floor + 3, pz, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        int[] lectern = noteLectern(seed, water);
        if (put(level, chunk, lectern[0], floor, lectern[1], Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, out).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + lectern[0], floor, z + lectern[1])) instanceof LecternBlockEntity book) {
            book.setBook(Notes.book("ninth_note"));
        }
        put(level, chunk, at[0] - out.getStepX() + side.getStepX(), floor, at[1] - out.getStepZ() + side.getStepZ(), Blocks.CRAFTING_TABLE.defaultBlockState());
        int bx = at[0] - out.getStepX() - side.getStepX(), bz = at[1] - out.getStepZ() - side.getStepZ();
        if (put(level, chunk, bx, floor, bz, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP))) {
            fill(level, new BlockPos(x + bx, floor, z + bz), List.of(new ItemStack(Items.IRON_NUGGET, 6), new ItemStack(Items.STICK, 8),
                    new ItemStack(Items.SPRUCE_PLANKS, 6)));
        }
        put(level, chunk, at[0], floor + 2, at[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
