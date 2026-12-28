package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.DrownedTower;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The drowned observatory ({@link DrownedTower}): round, of stone, from the seafloor up to {@link #TOP_DEPTH} blocks
 * under the surface, its broken top ringed with sea lanterns (its emergency lights, the glow the Fifth Light's keeper saw). Inside, a floor
 * every {@link #STOREY} blocks; under each the room holds a pocket of air ({@link #POCKET} blocks), so a diver goes down
 * floor by floor, breathing at each: down a walled tube through the floor (the walls keep the water in it out of the
 * pocket), into the water under the pocket, and up into it. Water can't rise, so a pocket open only below stays dry. At
 * the bottom, the hall: its warning bells, its records and stores in a chest, and the sealed door of its lower lab. Some
 * rooms on the way hold a barrel of stores.
 */
public class DrownedTowerPiece extends StructurePiece {
    public static final int TOP_DEPTH = 3, STOREY = 9, POCKET = 3;
    private final int x, z, water, floor;

    public DrownedTowerPiece(int x, int z, int water, int floor) {
        super(ModRegistry.DROWNED_TOWER_PIECE.get(), 0, new BoundingBox(x - 6, Math.min(floor, water) - 20, z - 6, x + 6, water - TOP_DEPTH, z + 6));
        this.x = x;
        this.z = z;
        this.water = water;
        this.floor = floor;
    }

    public DrownedTowerPiece(CompoundTag tag) {
        super(ModRegistry.DROWNED_TOWER_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.floor = tag.getIntOr("Floor", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putInt("Floor", floor);
    }

    /** The height of floor k (0 is the top floor, under the open sea). */
    public int floorY(int k) {
        return water - TOP_DEPTH - 1 - STOREY * k;
    }

    /** How many floors: as many as fit above the seafloor with a room under each. */
    public int floors() {
        int k = 0;
        while (floorY(k + 1) > floor + 1) k++;
        return k + 1;
    }

    /** Where floor k's tube goes down (from the tower's middle): either side in turn. */
    public static int tubeX(int k) {
        return k % 2 == 0 ? 2 : -2;
    }

    /** The hall's chest. */
    public BlockPos hallChest() {
        return new BlockPos(x, floorY(floors()) + 1, z - 2);
    }

    /** The lower lab's bulkhead, in the hall's west wall. */
    public BlockPos bulkhead() {
        return new BlockPos(x - 5, floorY(floors()) + 2, z);
    }

    /** A block of the pocket under floor k (for the in-game test: is it still dry?). */
    public BlockPos pocket(int k) {
        return new BlockPos(x, floorY(k) - 1, z + 2);
    }

    private void put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (chunk.isInside(pos)) level.setBlock(pos, state, 2);
    }

    private static BlockState stone(RandomSource cell) {
        float roll = cell.nextFloat();
        return roll < 0.25F ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : roll < 0.4F ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                : Blocks.STONE_BRICKS.defaultBlockState();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        int floors = floors(), bottom = floorY(floors), top = water - TOP_DEPTH;
        BlockState water = Blocks.WATER.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double r2 = dx * dx + dz * dz;
                if (r2 > DrownedTower.OUTER * DrownedTower.OUTER) continue;
                BlockPos column = new BlockPos(x + dx, 0, z + dz);
                if (!chunk.isInside(column.atY(top))) continue;
                RandomSource cell = RandomSource.create(x * 341873128712L + z * 132897987541L + dx * 31L + dz);
                int seabed = level.getHeight(level instanceof net.minecraft.server.level.ServerLevel ? Heightmap.Types.OCEAN_FLOOR
                        : Heightmap.Types.OCEAN_FLOOR_WG, x + dx, z + dz);
                boolean wall = r2 > DrownedTower.INNER * DrownedTower.INNER;
                if (wall) {
                    // The wall, its top broken; every other block of the rim a sea lantern (the glow); windows in each
                    // room's water, never in its pocket.
                    int crown = top - (cell.nextFloat() < 0.35F ? 1 + cell.nextInt(2) : 0);
                    boolean compass = dx == 0 || dz == 0;
                    for (int y = Math.min(seabed, bottom) - 1; y <= crown; y++) {
                        int inRoom = Math.floorMod(floorY(0) - y, STOREY);
                        boolean window = compass && y < floorY(0) && y > bottom && (inRoom == 5 || inRoom == 6);
                        BlockState state = y == crown && (dx + dz) % 2 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : window ? water : stone(cell);
                        put(level, chunk, dx, y, dz, state);
                    }
                    continue;
                }
                // The hollow: the solid base under the hall, then floor by floor up.
                for (int y = Math.min(seabed, bottom) - 1; y <= bottom; y++) put(level, chunk, dx, y, dz, stone(cell));
                for (int k = 0; k < floors; k++) {
                    int f = floorY(k);
                    boolean tube = dx == tubeX(k) && dz == 0;
                    boolean tubeWall = Math.abs(dx - tubeX(k)) + Math.abs(dz) == 1;
                    // The floor (the room's ceiling), with its tube's hole, and a sea lantern or two set in it.
                    boolean lantern = (dx == 0 && dz == 0) || (dx == -tubeX(k) && dz == 2);
                    put(level, chunk, dx, f, dz, tube ? water : lantern ? Blocks.SEA_LANTERN.defaultBlockState() : stone(cell));
                    // The pocket under it, the tube walled through it; then water to the floor below.
                    for (int y = f - 1; y > floorY(k + 1); y--) {
                        boolean inPocket = y >= f - POCKET;
                        put(level, chunk, dx, y, dz, tube ? water : inPocket ? (tubeWall ? stone(cell) : air) : water);
                    }
                }
            }
        }
        if (floors < 2) return;
        // A barrel of cargo here and there on the way down.
        for (int k = 1; k < floors - 1; k += 2) {
            BlockPos barrel = new BlockPos(x - tubeX(k), floorY(k + 1) + 1, z - 2);
            if (chunk.isInside(barrel)) {
                level.setBlock(barrel, Blocks.BARREL.defaultBlockState(), 2);
                net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(x * 31L + z + k), barrel, WreckPiece.CARGO);
            }
        }
        // The hall: its bells hanging in its pocket, the chest of tablets and gold, and the sealed door.
        int hallCeiling = floorY(floors - 1);
        for (int[] at : new int[][] {{-2, 2}, {0, 3}, {2, 2}}) {
            put(level, chunk, at[0], hallCeiling - 1, at[1], Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                    .setValue(BellBlock.FACING, Direction.NORTH));
        }
        BlockPos chest = hallChest();
        if (chunk.isInside(chest)) {
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true).setValue(ChestBlock.FACING, Direction.SOUTH), 2);
            if (level.getBlockEntity(chest) instanceof Container container) {
                List<ItemStack> items = DrownedTower.hall();
                for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2, items.get(i));
            }
        }
        // The lower lab's bulkhead, sealed, in its frame (John's call: the lab holds the observatory's data).
        for (int dy = 1; dy <= 3; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                put(level, chunk, -5, bottom + dy, dz, dy == 2 && dz == 0 ? ModRegistry.LAB_BULKHEAD.get().defaultBlockState()
                        .setValue(dev.adrift.story.LabBulkheadBlock.FACING, Direction.EAST) : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
    }
}
