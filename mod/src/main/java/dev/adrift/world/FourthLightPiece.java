package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.FallenBladeBlock;
import dev.adrift.story.LighthouseLampBlock;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
import dev.adrift.story.StationBeaconBlock;
import dev.adrift.story.WindChargerBlock;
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
 * The Fourth Light, Bea Lund's station, on her own island ({@link FourthLight}: John's calls, no two lighthouse islands
 * alike and a chain of things to do on each, from its keeper's logbook). On the crest, her tower white with a sea-green
 * band under a sea-green roof, its lamp wired to the batteries the wind charger keeps ({@link LighthouseLampBlock#WIRED}),
 * and her whitewashed cottage beside it under its thatch, her note on the lectern, her chest (the logbook), the station's
 * beacon and her vault. Along the crest a worn path: east to her wind charger on its mast, its three blades torn off by the
 * gale ({@link WindChargerBlock}), the battery house at its foot with its bulbs dark; west to her signal lamp on its post on
 * the cliff above the western shore, where she said goodnight to her sister. And the blades where they fell: one on the
 * beach, one on the seabed in the shallows off the other side, one through the roof of the old store, whose door is
 * boarded up.
 *
 * <p>The chain: her note says the gale took the blades and the batteries ran down, and where she saw them go; the three
 * blades fitted to the hub, it turns and the batteries charge; the lens lights the lamp; her goodnight, sent on the signal
 * lamp as her logbook gives it, opens the vault.
 */
public class FourthLightPiece extends StructurePiece {
    private final int x, z, water;
    private final long seed;

    public FourthLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.FOURTH_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public FourthLightPiece(CompoundTag tag) {
        super(ModRegistry.FOURTH_LIGHT_PIECE.get(), tag);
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
        return Lighthouses.islandSeed(seed, 3);
    }

    private int ground(int dx, int dz) {
        return FourthLight.height(island(), water, dx, dz);
    }

    /** The charger's hub: its column's offset from the tower, and its height above the water. */
    public static int[] hub(long seed, int water) {
        long island = Lighthouses.islandSeed(seed, 3);
        int[] at = FourthLight.charger(island);
        return new int[] {at[0], FourthLight.height(island, water, at[0], at[1]) - water + MAST + 1, at[1]};
    }

    /** How tall the charger's mast stands over the crest. */
    public static final int MAST = 10;

    private boolean put(WorldGenLevel level, BoundingBox chunk, int dx, int y, int dz, BlockState state) {
        BlockPos pos = new BlockPos(x + dx, y, z + dz);
        if (!chunk.isInside(pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        paths(level, chunk);
        tower(level, chunk);
        cottage(level, chunk);
        charger(level, chunk);
        signal(level, chunk);
        store(level, chunk);
        blades(level, chunk);
    }

    // ---------------------------------------------------------------- the tower

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    BlockState shaft = up < 2 ? Blocks.POLISHED_DIORITE.defaultBlockState()
                            : up >= 8 && up <= 10 ? Blocks.CYAN_TERRACOTTA.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
                    boolean door = dx == 0 && dz == 2 && up < 2;
                    if (!door) put(level, chunk, dx, y, dz, wall ? shaft : Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockState door = Blocks.WARPED_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, 0, base, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, 0, base + 1, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = base; y <= base + 16; y++) put(level, chunk, 0, y, -1, ladder);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.POLISHED_DIORITE.defaultBlockState());
                if (ring == 3) put(level, chunk, dx, base + 17, dz, railing(dx, dz));
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.PRISMARINE_BRICK_SLAB.defaultBlockState());
            }
        }
        // Her lamp, wired to the batteries the charger keeps.
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState().setValue(LighthouseLampBlock.WIRED, true));
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static BlockState railing(int dx, int dz) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (Math.abs(dx) == 3) bars = bars.setValue(CrossCollisionBlock.NORTH, dz > -3).setValue(CrossCollisionBlock.SOUTH, dz < 3);
        if (Math.abs(dz) == 3) bars = bars.setValue(CrossCollisionBlock.WEST, dx > -3).setValue(CrossCollisionBlock.EAST, dx < 3);
        return bars;
    }

    // ---------------------------------------------------------------- Bea's cottage

    /**
     * Bea's cottage, east of the tower: whitewashed walls on oak corner posts, a thatched roof running north and south, a
     * sea-green door; inside, her bed, a table, her note on the lectern, a shelf, a lantern, and against the back wall her
     * chest, the station's beacon and her vault.
     */
    private void cottage(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = -4, z1 = 3;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.BIRCH_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    put(level, chunk, dx, y, dz, corner ? Blocks.STRIPPED_OAK_LOG.defaultBlockState() : wall ? Blocks.WHITE_CONCRETE.defaultBlockState()
                            : Blocks.AIR.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, wall ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.BIRCH_PLANKS.defaultBlockState());
            }
        }
        // The thatch: hay, stepped up to a ridge.
        for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
            for (int step = 0; step < 3; step++) {
                put(level, chunk, x0 - 1 + step, floor + 3 + step, dz, Blocks.HAY_BLOCK.defaultBlockState());
                put(level, chunk, x1 + 1 - step, floor + 3 + step, dz, Blocks.HAY_BLOCK.defaultBlockState());
            }
            put(level, chunk, (x0 + x1) / 2, floor + 6, dz, Blocks.HAY_BLOCK.defaultBlockState());
        }
        for (int y = ground(7, z1 + 1) + 1; y <= floor + 7; y++) put(level, chunk, 7, y, z1 + 1, Blocks.STONE_BRICKS.defaultBlockState());
        BlockState door = Blocks.WARPED_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, x0, floor, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, x0, floor + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState alongZ = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true);
        BlockState alongX = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        put(level, chunk, x0, floor + 1, -2, alongZ);
        put(level, chunk, x0, floor + 1, 2, alongZ);
        put(level, chunk, x1, floor + 1, -3, alongZ);
        put(level, chunk, x1, floor + 1, 2, alongZ);
        put(level, chunk, 6, floor + 1, z0, alongX);
        put(level, chunk, 5, floor, -2, Blocks.CYAN_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, 5, floor, -3, Blocks.CYAN_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        if (put(level, chunk, 5, floor, 2, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.EAST).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + 5, floor, z + 2)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("fourth_note"));
        }
        put(level, chunk, 6, floor, 2, Blocks.BOOKSHELF.defaultBlockState());
        put(level, chunk, 7, floor, 2, Blocks.CRAFTING_TABLE.defaultBlockState());
        put(level, chunk, 6, floor, -1, Blocks.CYAN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor, 1, Blocks.CYAN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 3));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 3));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 3));
        }
    }

    // ---------------------------------------------------------------- the crest, the charger and the signal lamp

    /** The path worn along the crest: east to the charger, west to the signal lamp, the grass trodden to a path. */
    private void paths(WorldGenLevel level, BoundingBox chunk) {
        long island = island();
        int[] charger = FourthLight.charger(island), signal = FourthLight.signal(island);
        for (int[] end : new int[][] {charger, signal}) {
            double length = Math.sqrt((double) end[0] * end[0] + (double) end[1] * end[1]);
            for (double t = StoryIsland.SUMMIT_RADIUS; t <= length; t += 0.5) {
                for (int w = -1; w <= 1; w++) {
                    int dx = (int) Math.round(end[0] * t / length - end[1] / length * w), dz = (int) Math.round(end[1] * t / length + end[0] / length * w);
                    BlockPos at = new BlockPos(x + dx, ground(dx, dz), z + dz);
                    if (chunk.isInside(at) && level.getBlockState(at).is(Blocks.GRASS_BLOCK)) {
                        level.setBlock(at, Blocks.DIRT_PATH.defaultBlockState(), 2);
                        if (level.getBlockState(at.above()).canBeReplaced()) level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /**
     * The wind charger: its wooden mast on the crest with a ladder up it and four iron legs braced to it, the hub on top
     * with no blades, and at the mast's foot the battery house, its three bulbs dark.
     */
    private void charger(WorldGenLevel level, BoundingBox chunk) {
        int[] at = FourthLight.charger(island());
        int cx = at[0], cz = at[1], foot = ground(cx, cz);
        for (int y = foot + 1; y <= foot + MAST; y++) {
            put(level, chunk, cx, y, cz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            put(level, chunk, cx, y, cz + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
            int leg = Math.max(0, 2 - (y - foot) / 4);
            if (leg > 0) {
                for (int[] corner : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
                    put(level, chunk, cx + corner[0] * leg, y, cz + corner[1] * leg, Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2 || dx == 0 && dz == 0) continue;
                int top = ground(cx + dx, cz + dz);
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;
                for (int y = top + 1; y <= foot; y++) put(level, chunk, cx + dx, y, cz + dz, Blocks.COBBLESTONE.defaultBlockState());
            }
        }
        put(level, chunk, cx, foot + MAST + 1, cz, ModRegistry.WIND_CHARGER.get().defaultBlockState().setValue(WindChargerBlock.FACING, Direction.SOUTH));
        // The battery house, beside the mast: three bulbs on its back wall, dark.
        int hx0 = cx + 2, hx1 = cx + 5, hz0 = cz - 2, hz1 = cz + 1;
        int floor = foot + 1;
        for (int dx = hx0; dx <= hx1; dx++) {
            for (int dz = hz0; dz <= hz1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = dx == hx0 || dx == hx1 || dz == hz0 || dz == hz1;
                put(level, chunk, dx, floor - 1, dz, Blocks.STONE_BRICKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    boolean doorway = dx == hx0 && dz == hz1 - 1 && y < floor + 2;
                    put(level, chunk, dx, y, dz, doorway || !wall ? Blocks.AIR.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
                }
                put(level, chunk, dx, floor + 3, dz, Blocks.BRICK_SLAB.defaultBlockState());
            }
        }
        for (int dz = hz0 + 1; dz < hz1; dz++) put(level, chunk, hx1, floor + 1, dz, Blocks.WAXED_COPPER_BULB.defaultBlockState());
        put(level, chunk, hx1 - 1, floor + 1, hz0, Blocks.WAXED_COPPER_BULB.defaultBlockState());
    }

    /** Her signal lamp, on its post on the cliff above the western shore (the puzzle's piece: {@link Lighthouses#puzzle}). */
    private void signal(WorldGenLevel level, BoundingBox chunk) {
        Lighthouses.Piece piece = Lighthouses.puzzle(seed, 3).pieces().getFirst();
        int top = ground(piece.dx(), piece.dz());
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) put(level, chunk, piece.dx() + dx, ground(piece.dx() + dx, piece.dz() + dz), piece.dz() + dz, Blocks.COBBLESTONE.defaultBlockState());
        put(level, chunk, piece.dx(), top + 1, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState());
        put(level, chunk, piece.dx(), top + 2, piece.dz(), Blocks.SPRUCE_FENCE.defaultBlockState());
        put(level, chunk, piece.dx(), top + 3, piece.dz(), ModRegistry.SIGNAL_LAMP.get().defaultBlockState());
    }

    /** The old store, on the ridge's side: stone, its door boarded up, a hole in its roof where a blade came through. */
    private void store(WorldGenLevel level, BoundingBox chunk) {
        int[] at = FourthLight.store(island());
        int sx0 = at[0] - 2, sx1 = at[0] + 2, sz0 = at[1] - 2, sz1 = at[1] + 2;
        int floor = ground(at[0], at[1]) + 1;
        for (int dx = sx0; dx <= sx1; dx++) {
            for (int dz = sz0; dz <= sz1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = dx == sx0 || dx == sx1 || dz == sz0 || dz == sz1;
                put(level, chunk, dx, floor - 1, dz, Blocks.COBBLESTONE.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    boolean doorway = dz == sz1 && dx == at[0] && y < floor + 2;
                    put(level, chunk, dx, y, dz, doorway ? Blocks.OAK_PLANKS.defaultBlockState() : wall ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                            : Blocks.AIR.defaultBlockState());
                }
                boolean hole = Math.abs(dx - at[0]) <= 1 && Math.abs(dz - at[1]) <= 0;
                put(level, chunk, dx, floor + 3, dz, hole ? Blocks.AIR.defaultBlockState() : Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        if (put(level, chunk, sx0 + 1, floor, sz0 + 1, Blocks.BARREL.defaultBlockState())) {
            fill(level, new BlockPos(x + sx0 + 1, floor, z + sz0 + 1), List.of(new ItemStack(Items.STRING, 4), new ItemStack(Items.IRON_NUGGET, 4),
                    new ItemStack(Items.COPPER_INGOT, 2)));
        }
    }

    /** The three blades where the gale threw them: on the beach, on the seabed in the shallows, inside the store. */
    private void blades(WorldGenLevel level, BoundingBox chunk) {
        int[][] blades = FourthLight.blades(island(), water);
        for (int i = 0; i < blades.length; i++) {
            int dx = blades[i][0], dz = blades[i][1];
            int top = i == 2 ? ground(dx, dz) : ground(dx, dz);
            if (top == Integer.MIN_VALUE) continue;
            boolean wet = top + 1 <= water;
            put(level, chunk, dx, top + 1, dz, ModRegistry.FALLEN_BLADE.get().defaultBlockState()
                    .setValue(FallenBladeBlock.FACING, i == 1 ? Direction.EAST : Direction.NORTH).setValue(FallenBladeBlock.WATERLOGGED, wet));
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
