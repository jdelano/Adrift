package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.BrazierBlock;
import dev.adrift.story.KeeperDoorBlock;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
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
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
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
 * The First Light, Tomas Reed's station, on her own island ({@link FirstLight}: John's calls, no two lighthouse islands
 * alike and a chain of things to do on each, from its keeper's logbook). On the summit, the tower (a granite foot, a
 * white shaft, a red crown, an iron gallery), its door locked ({@link KeeperDoorBlock}) and the foot of its ladder torn
 * away by the wave; Tomas's stone cottage beside it, with his bed, his stove, his note on the lectern, his chest (the
 * logbook, the lens), the station's beacon and his vault. Down the gully, steps to the cove, where the wave took the jetty
 * (its piles, a few planks) and the boathouse (its walls, a few of its rafters, the slip flooded), and where the tower
 * key lies in the sunken locker in the slip. And the keeper's three fires, on stone plinths about the rock.
 *
 * <p>The chain: his note says where the key went; the key opens the tower; ladders put back take the climb; the lens
 * lights the lamp; the fires, lit in his order, open the vault. Laid out from the tower's middle, the chest and the vault
 * where every keeper's are ({@link Lighthouses#CHEST}, {@link Lighthouses#VAULT}), and built in whichever chunks it crosses.
 */
public class FirstLightPiece extends StructurePiece {
    /** The rungs the wave took from the foot of the tower's ladder. */
    public static final int RUNGS_GONE = 5;
    /** The boathouse's middle, out along the cove's axis (blocks from the tower). */
    public static final double BOATHOUSE = 40.5;
    private final int x, z, water;
    private final long seed;

    public FirstLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.FIRST_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public FirstLightPiece(CompoundTag tag) {
        super(ModRegistry.FIRST_LIGHT_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.water = tag.getIntOr("Water", 62);
        this.seed = tag.getLongOr("Seed", 0);
    }

    private static BoundingBox box(int x, int z, int water) {
        int reach = FirstLight.COVE_SHORE + 16;
        return new BoundingBox(x - reach, water - 6, z - reach, x + reach, Lighthouses.towerFloor(water) + 22, z + reach);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Water", water);
        tag.putLong("Seed", seed);
    }

    /** The island's seed, which its shape (and the cove's) comes from. */
    private long island() {
        return Lighthouses.islandSeed(seed, 0);
    }

    /** The island's top at an offset from the middle. */
    private int ground(int dx, int dz) {
        return FirstLight.height(island(), water, dx, dz);
    }

    /** The boathouse's middle (an offset from the tower), and so the cove's things laid out round it. */
    public static int[] boathouse(long seed) {
        return FirstLight.onAxis(Lighthouses.islandSeed(seed, 0), BOATHOUSE);
    }

    /** Where the sunken locker is, an offset from the tower and a height above the water (it's in the slip). */
    public static BlockPos locker(long seed) {
        int[] at = boathouse(seed);
        return new BlockPos(at[0] + 3, -2, at[1] + 1);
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
        cottage(level, chunk);
        steps(level, chunk);
        boathouse(level, chunk);
        jetty(level, chunk);
        fires(level, chunk);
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
                    BlockState shaft = up < 3 ? Blocks.POLISHED_GRANITE.defaultBlockState() : up == 3 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                            : up < 13 ? Blocks.CALCITE.defaultBlockState() : Blocks.RED_TERRACOTTA.defaultBlockState();
                    boolean door = dx == 0 && dz == 2 && up < 2;
                    if (!door) put(level, chunk, dx, y, dz, wall ? shaft : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // The door, locked; its key went into the sea with the boathouse.
        BlockState door = ModRegistry.KEEPER_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT).setValue(KeeperDoorBlock.LOCKED, true);
        put(level, chunk, 0, base, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, 0, base + 1, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // The ladder, its foot torn away: a few broken rungs on the floor.
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = base + RUNGS_GONE; y <= base + 16; y++) put(level, chunk, 0, y, -1, ladder);
        BlockState rung = Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM);
        put(level, chunk, -1, base, -1, rung.setValue(TrapDoorBlock.FACING, Direction.EAST));
        put(level, chunk, 1, base, 0, rung.setValue(TrapDoorBlock.FACING, Direction.NORTH));
        // The gallery: a floor round the lamp room, an iron railing, and the lamp room glassed, roofed in dark slate.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                if (ring == 3) put(level, chunk, dx, base + 17, dz, railing(dx, dz));
                if (ring == 1) {
                    boolean way = dx == 0 && dz == -1;
                    BlockState pane = way ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
            }
        }
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** The gallery's railing at a point of its ring: iron bars joined along it. */
    private static BlockState railing(int dx, int dz) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (Math.abs(dx) == 3) bars = bars.setValue(CrossCollisionBlock.NORTH, dz > -3).setValue(CrossCollisionBlock.SOUTH, dz < 3);
        if (Math.abs(dz) == 3) bars = bars.setValue(CrossCollisionBlock.WEST, dx > -3).setValue(CrossCollisionBlock.EAST, dx < 3);
        return bars;
    }

    // ---------------------------------------------------------------- Tomas's cottage

    /**
     * The keeper's cottage, east of the tower, its door facing it: stone walls on spruce corner posts, glazed windows, a
     * pitched roof running north and south, a brick chimney at the north end; inside, his bed, his stove, the lectern
     * with his note, a shelf of books, a rug, a lantern, and against the back wall his chest, the station's beacon and his
     * vault.
     */
    private void cottage(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = -4, z1 = 4;
        RandomSource stones = RandomSource.create(seed * 7 + 3);
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean corner = (dx == x0 || dx == x1) && (dz == z0 || dz == z1);
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    BlockState block = corner ? Blocks.SPRUCE_LOG.defaultBlockState()
                            : wall ? (stones.nextFloat() < 0.25F ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState()
                            : Blocks.AIR.defaultBlockState();
                    put(level, chunk, dx, y, dz, block);
                }
                // A ceiling of spruce over the room (a lantern hangs from it).
                if (!wall) put(level, chunk, dx, floor + 3, dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // The roof: a gable running north and south, its ridge over the middle, the ends walled up in stone.
        for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
            for (int step = 0; step < 3; step++) {
                BlockState east = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
                BlockState west = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
                put(level, chunk, x0 - 1 + step, floor + 3 + step, dz, east);
                put(level, chunk, x1 + 1 - step, floor + 3 + step, dz, west);
            }
            put(level, chunk, (x0 + x1) / 2, floor + 6, dz, Blocks.SPRUCE_SLAB.defaultBlockState());
            if (dz >= z0 && dz <= z1) {
                put(level, chunk, x0, floor + 3, dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                put(level, chunk, x1, floor + 3, dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        for (int dz : new int[] {z0, z1}) {
            for (int dx = x0 + 1; dx < x1; dx++) {
                put(level, chunk, dx, floor + 3, dz, Blocks.COBBLESTONE.defaultBlockState());
                put(level, chunk, dx, floor + 4, dz, Blocks.COBBLESTONE.defaultBlockState());
            }
            put(level, chunk, (x0 + x1) / 2, floor + 5, dz, Blocks.COBBLESTONE.defaultBlockState());
        }
        // The chimney, up the north end.
        for (int y = ground(5, z0 - 1) + 1; y <= floor + 7; y++) put(level, chunk, 5, y, z0 - 1, Blocks.BRICKS.defaultBlockState());
        // The door, facing the tower, and the windows.
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, x0, floor, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, x0, floor + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState alongZ = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true);
        BlockState alongX = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        put(level, chunk, x0, floor + 1, -2, alongZ);
        put(level, chunk, x0, floor + 1, 2, alongZ);
        put(level, chunk, x1, floor + 1, -3, alongZ);
        put(level, chunk, x1, floor + 1, 3, alongZ);
        put(level, chunk, 7, floor + 1, z0, alongX);
        put(level, chunk, 6, floor + 1, z1, alongX);
        // Inside: the bed, the stove, the lectern with his note, books, a rug, a lantern.
        put(level, chunk, 5, floor, 2, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
        put(level, chunk, 5, floor, 3, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));
        put(level, chunk, 5, floor, -3, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.EAST));
        put(level, chunk, 5, floor, -2, Blocks.BOOKSHELF.defaultBlockState());
        if (put(level, chunk, 6, floor, -3, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + 6, floor, z - 3)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("first_note"));
        }
        put(level, chunk, 6, floor, 1, Blocks.BROWN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor, 2, Blocks.BROWN_CARPET.defaultBlockState());
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Against the back wall: his chest (the logbook, the lens), the station's beacon still sending, his vault.
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(dev.adrift.story.StationBeaconBlock.FACING, Direction.WEST)
                .setValue(dev.adrift.story.StationBeaconBlock.STATION, 0));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 0));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 0));
        }
    }

    // ---------------------------------------------------------------- the cove

    /** The steps down the gully, from the summit's edge to the landing: three wide, a stair wherever the way drops a block. */
    private void steps(WorldGenLevel level, BoundingBox chunk) {
        long island = island();
        double angle = FirstLight.coveAngle(island);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        for (int dx = StoryIsland.SUMMIT_RADIUS - 2; dx <= (int) (FirstLight.LANDING * FirstLight.COVE_SHORE) + 2; dx++) {
            for (int dz = -24; dz <= 24; dz++) {
                double along = dx * cos + dz * sin, across = -dx * sin + dz * cos;
                if (Math.abs(across) > 1.5 || along < StoryIsland.SUMMIT_RADIUS || along > FirstLight.LANDING * FirstLight.COVE_SHORE + 1) continue;
                int top = ground(dx, dz), up = ground(dx - 1, dz);
                BlockState step = up == top + 1 ? Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST)
                        : Blocks.STONE_BRICKS.defaultBlockState();
                if (up >= top + 2) put(level, chunk, dx, top + 1, dz, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
                put(level, chunk, dx, top, dz, step);
                for (int y = top + (up >= top + 2 ? 2 : 1); y <= top + 4; y++) put(level, chunk, dx, y, dz, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /**
     * The boathouse, at the head of the cove: its walls broken down by the wave, a few of its rafters left, its back door
     * on the steps; inside, a floor of stone and the slip, flooded, three deep (so the eel doesn't come in), open to the
     * cove, with the empty key hook on the wall and the old locker sunk in it.
     */
    private void boathouse(WorldGenLevel level, BoundingBox chunk) {
        int[] at = boathouse(seed);
        int bx = at[0], bz = at[1];
        RandomSource wreck = RandomSource.create(seed * 17 + 5);
        for (int dx = bx - 4; dx <= bx + 5; dx++) {
            for (int dz = bz - 3; dz <= bz + 3; dz++) {
                boolean side = dz == bz - 3 || dz == bz + 3, back = dx == bx - 4, slip = dx >= bx && !side;
                int standing = 1 + wreck.nextInt(4);
                for (int y = water - 3; y <= water + 7; y++) {
                    BlockState block;
                    if (side || back) {
                        boolean doorway = back && dz == bz && (y == water + 2 || y == water + 3);
                        block = y <= water + 1 + standing && !doorway ? wall(wreck) : Blocks.AIR.defaultBlockState();
                    } else if (slip) {
                        block = y == water - 3 ? Blocks.GRAVEL.defaultBlockState() : y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    } else {
                        block = y <= water ? Blocks.STONE.defaultBlockState() : y == water + 1 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    }
                    put(level, chunk, dx, y, dz, block);
                }
                // A rafter or two still up on the walls.
                if (side && wreck.nextFloat() < 0.35F) {
                    put(level, chunk, dx, water + 2 + standing, dz, Blocks.SPRUCE_STAIRS.defaultBlockState()
                            .setValue(StairBlock.FACING, dz == bz - 3 ? Direction.NORTH : Direction.SOUTH));
                }
            }
        }
        // The key's hook, empty, on the wall by the slip; a barrel of the station's odds and ends.
        put(level, chunk, bx - 1, water + 3, bz - 2, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH));
        if (put(level, chunk, bx - 3, water + 2, bz + 2, Blocks.BARREL.defaultBlockState())) {
            fill(level, new BlockPos(x + bx - 3, water + 2, z + bz + 2), List.of(new ItemStack(Items.STRING, 4), new ItemStack(Items.IRON_NUGGET, 5),
                    new ItemStack(Items.STICK, 6)));
        }
        // The old locker, sunk in the slip, with the tower key.
        BlockPos locker = locker(seed);
        if (put(level, chunk, locker.getX(), water + locker.getY(), locker.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST).setValue(ChestBlock.WATERLOGGED, true))) {
            fill(level, new BlockPos(x + locker.getX(), water + locker.getY(), z + locker.getZ()), List.of(new ItemStack(ModRegistry.TOWER_KEY.get()),
                    new ItemStack(Items.STRING, 2), new ItemStack(Items.IRON_NUGGET, 3)));
        }
    }

    private static BlockState wall(RandomSource wreck) {
        float roll = wreck.nextFloat();
        return (roll < 0.45F ? Blocks.COBBLESTONE : roll < 0.7F ? Blocks.MOSSY_COBBLESTONE : roll < 0.88F ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS)
                .defaultBlockState();
    }

    /** The jetty, beside the boathouse: its piles standing out of the water, a few of its planks left near the shore. */
    private void jetty(WorldGenLevel level, BoundingBox chunk) {
        int[] at = boathouse(seed);
        int bx = at[0], bz = at[1];
        RandomSource wreck = RandomSource.create(seed * 19 + 7);
        for (int dx = bx + 3; dx <= bx + 14; dx++) {
            for (int dz = bz + 5; dz <= bz + 6; dz++) {
                int bottom = Math.min(ground(dx, dz), water - 1);
                if ((dx - bx) % 3 == 0) {
                    for (int y = bottom + 1; y <= water + 1; y++) put(level, chunk, dx, y, dz, Blocks.SPRUCE_FENCE.defaultBlockState());
                } else if (dx <= bx + 7 || wreck.nextFloat() < 0.2F) {
                    put(level, chunk, dx, water + 1, dz, Blocks.SPRUCE_SLAB.defaultBlockState());
                }
            }
        }
    }

    // ---------------------------------------------------------------- the fires

    /**
     * The keeper's three fires, each in an iron brazier on a stone pedestal on a plinth, an apron of stone round it so
     * nothing grows over it, where the puzzle puts it ({@link Lighthouses#puzzle}).
     */
    private void fires(WorldGenLevel level, BoundingBox chunk) {
        for (Lighthouses.Piece piece : Lighthouses.puzzle(seed, 0).pieces()) {
            int cx = piece.dx(), cz = piece.dz();
            int platform = Integer.MIN_VALUE;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) platform = Math.max(platform, ground(cx + dx, cz + dz));
            if (platform <= water) continue;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int top = ground(cx + dx, cz + dz);
                    if (Math.abs(dx) >= 2 || Math.abs(dz) >= 2) {
                        // The apron, wide enough that no oak's leaves reach over the fire.
                        if (top > water) put(level, chunk, cx + dx, top, cz + dz, (Math.abs(dx) == 3 || Math.abs(dz) == 3) && (dx + dz) % 2 == 0
                                ? Blocks.GRAVEL.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                        continue;
                    }
                    for (int y = top + 1; y <= platform; y++) put(level, chunk, cx + dx, y, cz + dz, Blocks.STONE_BRICKS.defaultBlockState());
                    put(level, chunk, cx + dx, platform, cz + dz, Blocks.STONE_BRICKS.defaultBlockState());
                    for (int y = platform + 1; y <= platform + 5; y++) put(level, chunk, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                }
            }
            put(level, chunk, cx, platform + 1, cz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            put(level, chunk, cx, platform + 2, cz, ModRegistry.BRAZIER.get().defaultBlockState().setValue(BrazierBlock.LIT, false));
        }
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
