package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
import dev.adrift.story.SightingVaneBlock;
import dev.adrift.story.StationBeaconBlock;
import java.util.ArrayList;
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
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The Seventh Light, Arlo Finch's rock station, on her own island ({@link SeventhLight}: John's calls, no two lighthouse
 * islands alike and a chain of things to do on each, from its keeper's logbook). On the stack's top, her tower of grey
 * granite with a black band under a red lamp room, and on its gallery Arlo's bed and his note, where he slept "with the
 * lamp at my back"; his squat stone hut beside it, with his chest (the logbook), the station's beacon and his vault; his
 * three sighting vanes in the yard, a low wall round it. The way up from the reef: a landing at the stack's foot and a
 * ladder up the cliff. Under the hut, down a shaft from a hatch in its floor, the lower room the sea took, its seaward wall
 * smashed through to the reef and the sea in it, and in its locker his sighting book: every light's bearing from the yard.
 *
 * <p>The chain: through the reef and up the ladder; his note says the sea took the lower room and his sighting book with
 * it; down the shaft (or in from the reef) to the flooded room for the book; the lens lights the lamp; the vanes, set by the
 * book on the lights his logbook names, open the vault.
 */
public class SeventhLightPiece extends StructurePiece {
    private final int x, z, water;
    private final long seed;

    public SeventhLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.SEVENTH_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public SeventhLightPiece(CompoundTag tag) {
        super(ModRegistry.SEVENTH_LIGHT_PIECE.get(), tag);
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
        return Lighthouses.islandSeed(seed, 6);
    }

    private int ground(int dx, int dz) {
        return SeventhLight.height(island(), water, dx, dz);
    }

    /** The way out from the cliff at the landing (see {@link SeventhLight#outward}). */
    public static Direction outward(long seed) {
        return SeventhLight.outward(Lighthouses.islandSeed(seed, 6));
    }

    /** The lower room's locker, against its back wall on its floor: an offset from the tower and a height over the water. */
    public static BlockPos locker(long seed) {
        return new BlockPos(ROOM_X - 2, -2, 1);
    }

    /** The lower room's middle: in the stack under the hut, its seaward wall on the east face. */
    public static int[] room(long seed) {
        return new int[] {ROOM_X, 0};
    }

    /** The lower room's middle's offset east of the tower, and the shaft down to it from the hut's floor. */
    private static final int ROOM_X = 11, SHAFT_X = 7, SHAFT_Z = -2;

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
        parapet(level, chunk);
        hut(level, chunk);
        vanes(level, chunk);
        landing(level, chunk);
        lowerRoom(level, chunk);
    }

    // ---------------------------------------------------------------- the tower and its gallery

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    BlockState shaft = up == 7 || up == 8 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState();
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
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.POLISHED_ANDESITE.defaultBlockState());
                if (ring == 3) put(level, chunk, dx, base + 17, dz, railing(dx, dz));
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState());
            }
        }
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
        // Arlo's bed on the gallery, the lamp at its back, his note on a lectern by it, a lantern.
        put(level, chunk, -2, base + 17, 1, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, -2, base + 17, 0, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        if (put(level, chunk, 2, base + 17, 1, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.WEST).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + 2, base + 17, z + 1)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("seventh_note"));
        }
        put(level, chunk, 2, base + 17, -2, Blocks.LANTERN.defaultBlockState());
    }

    private static BlockState railing(int dx, int dz) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (Math.abs(dx) == 3) bars = bars.setValue(CrossCollisionBlock.NORTH, dz > -3).setValue(CrossCollisionBlock.SOUTH, dz < 3);
        if (Math.abs(dz) == 3) bars = bars.setValue(CrossCollisionBlock.WEST, dx > -3).setValue(CrossCollisionBlock.EAST, dx < 3);
        return bars;
    }

    // ---------------------------------------------------------------- the hut and the vanes

    /** A low wall round the yard at the stack's top, open where the ladder comes up. */
    private void parapet(WorldGenLevel level, BoundingBox chunk) {
        long island = island();
        int[] ladder = SeventhLight.ladder(island);
        double landing = Math.atan2(ladder[1], ladder[0]);
        java.util.Set<Long> run = new java.util.HashSet<>();
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double r = Math.sqrt((double) dx * dx + (double) dz * dz);
                if (r < 12.5 || r >= 13.5 || r > SeventhLight.stackRadius(island, dx, dz) - 0.5) continue;
                double off = Math.abs(Math.atan2(Math.sin(Math.atan2(dz, dx) - landing), Math.cos(Math.atan2(dz, dx) - landing)));
                if (off < 0.2) continue;
                run.add(Walls.key(dx, dz));
            }
        }
        for (long cell : run) {
            int dx = (int) (cell >> 32), dz = (int) cell;
            put(level, chunk, dx, ground(dx, dz) + 1, dz, Walls.wall((dx * 7 + dz * 3 & 7) == 0 ? Blocks.MOSSY_COBBLESTONE_WALL : Blocks.COBBLESTONE_WALL, run, dx, dz));
        }
    }

    /**
     * Arlo's hut on the stack's top, east of the tower: squat, of weathered stone brick under a steep slate roof, shutters
     * at its windows, its chimney; in its floor the hatch to the shaft down to the lower room.
     */
    private void hut(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = -3, z1 = 3;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    BlockState brick = corner ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : (dx * 5 + dz * 3 + y & 7) == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                            : (dx * 3 + dz * 7 + y & 7) == 1 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                    put(level, chunk, dx, y, dz, wall ? brick : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // The roof: slate stairs up to a ridge along the hut's length, the gables walled in.
        for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
            boolean gable = dz == z0 || dz == z1;
            for (int dx = x0 - 1; dx <= x1 + 1; dx++) {
                int step = Math.min(dx - (x0 - 1), (x1 + 1) - dx);
                int y = floor + 3 + step - 1;
                BlockState roof = step == 3 ? Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()
                        : Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dx < (x0 + x1) / 2 ? Direction.EAST : Direction.WEST);
                put(level, chunk, dx, y, dz, roof);
                if (gable && step >= 1) {
                    for (int g = floor + 3; g < y; g++) put(level, chunk, dx, g, dz, Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        for (int y = floor + 3; y <= floor + 6; y++) put(level, chunk, 5, y, -2, y == floor + 6 ? Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, x0, floor, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, x0, floor + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // The windows, north and south, with their storm shutters open back against the wall.
        for (int side : new int[] {z0, z1}) {
            Direction outward = side < 0 ? Direction.NORTH : Direction.SOUTH;
            put(level, chunk, 6, floor + 1, side, Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true));
            for (int sx : new int[] {5, 7}) {
                put(level, chunk, sx, floor + 1, side + outward.getStepZ(), Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                        .setValue(TrapDoorBlock.FACING, outward).setValue(TrapDoorBlock.OPEN, true));
            }
        }
        put(level, chunk, x0 - 1, floor, -2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        put(level, chunk, x0 - 1, floor + 1, 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 5, floor, -2, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        put(level, chunk, 5, floor, 2, Blocks.BARREL.defaultBlockState());
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 6));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 6));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 6));
        }
        // The hatch in the floor, and the shaft under it down through the rock to the lower room, a ladder all the way.
        put(level, chunk, SHAFT_X, floor - 1, SHAFT_Z, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.WEST)
                .setValue(TrapDoorBlock.HALF, Half.TOP));
        for (int y = water + 1; y < floor - 1; y++) {
            put(level, chunk, SHAFT_X, y, SHAFT_Z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            put(level, chunk, SHAFT_X - 1, y, SHAFT_Z, Blocks.STONE_BRICKS.defaultBlockState());
        }
    }

    /** His three sighting vanes in the yard, each on its post, left turned away from its light. */
    private void vanes(WorldGenLevel level, BoundingBox chunk) {
        Lighthouses.Puzzle puzzle = Lighthouses.puzzle(seed, 6);
        for (int i = 0; i < puzzle.pieces().size(); i++) {
            Lighthouses.Piece piece = puzzle.pieces().get(i);
            int top = ground(piece.dx(), piece.dz());
            put(level, chunk, piece.dx(), top + 1, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState());
            int bearing = puzzle.answer().get(i);
            put(level, chunk, piece.dx(), top + 2, piece.dz(), ModRegistry.SIGHTING_VANE.get().defaultBlockState()
                    .setValue(SightingVaneBlock.POINT, (Math.round(bearing / 45.0F) + 4) % 8));
        }
    }

    // ---------------------------------------------------------------- the way up, and the room the sea took

    /** The landing at the stack's foot, a stone stage at the water, and the iron ladder up the cliff to the top. */
    private void landing(WorldGenLevel level, BoundingBox chunk) {
        int[] at = SeventhLight.ladder(island());
        Direction out = outward(seed);
        int cliffX = at[0] - out.getStepX(), cliffZ = at[1] - out.getStepZ();
        int top = SeventhLight.wholeTop(water, cliffX, cliffZ);
        // The rock behind the ladder, whole all the way up, and on in from it to the yard, no ledge broken off in the way.
        for (int k = 1; k <= 6; k++) {
            int cx = at[0] - out.getStepX() * k, cz = at[1] - out.getStepZ() * k;
            if (cx * cx + cz * cz <= StoryIsland.SUMMIT_RADIUS * StoryIsland.SUMMIT_RADIUS) break;
            for (int w = k == 1 ? 0 : -1; w <= (k == 1 ? 0 : 1); w++) {
                int px = cx + out.getStepZ() * w, pz = cz + out.getStepX() * w;
                int whole = SeventhLight.wholeTop(water, px, pz);
                for (int y = Math.max(water - 2, ground(px, pz) + 1); y <= whole; y++) {
                    put(level, chunk, px, y, pz, y == whole ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
                }
            }
        }
        for (int y = water - 2; y <= top; y++) put(level, chunk, cliffX, y, cliffZ, Blocks.STONE.defaultBlockState());
        for (int y = water + 1; y <= top; y++) {
            put(level, chunk, at[0], y, at[1], Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out));
        }
        for (int y = top + 1; y <= top + 2; y++) put(level, chunk, at[0], y, at[1], Blocks.AIR.defaultBlockState());
        // The stage at its foot.
        for (int k = 0; k <= 2; k++) {
            for (int w = -1; w <= 1; w++) {
                int sx = at[0] + out.getStepX() * k + out.getStepZ() * w, sz = at[1] + out.getStepZ() * k + out.getStepX() * w;
                if (k == 0 && w == 0) {
                    put(level, chunk, sx, water, sz, Blocks.STONE_BRICKS.defaultBlockState());
                    continue;
                }
                for (int y = Math.min(ground(sx, sz), water) - 1; y <= water; y++) put(level, chunk, sx, y, sz, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
    }

    /**
     * The hut's lower room, cut into the stack at its foot under the hut, lined with brick, the shaft from the hut coming
     * down into its corner: the sea has smashed its seaward wall and is in it two deep; its table broken, its shelves
     * down, and in its locker, bolted to the back wall, Arlo's sighting book.
     */
    private void lowerRoom(WorldGenLevel level, BoundingBox chunk) {
        int floor = water - 2;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                int rx = ROOM_X + dx;
                put(level, chunk, rx, floor - 1, dz, Blocks.COBBLESTONE.defaultBlockState());
                for (int y = floor; y <= water + 2; y++) {
                    BlockState inside = y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    BlockState brick = (rx * 5 + dz * 3 + y & 3) == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : (rx + dz * 7 + y & 3) == 1
                            ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                    put(level, chunk, rx, y, dz, wall ? brick : inside);
                }
                put(level, chunk, rx, water + 3, dz, wall ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // The shaft's foot, opening into the room's north-west corner.
        for (int y = water + 1; y <= water + 2; y++) put(level, chunk, SHAFT_X + 1, y, SHAFT_Z, Blocks.AIR.defaultBlockState());
        put(level, chunk, SHAFT_X, water, SHAFT_Z, Blocks.STONE_BRICKS.defaultBlockState());
        // The seaward wall smashed: a gap through it and a cleft out through the face to the reef, its bricks strewn.
        long island = island();
        for (int out = 3; out <= 14; out++) {
            int px = ROOM_X + out;
            if (ground(px, 0) < water && out > 4) break;
            for (int w = -1; w <= 1; w++) {
                for (int y = floor; y <= water + 1 + (out <= 3 ? 1 : 0); y++) {
                    put(level, chunk, px, y, w, y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
        put(level, chunk, ROOM_X + 3, water + 2, -2, Blocks.AIR.defaultBlockState());
        put(level, chunk, ROOM_X + 4, floor, -1, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.WATERLOGGED, true));
        put(level, chunk, ROOM_X + 5, floor, 1, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
        put(level, chunk, ROOM_X + 2, floor, 2, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
        // The broken table and the fallen shelf.
        put(level, chunk, ROOM_X, floor, 1, Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.WATERLOGGED, true));
        put(level, chunk, ROOM_X, floor + 1, 1, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
        put(level, chunk, ROOM_X + 1, floor, 0, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
        put(level, chunk, ROOM_X - 1, floor, -2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.WATERLOGGED, true));
        put(level, chunk, ROOM_X + 1, water + 2, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BlockPos locker = locker(seed);
        if (put(level, chunk, locker.getX(), water + locker.getY(), locker.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST).setValue(ChestBlock.WATERLOGGED, true))) {
            fill(level, new BlockPos(x + locker.getX(), water + locker.getY(), z + locker.getZ()), List.of(sightingBook(seed),
                    new ItemStack(Items.IRON_NUGGET, 4), new ItemStack(Items.LEAD)));
        }
    }

    /** Arlo's sighting book: every other light's bearing from the Seventh's yard, as he took them. */
    public static ItemStack sightingBook(long seed) {
        String[] points = {"north", "north-north-east", "north-east", "east-north-east", "east", "east-south-east", "south-east", "south-south-east",
                "south", "south-south-west", "south-west", "west-south-west", "west", "west-north-west", "north-west", "north-north-west"};
        BlockPos here = Lighthouses.at(seed, 6);
        List<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder("Bearings from the yard, as I took them on clear nights:\n");
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            if (n == 6) continue;
            int bearing = (int) Lighthouses.bearingOf(here, Lighthouses.at(seed, n));
            String line = "\n" + capitalised(Lighthouses.name(n)) + ": " + points[Math.round(bearing / 22.5F) % 16] + " (" + bearing + ")";
            if (page.length() + line.length() > 200) {
                pages.add(page.toString());
                page = new StringBuilder();
            }
            page.append(line);
        }
        pages.add(page.append("\n\nA.F.").toString());
        return Lights.book("Sighting Book", "Arlo Finch", pages);
    }

    private static String capitalised(String name) {
        return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
