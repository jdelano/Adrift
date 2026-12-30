package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Survivors;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The survivors' camp on the Rise, where the road ends ({@link Survivors}; John's call: the ending is the survivors and
 * the observatory's data), built on top of its island (an {@link IslandPiece}, built first): the island's top levelled
 * and trodden to paths, a fence round it with a gate north and south, the fire in the middle with log benches round it
 * and the six survivors standing there facing it, tents, a field of wheat, the stores, four signal fires on hay (unlit:
 * they're lit when the sea goes down), and the institute's survey marker, a lodestone.
 */
public class RisePiece extends StructurePiece {
    private final int x, z, water;

    public RisePiece(int x, int z, int water) {
        super(ModRegistry.RISE_PIECE.get(), 0, new BoundingBox(x - 14, water - 3, z - 14, x + 14, water + Survivors.PEAK + 10, z + 14));
        this.x = x;
        this.z = z;
        this.water = water;
    }

    public RisePiece(CompoundTag tag) {
        super(ModRegistry.RISE_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
    }

    /** The height of the camp's ground (its top block). */
    public static int ground(int water) {
        return water + Survivors.PEAK;
    }

    private void put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (chunk.isInside(pos)) level.setBlock(pos, state, 2);
    }

    private static boolean ring(int dx, int dz) {
        return Math.round(Math.sqrt(dx * dx + dz * dz)) == 10;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        int g = ground(water), y = g + 1;
        RandomSource ground = RandomSource.create(x * 31L + z);
        // The top, levelled and trodden: paths, gravel and packed mud (nothing grows a tree on them).
        for (int dx = -Survivors.CAMP; dx <= Survivors.CAMP; dx++) {
            for (int dz = -Survivors.CAMP; dz <= Survivors.CAMP; dz++) {
                if (dx * dx + dz * dz > Survivors.CAMP * Survivors.CAMP) {
                    ground.nextFloat();
                    continue;
                }
                float roll = ground.nextFloat();
                for (int fill = g - 4; fill < g; fill++) put(level, chunk, dx, fill, dz, Blocks.DIRT.defaultBlockState());
                put(level, chunk, dx, g, dz, roll < 0.12F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.2F ? Blocks.PACKED_MUD.defaultBlockState()
                        : Blocks.DIRT_PATH.defaultBlockState());
                for (int above = y; above <= g + 8; above++) put(level, chunk, dx, above, dz, Blocks.AIR.defaultBlockState());
            }
        }
        // The fence, joined up, with its gates.
        Set<Long> fence = new HashSet<>();
        for (int dx = -11; dx <= 11; dx++) for (int dz = -11; dz <= 11; dz++) if (ring(dx, dz)) fence.add(key(dx, dz));
        // Where the ring steps diagonally, a post between, so it joins all the way round.
        for (long at : new java.util.ArrayList<>(fence)) {
            int dx = (int) (at >> 32), dz = (int) at;
            for (int[] step : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
                if (fence.contains(key(dx + step[0], dz + step[1])) && !fence.contains(key(dx + step[0], dz)) && !fence.contains(key(dx, dz + step[1]))) {
                    double a = Math.abs(Math.hypot(dx + step[0], dz) - 10), b = Math.abs(Math.hypot(dx, dz + step[1]) - 10);
                    fence.add(a <= b ? key(dx + step[0], dz) : key(dx, dz + step[1]));
                }
            }
        }
        fence.remove(key(0, -10));
        fence.remove(key(0, 10));
        for (long at : fence) {
            int dx = (int) (at >> 32), dz = (int) at;
            put(level, chunk, dx, y, dz, Blocks.SPRUCE_FENCE.defaultBlockState()
                    .setValue(FenceBlock.NORTH, joins(fence, dx, dz - 1)).setValue(FenceBlock.SOUTH, joins(fence, dx, dz + 1))
                    .setValue(FenceBlock.WEST, joins(fence, dx - 1, dz)).setValue(FenceBlock.EAST, joins(fence, dx + 1, dz)));
        }
        for (int dz : new int[] {-10, 10}) {
            put(level, chunk, 0, y, dz, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH));
            for (int side : new int[] {-1, 1}) put(level, chunk, side, y + 1, dz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }
        // The fire, and log benches round it.
        put(level, chunk, 0, y, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        put(level, chunk, 0, y, -2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        put(level, chunk, 0, y, 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        put(level, chunk, -2, y, 0, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        put(level, chunk, 2, y, 0, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        // Two tents on the west side, opening toward the fire, each with a bed.
        for (int tz : new int[] {-3, 3}) {
            BlockState wool = (tz < 0 ? Blocks.WHITE_WOOL : Blocks.LIGHT_GRAY_WOOL).defaultBlockState();
            for (int lx = -1; lx <= 1; lx++) {
                put(level, chunk, -7 + lx, y, tz - 1, wool);
                put(level, chunk, -7 + lx, y, tz + 1, wool);
                put(level, chunk, -7 + lx, y + 1, tz, wool);
            }
            put(level, chunk, -8, y, tz, wool);
            put(level, chunk, -7, y, tz, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST).setValue(BedBlock.PART, BedPart.HEAD));
            put(level, chunk, -6, y, tz, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST).setValue(BedBlock.PART, BedPart.FOOT));
        }
        // The field, east, a ditch of water down its middle.
        for (int dx = 5; dx <= 8; dx++) {
            put(level, chunk, dx, g, 0, Blocks.WATER.defaultBlockState());
            for (int dz : new int[] {-1, 1}) {
                put(level, chunk, dx, g, dz, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7));
                put(level, chunk, dx, y, dz, ((CropBlock) Blocks.WHEAT).getStateForAge(3 + (dx + dz) % 4));
            }
        }
        // The stores: a chest and barrels by the north gate.
        put(level, chunk, -2, y, -7, Blocks.BARREL.defaultBlockState());
        put(level, chunk, 2, y, -7, Blocks.BARREL.defaultBlockState());
        BlockPos chest = new BlockPos(x - 1, y, z - 7);
        if (chunk.isInside(chest)) {
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
            if (level.getBlockEntity(chest) instanceof Container container) {
                List<ItemStack> stores = List.of(new ItemStack(Items.BREAD, 6), new ItemStack(Items.COOKED_COD, 4), new ItemStack(Items.DRIED_KELP, 12),
                        new ItemStack(ModRegistry.DRIFTWOOD.get(), 8), new ItemStack(Items.TORCH, 8));
                for (int i = 0; i < stores.size(); i++) container.setItem(i * 2, stores.get(i));
            }
        }
        // Maren's set, by the stores, listening (and sending) on the camp's frequency, for the radio to find the Rise by.
        put(level, chunk, 1, y, -7, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(dev.adrift.story.StationBeaconBlock.FACING, Direction.SOUTH)
                .setValue(dev.adrift.story.StationBeaconBlock.STATION, dev.adrift.world.Lighthouses.RISE));
        // The signal fires, on hay (for the tall smoke), not yet lit.
        for (int[] at : new int[][] {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
            put(level, chunk, at[0], y, at[1], Blocks.STONE_BRICK_WALL.defaultBlockState());
            put(level, chunk, at[0], y + 1, at[1], Blocks.HAY_BLOCK.defaultBlockState());
            put(level, chunk, at[0], y + 2, at[1], Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false).setValue(CampfireBlock.SIGNAL_FIRE, true));
        }
        // The institute's survey marker, by the south gate.
        put(level, chunk, 0, y, 7, Blocks.LODESTONE.defaultBlockState());
        // The survivors, round the fire, facing it.
        for (Survivors.Survivor who : Survivors.ALL) {
            double angle = Math.toRadians(who.angle());
            double sx = x + 0.5 + Math.sin(angle) * 3.4, sz = z + 0.5 - Math.cos(angle) * 3.4;
            if (!chunk.isInside(BlockPos.containing(sx, y, sz))) continue;
            float yaw = (float) Math.toDegrees(Math.atan2(Math.sin(angle), -Math.cos(angle)));
            Survivors.figure(level, who, sx, y, sz, yaw);
        }
    }

    private static long key(int dx, int dz) {
        return (long) dx << 32 | (dz & 0xFFFFFFFFL);
    }

    private static boolean joins(Set<Long> fence, int dx, int dz) {
        return fence.contains(key(dx, dz)) || dx == 0 && Math.abs(dz) == 10;
    }
}
