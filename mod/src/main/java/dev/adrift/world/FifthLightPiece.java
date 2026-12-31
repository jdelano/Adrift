package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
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
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The Fifth Light, Kasimir Hale's station, on her own quarried island ({@link FifthLight}: John's calls, no two lighthouse
 * islands alike and a chain of things to do on each, from its keeper's logbook). On the summit, her tower of the island's own
 * dressed stone under a yellow crown and a black lamp room, its door buried under the cut stone that was stacked beside it
 * and came down in the shaking (rubble no hand can shift); his quarrymaster's house beside it, his note on the lectern,
 * his chart table, his chest (the logbook), the station's beacon and his vault. East of it the old quarry: benches cut down
 * to a floor just above the sea, a haul ramp of steps from the yard's edge down into it, the derrick on its north rim with
 * a crate hanging from its boom, spoil heaps and stacks of cut stone, the old track on its floor, and the powder store
 * there, its last quarry charges in a barrel. Off the shore the logbook names, his vault's key in his toolbox on the
 * bottom under a red buoy ({@link LighthousePiece#strongbox}).
 *
 * <p>The chain: his note says the stone came down over the tower door and there are charges in the powder store; down
 * into the quarry for one; set against the rubble, lit, stood back from, it blasts the door clear; the lens lights the
 * lamp; the key from under the buoy opens the vault.
 */
public class FifthLightPiece extends StructurePiece {
    private final int x, z, water;
    private final long seed;

    public FifthLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.FIFTH_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public FifthLightPiece(CompoundTag tag) {
        super(ModRegistry.FIFTH_LIGHT_PIECE.get(), tag);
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
        return Lighthouses.islandSeed(seed, 4);
    }

    private int ground(int dx, int dz) {
        return FifthLight.height(island(), water, dx, dz);
    }

    /** The powder store's barrel, an offset from the tower and its height over the water. */
    public static int[] magazine(long seed) {
        int[] q = FifthLight.quarry(Lighthouses.islandSeed(seed, 4));
        return new int[] {q[0] - 1, FifthLight.FLOOR + 1, q[1] + 5};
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
        rubble(level, chunk);
        house(level, chunk);
        quarry(level, chunk);
        for (Lighthouses.Piece piece : Lighthouses.puzzle(seed, 4).pieces()) {
            LighthousePiece.strongbox(level, chunk, x, z, water, island(), piece.dx(), piece.dz());
        }
    }

    // ---------------------------------------------------------------- the tower and the fallen stone

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    // The island's own stone, dressed: a chiselled course every fourth, a yellow crown.
                    BlockState shaft = up >= 13 ? Blocks.YELLOW_TERRACOTTA.defaultBlockState()
                            : up % 4 == 3 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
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
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.SMOOTH_STONE.defaultBlockState());
                if (ring == 3) put(level, chunk, dx, base + 17, dz, railing(dx, dz));
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState());
            }
        }
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static BlockState railing(int dx, int dz) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (Math.abs(dx) == 3) bars = bars.setValue(CrossCollisionBlock.NORTH, dz > -3).setValue(CrossCollisionBlock.SOUTH, dz < 3);
        if (Math.abs(dz) == 3) bars = bars.setValue(CrossCollisionBlock.WEST, dx > -3).setValue(CrossCollisionBlock.EAST, dx < 3);
        return bars;
    }

    /** The cut stone that was stacked by the tower door, come down across it: a heap of rubble against the south wall. */
    private void rubble(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 3; dz <= 5; dz++) {
                int high = (dz == 3 ? 3 : dz == 4 ? 2 : 1) - (Math.abs(dx) == 2 ? 1 : 0);
                for (int y = base; y < base + high; y++) put(level, chunk, dx, y, dz, ModRegistry.RUBBLE.get().defaultBlockState());
            }
        }
    }

    /** The heap's blocks, as offsets from the tower and heights over the water (for the in-game test). */
    public static int rubbleCount() {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = 3; dz <= 5; dz++) count += Math.max(0, (dz == 3 ? 3 : dz == 4 ? 2 : 1) - (Math.abs(dx) == 2 ? 1 : 0));
        return count;
    }

    // ---------------------------------------------------------------- Kasimir's house

    /**
     * Kasimir's house, east of the tower: walls of the quarry's smooth stone on tuff corners, a dark brick roof running
     * north and south, a chimney; inside, his bed, his chart table, a shelf of his charts, a lantern, his note on the
     * lectern, and his chest, the station's beacon and his vault against the back wall.
     */
    private void house(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = -4, z1 = 3;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.POLISHED_TUFF.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    put(level, chunk, dx, y, dz, corner ? Blocks.POLISHED_TUFF.defaultBlockState() : wall ? Blocks.SMOOTH_STONE.defaultBlockState()
                            : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, wall ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
            for (int step = 0; step < 3; step++) {
                put(level, chunk, x0 - 1 + step, floor + 3 + step, dz, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                put(level, chunk, x1 + 1 - step, floor + 3 + step, dz, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
            put(level, chunk, (x0 + x1) / 2, floor + 6, dz, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        }
        for (int dz : new int[] {z0, z1}) {
            for (int dx = x0 + 1; dx < x1; dx++) put(level, chunk, dx, floor + 4, dz, Blocks.SMOOTH_STONE.defaultBlockState());
            put(level, chunk, (x0 + x1) / 2, floor + 5, dz, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        for (int y = ground(7, z0 - 1) + 1; y <= floor + 6; y++) put(level, chunk, 7, y, z0 - 1, Blocks.STONE_BRICKS.defaultBlockState());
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
        put(level, chunk, 5, floor, -2, Blocks.BROWN_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, 5, floor, -3, Blocks.BROWN_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        if (put(level, chunk, 5, floor, 2, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.EAST).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + 5, floor, z + 2)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("fifth_note"));
        }
        put(level, chunk, 6, floor, 2, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        put(level, chunk, 7, floor, 2, Blocks.BOOKSHELF.defaultBlockState());
        put(level, chunk, 6, floor, -1, Blocks.BROWN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor, 1, Blocks.BROWN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 4));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 4));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 4));
        }
    }

    // ---------------------------------------------------------------- the quarry

    /**
     * The old quarry's works: the haul ramp of steps from the yard's edge down into it, west to east, built up where the
     * benches fall away and cut where they stand; the powder store on its floor with the last charges; the old track; stacks
     * of cut stone; the derrick on the north rim with its crate; and spoil heaps on the rim.
     */
    private void quarry(WorldGenLevel level, BoundingBox chunk) {
        long island = island();
        int[] q = FifthLight.quarry(island);
        int qx = q[0], qz = q[1], floor = water + FifthLight.FLOOR;
        // The haul ramp: from where the cut meets the hill west of the quarry, a step down a block until the floor.
        int start = qx - FifthLight.FLOOR_RADIUS;
        while (start > StoryIsland.SUMMIT_RADIUS && FifthLight.cut(water, qx - start) < StoryIsland.height(island, water, start, qz)) start--;
        int h = ground(start, qz);
        for (int dx = start + 1; dx <= qx && h > floor; dx++) {
            h--;
            for (int w = -1; w <= 1; w++) {
                for (int y = ground(dx, qz + w) + 1; y < h; y++) put(level, chunk, dx, y, qz + w, Blocks.STONE.defaultBlockState());
                put(level, chunk, dx, h, qz + w, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
                for (int y = h + 1; y <= h + 4; y++) put(level, chunk, dx, y, qz + w, Blocks.AIR.defaultBlockState());
            }
        }
        // The powder store, on the floor south of the middle, its door toward the middle.
        int px0 = qx - 3, px1 = qx + 1, pz0 = qz + 3, pz1 = qz + 7;
        for (int dx = px0; dx <= px1; dx++) {
            for (int dz = pz0; dz <= pz1; dz++) {
                boolean wall = dx == px0 || dx == px1 || dz == pz0 || dz == pz1;
                put(level, chunk, dx, floor, dz, Blocks.STONE_BRICKS.defaultBlockState());
                for (int y = floor + 1; y <= floor + 3; y++) {
                    boolean doorway = dz == pz0 && dx == qx - 1 && y <= floor + 2;
                    put(level, chunk, dx, y, dz, doorway || !wall ? Blocks.AIR.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
                }
                put(level, chunk, dx, floor + 4, dz, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, qx - 1, floor + 1, pz0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, qx - 1, floor + 2, pz0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        int[] barrel = magazine(seed);
        if (put(level, chunk, barrel[0], water + barrel[1], barrel[2], Blocks.BARREL.defaultBlockState())) {
            fill(level, new BlockPos(x + barrel[0], water + barrel[1], z + barrel[2]), List.of(new ItemStack(ModRegistry.QUARRY_CHARGE_ITEM.get(), 2),
                    new ItemStack(Items.TORCH, 3)));
        }
        put(level, chunk, qx, floor + 3, qz + 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // The old track across the floor, and stacks of cut stone.
        for (int dx = qx - 6; dx <= qx + 5; dx++) {
            put(level, chunk, dx, floor + 1, qz - 2, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST));
        }
        for (int[] stack : new int[][] {{qx - 4, qz - 5}, {qx + 2, qz - 5}, {qx + 4, qz + 2}}) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    for (int y = floor + 1; y <= floor + 2 - (dx + dz) / 2; y++) {
                        put(level, chunk, stack[0] + dx, y, stack[1] + dz, (dx + dz) % 2 == 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    }
                }
            }
        }
        // The derrick on the north rim: its mast, its boom out over the quarry, a crate hanging from it.
        int rim = qz - FifthLight.FLOOR_RADIUS;
        while (rim > qz - 30 && FifthLight.cut(water, qz - rim) < StoryIsland.height(island, water, qx, rim)) rim--;
        int foot = ground(qx, rim - 1);
        for (int y = foot + 1; y <= foot + 12; y++) put(level, chunk, qx, y, rim - 1, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        for (int dz = rim; dz <= rim + 8; dz++) {
            put(level, chunk, qx, foot + 12, dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        for (int y = foot + 6; y < foot + 12; y++) put(level, chunk, qx, y, rim + 8, Blocks.IRON_CHAIN.defaultBlockState());
        put(level, chunk, qx, foot + 5, rim + 8, Blocks.BARREL.defaultBlockState());
        // Spoil heaps on the rim.
        for (int[] heap : new int[][] {{qx - 7, rim - 3}, {qx + 9, qz + 11}}) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int high = 3 - Math.max(Math.abs(dx), Math.abs(dz));
                    int top = ground(heap[0] + dx, heap[1] + dz);
                    if (top <= water) continue;
                    for (int y = top + 1; y <= top + high; y++) {
                        put(level, chunk, heap[0] + dx, y, heap[1] + dz, (dx * 7 + dz * 3 + y) % 3 == 0 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
                    }
                }
            }
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
