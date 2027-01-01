package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Lights;
import dev.adrift.story.Notes;
import dev.adrift.story.StationBeaconBlock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The Eighth Light, Sefa Moor's larder island, on her own island ({@link EighthLight}: John's calls, no two lighthouse
 * islands alike and a chain of things to do on each, from its keeper's logbook). On the tor's top, her tower, white with
 * red bands, and her farmhouse with the three frames on its walls where Maren's tithe is to hang, her chest (the logbook,
 * which says what Maren asked for), the station's beacon and her vault; a stair cut down the tor toward the landing. On the
 * fields: her tithe barn, the boats' stores in it all but gone, her note and her tools (shears, an axe); her sheep's
 * walled pasture, her pig pen, her hen house with its run and its nest box. At the landing, her jetty out over the kelp,
 * and her net shed with the last catch and a rod.
 *
 * <p>The chain: her note in the barn says what the island gives and where; the logbook, what Maren asked of every station;
 * the three gathered (wool shorn, a feather or an egg from the nest box, a porkchop from the pen, a cod from the shed or
 * the jetty's end, kelp from the cove) and hung in the hut's frames open the vault. The lens from the Seventh's vault lights
 * the lamp.
 */
public class EighthLightPiece extends StructurePiece {
    private final int x, z, water;
    private final long seed;

    public EighthLightPiece(int x, int z, int water, long seed) {
        super(ModRegistry.EIGHTH_LIGHT_PIECE.get(), 0, box(x, z, water));
        this.x = x;
        this.z = z;
        this.water = water;
        this.seed = seed;
    }

    public EighthLightPiece(CompoundTag tag) {
        super(ModRegistry.EIGHTH_LIGHT_PIECE.get(), tag);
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
        return Lighthouses.islandSeed(seed, 7);
    }

    private int ground(int dx, int dz) {
        return EighthLight.height(island(seed), water, dx, dz);
    }

    private static int[] toward(double angle, double r) {
        return new int[] {(int) Math.round(Math.cos(angle) * r), (int) Math.round(Math.sin(angle) * r)};
    }

    private static double landing(long seed) {
        return EighthLight.landingAngle(island(seed));
    }

    // ---------------------------------------------------------------- where things are (for the test, too)

    /** The stair down the tor: the way it runs out from the yard. */
    public static Direction stairOut(long seed) {
        return EighthLight.toward(landing(seed));
    }

    /** The barn's middle, an offset from the tower. */
    public static int[] barn(long seed) {
        return toward(landing(seed) + 1.1, 29);
    }

    /** The sheep's pasture's middle. */
    public static int[] pasture(long seed) {
        return toward(landing(seed) + 2.3, 30);
    }

    /** The pig pen's middle. */
    public static int[] pen(long seed) {
        return toward(landing(seed) - 1.2, 28);
    }

    /** The hen house's middle (its run is on its side toward the tor). */
    public static int[] coop(long seed) {
        return toward(landing(seed) - 2.4, 30);
    }

    /** The jetty's root, the first block of the sea out along the stair's way from the tor. */
    public static int[] jetty(long seed, int water) {
        Direction out = stairOut(seed);
        long island = island(seed);
        int dx = out.getStepX() * EighthLight.TOR, dz = out.getStepZ() * EighthLight.TOR;
        for (int step = 0; step < 60 && EighthLight.height(island, water, dx, dz) >= water; step++) {
            dx += out.getStepX();
            dz += out.getStepZ();
        }
        return new int[] {dx, dz};
    }

    /** The net shed's middle: on the shore beside the jetty's root. */
    public static int[] shed(long seed, int water) {
        int[] root = jetty(seed, water);
        Direction out = stairOut(seed), side = out.getClockWise();
        return new int[] {root[0] - out.getStepX() * 4 + side.getStepX() * 5, root[1] - out.getStepZ() * 4 + side.getStepZ() * 5};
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
        stair(level, chunk);
        barnBuilding(level, chunk);
        pastureWalls(level, chunk);
        penWalls(level, chunk);
        henHouse(level, chunk);
        jettyAndShed(level, chunk);
    }

    // ---------------------------------------------------------------- the tower and the farmhouse

    private void tower(WorldGenLevel level, BoundingBox chunk) {
        int base = Lighthouses.towerFloor(water);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int y = ground(dx, dz) + 1; y < base; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = base; y < base + 16; y++) {
                    int up = y - base;
                    BlockState shaft = up == 4 || up == 5 || up == 11 || up == 12 ? Blocks.RED_TERRACOTTA.defaultBlockState() : Blocks.WHITE_TERRACOTTA.defaultBlockState();
                    boolean door = dx == 0 && dz == 2 && up < 2;
                    if (!door) put(level, chunk, dx, y, dz, wall ? shaft : Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, 0, base, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, 0, base + 1, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = base; y <= base + 16; y++) put(level, chunk, 0, y, -1, ladder);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!(dx == 0 && dz == -1)) put(level, chunk, dx, base + 16, dz, Blocks.POLISHED_GRANITE.defaultBlockState());
                if (ring == 3) {
                    put(level, chunk, dx, base + 17, dz, Blocks.DARK_OAK_FENCE.defaultBlockState()
                            .setValue(CrossCollisionBlock.NORTH, Math.abs(dx) == 3 && dz > -3).setValue(CrossCollisionBlock.SOUTH, Math.abs(dx) == 3 && dz < 3)
                            .setValue(CrossCollisionBlock.WEST, Math.abs(dz) == 3 && dx > -3).setValue(CrossCollisionBlock.EAST, Math.abs(dz) == 3 && dx < 3));
                }
                if (ring == 1) {
                    BlockState pane = dx == 0 && dz == -1 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    put(level, chunk, dx, base + 17, dz, pane);
                    put(level, chunk, dx, base + 18, dz, pane);
                }
                if (ring <= 1) put(level, chunk, dx, base + 19, dz, Blocks.RED_TERRACOTTA.defaultBlockState());
            }
        }
        put(level, chunk, 0, base + 17, 0, ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
        put(level, chunk, 0, base + 20, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /**
     * Sefa's farmhouse on the tor's top, east of the tower: oak-framed, white between the frames, under a dark roof; inside,
     * the three frames where Maren's tithe hangs (where the Eighth's puzzle has them), her chest, the beacon, her vault.
     */
    private void hut(WorldGenLevel level, BoundingBox chunk) {
        int floor = Lighthouses.hutFloor(water);
        int x0 = Lighthouses.HUT_X0, x1 = Lighthouses.HUT_X1, z0 = Lighthouses.HUT_Z0, z1 = Lighthouses.HUT_Z1;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                for (int y = ground(dx, dz) + 1; y < floor - 1; y++) put(level, chunk, dx, y, dz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                boolean post = (dx == x0 || dx == x1) && (dz == z0 || dz == z1 || dz == 0) || (dz == z0 || dz == z1) && dx == 6;
                put(level, chunk, dx, floor - 1, dz, wall ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) {
                    BlockState side = post ? Blocks.OAK_LOG.defaultBlockState() : y == floor + 2 ? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                            .setValue(RotatedPillarBlock.AXIS, dz == z0 || dz == z1 ? Direction.Axis.X : Direction.Axis.Z) : Blocks.WHITE_TERRACOTTA.defaultBlockState();
                    put(level, chunk, dx, y, dz, wall ? side : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // The roof: dark oak stairs up to a ridge along the hut's length, the gables in white.
        for (int dz = z0 - 1; dz <= z1 + 1; dz++) {
            boolean gable = dz == z0 || dz == z1;
            for (int dx = x0 - 1; dx <= x1 + 1; dx++) {
                int step = Math.min(dx - (x0 - 1), (x1 + 1) - dx);
                int y = floor + 2 + step;
                BlockState roof = step == 3 ? Blocks.DARK_OAK_SLAB.defaultBlockState()
                        : Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dx < 6 ? Direction.EAST : Direction.WEST);
                put(level, chunk, dx, y, dz, roof);
                if (gable && step >= 1) {
                    for (int g = floor + 3; g < y; g++) put(level, chunk, dx, g, dz, Blocks.WHITE_TERRACOTTA.defaultBlockState());
                }
            }
        }
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, x0, floor, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, x0, floor + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        put(level, chunk, x1, floor + 1, -1, Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true));
        put(level, chunk, x1, floor + 1, 1, Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true));
        put(level, chunk, 6, floor + 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, chunk, 5, floor, 1, Blocks.BARREL.defaultBlockState());
        put(level, chunk, 7, floor, 0, ModRegistry.STATION_BEACON.get().defaultBlockState().setValue(StationBeaconBlock.FACING, Direction.WEST)
                .setValue(StationBeaconBlock.STATION, 7));
        if (put(level, chunk, Lighthouses.CHEST.getX(), floor, Lighthouses.CHEST.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST))) {
            fill(level, new BlockPos(x + Lighthouses.CHEST.getX(), floor, z + Lighthouses.CHEST.getZ()), Lights.chest(seed, 7));
        }
        if (put(level, chunk, Lighthouses.VAULT.getX(), floor, Lighthouses.VAULT.getZ(), ModRegistry.KEEPER_VAULT.get().defaultBlockState())) {
            fill(level, new BlockPos(x + Lighthouses.VAULT.getX(), floor, z + Lighthouses.VAULT.getZ()), Lights.vault(seed, 7));
        }
        // Maren's tithe's three frames, empty: the first two on the north wall, facing in, the last on the south.
        for (Lighthouses.Piece piece : Lighthouses.puzzle(seed, 7).pieces()) {
            BlockPos at = new BlockPos(x + piece.dx(), floor + 1, z + piece.dz());
            if (chunk.isInside(at)) level.addFreshEntity(new ItemFrame(level.getLevel(), at, piece.value() < 2 ? Direction.SOUTH : Direction.NORTH));
        }
    }

    /** The stair cut down the tor from the yard toward the landing, walled where it stands out of the rock. */
    private void stair(WorldGenLevel level, BoundingBox chunk) {
        Direction out = stairOut(seed), side = out.getClockWise();
        int top = water + StoryIsland.SUMMIT;
        for (int k = 0; k < 30; k++) {
            int y = top - k;
            int cx = out.getStepX() * (StoryIsland.SUMMIT_RADIUS + k), cz = out.getStepZ() * (StoryIsland.SUMMIT_RADIUS + k);
            if (y <= water + EighthLight.FIELDS) break;
            for (int w = -2; w <= 2; w++) {
                int px = cx + side.getStepX() * w, pz = cz + side.getStepZ() * w;
                if (Math.abs(w) == 2) {
                    if (ground(px, pz) < y) {
                        for (int f = ground(px, pz) + 1; f <= y; f++) put(level, chunk, px, f, pz, Blocks.COBBLESTONE.defaultBlockState());
                        put(level, chunk, px, y + 1, pz, Walls.wall(Blocks.COBBLESTONE_WALL, out.getAxis() == Direction.Axis.Z, out.getAxis() == Direction.Axis.X,
                                out.getAxis() == Direction.Axis.Z, out.getAxis() == Direction.Axis.X));
                    }
                    continue;
                }
                for (int f = Math.min(ground(px, pz), y) - 2; f < y; f++) put(level, chunk, px, f, pz, Blocks.STONE_BRICKS.defaultBlockState());
                put(level, chunk, px, y, pz, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, out.getOpposite()));
                for (int a = y + 1; a <= y + 3; a++) put(level, chunk, px, a, pz, Blocks.AIR.defaultBlockState());
            }
        }
        // A path on from the stair's foot over the fields to the jetty.
        int[] root = jetty(seed, water);
        for (int k = StoryIsland.SUMMIT_RADIUS + 14; ; k++) {
            int cx = out.getStepX() * k, cz = out.getStepZ() * k;
            if (Math.abs(cx) > Math.abs(root[0]) + Math.abs(root[1]) + 2 || Math.abs(cz) > Math.abs(root[0]) + Math.abs(root[1]) + 2) break;
            if (cx == root[0] && cz == root[1]) break;
            for (int w = -1; w <= 1; w++) {
                int px = cx + side.getStepX() * w, pz = cz + side.getStepZ() * w;
                int g = ground(px, pz);
                if (g > water && g < water + StoryIsland.PLATEAU + 2 && !EighthLight.flank(px, pz)) {
                    put(level, chunk, px, g, pz, (px * 3 + pz * 5 & 3) == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState());
                }
            }
        }
    }

    // ---------------------------------------------------------------- the fields

    /** The highest ground over a rectangle, for a building's floor. */
    private int highest(int cx, int cz, int hx, int hz) {
        int top = Integer.MIN_VALUE;
        for (int dx = -hx; dx <= hx; dx++) for (int dz = -hz; dz <= hz; dz++) top = Math.max(top, ground(cx + dx, cz + dz));
        return top;
    }

    /**
     * Her tithe barn: stone-footed, spruce-boarded between dark posts under a steep dark roof, its great door toward the
     * tor; inside, the boats' stores all but gone (empty barrels, the last hay in the loft), her note on a lectern by the
     * door and her tools in a barrel.
     */
    private void barnBuilding(WorldGenLevel level, BoundingBox chunk) {
        int[] at = barn(seed);
        int hx = 5, hz = 3;
        int floor = highest(at[0], at[1], hx, hz) + 1;
        Direction in = EighthLight.toward(Math.atan2(-at[1], -at[0]));
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                int px = at[0] + dx, pz = at[1] + dz;
                for (int y = ground(px, pz) + 1; y < floor - 1; y++) put(level, chunk, px, y, pz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = Math.abs(dx) == hx || Math.abs(dz) == hz;
                boolean post = Math.abs(dx) == hx && (Math.abs(dz) == hz || dz == 0) || Math.abs(dz) == hz && (dx == 0 || Math.abs(dx) == hx);
                put(level, chunk, px, floor - 1, pz, wall ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
                for (int y = floor; y < floor + 4; y++) {
                    BlockState side = y == floor ? Blocks.COBBLESTONE.defaultBlockState() : post ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                            : Blocks.SPRUCE_PLANKS.defaultBlockState();
                    put(level, chunk, px, y, pz, wall ? side : Blocks.AIR.defaultBlockState());
                }
                for (int y = floor + 4; y < floor + 9; y++) put(level, chunk, px, y, pz, Blocks.AIR.defaultBlockState());
            }
        }
        // The roof, its ridge along the barn's length (x), the gables boarded.
        for (int dx = -hx - 1; dx <= hx + 1; dx++) {
            for (int dz = -hz - 1; dz <= hz + 1; dz++) {
                int step = Math.min(dz + hz + 1, hz + 1 - dz);
                int y = floor + 3 + step;
                BlockState roof = step == hz + 1 ? Blocks.DARK_OAK_SLAB.defaultBlockState()
                        : Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dz < 0 ? Direction.SOUTH : Direction.NORTH);
                put(level, chunk, at[0] + dx, y, at[1] + dz, roof);
                if (Math.abs(dx) == hx && step >= 1) {
                    for (int g = floor + 4; g < y; g++) put(level, chunk, at[0] + dx, g, at[1] + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
        }
        // The great door, three wide and three high, in the side toward the tor.
        for (int w = -1; w <= 1; w++) {
            for (int y = floor; y < floor + 3; y++) {
                int px = in.getAxis() == Direction.Axis.X ? at[0] + in.getStepX() * hx : at[0] + w;
                int pz = in.getAxis() == Direction.Axis.Z ? at[1] + in.getStepZ() * hz : at[1] + w;
                put(level, chunk, px, y, pz, Blocks.AIR.defaultBlockState());
            }
        }
        // Inside: the stores' barrels along the back, the loft's hay, her note, her tools.
        Direction back = in.getOpposite();
        int bx = at[0] + (back.getAxis() == Direction.Axis.X ? back.getStepX() * (hx - 1) : 0);
        int bz = at[1] + (back.getAxis() == Direction.Axis.Z ? back.getStepZ() * (hz - 1) : 0);
        Direction along = back.getClockWise();
        int reach = back.getAxis() == Direction.Axis.X ? hz - 1 : hx - 1;
        for (int k = -reach; k <= reach; k++) {
            int px = bx + along.getStepX() * k, pz = bz + along.getStepZ() * k;
            if (Math.abs(k) >= reach - 1) {
                for (int y = floor; y < floor + 2 + (k & 1); y++) put(level, chunk, px, y, pz, Blocks.HAY_BLOCK.defaultBlockState());
            } else {
                // (Filled only where the barrel was set: in world generation a chunk's neighbours' blocks can't be reached.)
                if (!put(level, chunk, px, floor, pz, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP))) continue;
                if (k == 0) fill(level, new BlockPos(x + px, floor, z + pz), List.of(new ItemStack(Items.SHEARS), new ItemStack(Items.IRON_AXE),
                        new ItemStack(Items.WHEAT, 3)));
                if (k == 1) fill(level, new BlockPos(x + px, floor, z + pz), List.of(new ItemStack(Items.BREAD, 2)));
            }
        }
        int lx = at[0] + (in.getAxis() == Direction.Axis.X ? in.getStepX() * (hx - 1) : 2), lz = at[1] + (in.getAxis() == Direction.Axis.Z ? in.getStepZ() * (hz - 1) : 2);
        if (put(level, chunk, lx, floor, lz, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, back).setValue(LecternBlock.HAS_BOOK, true))
                && level.getBlockEntity(new BlockPos(x + lx, floor, z + lz)) instanceof LecternBlockEntity lectern) {
            lectern.setBook(Notes.book("eighth_note"));
        }
        put(level, chunk, at[0], floor + 3, at[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Where the barn's tools barrel stands (for the test): the middle of its back wall's row, inside. */
    public static int[] toolsBarrel(long seed) {
        int[] at = barn(seed);
        Direction back = EighthLight.toward(Math.atan2(-at[1], -at[0])).getOpposite();
        return new int[] {at[0] + (back.getAxis() == Direction.Axis.X ? back.getStepX() * 4 : 0), at[1] + (back.getAxis() == Direction.Axis.Z ? back.getStepZ() * 2 : 0)};
    }

    /** Where her note's lectern stands in the barn, inside its door. */
    public static int[] barnLectern(long seed) {
        int[] at = barn(seed);
        Direction in = EighthLight.toward(Math.atan2(-at[1], -at[0]));
        return new int[] {at[0] + (in.getAxis() == Direction.Axis.X ? in.getStepX() * 4 : 2), at[1] + (in.getAxis() == Direction.Axis.Z ? in.getStepZ() * 2 : 2)};
    }

    /** A walled yard: a drystone wall round a rectangle on the ground as it lies, a gate on the side toward the tor. */
    private void yard(WorldGenLevel level, BoundingBox chunk, int[] at, int hx, int hz, Block wallBlock) {
        Direction in = EighthLight.toward(Math.atan2(-at[1], -at[0]));
        int gx = at[0] + (in.getAxis() == Direction.Axis.X ? in.getStepX() * hx : 0), gz = at[1] + (in.getAxis() == Direction.Axis.Z ? in.getStepZ() * hz : 0);
        Set<Long> run = new HashSet<>();
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                if (Math.abs(dx) == hx || Math.abs(dz) == hz) run.add(Walls.key(at[0] + dx, at[1] + dz));
            }
        }
        run.add(Walls.key(gx, gz));
        for (long cell : run) {
            int px = (int) (cell >> 32), pz = (int) cell;
            int g = ground(px, pz);
            if (px == gx && pz == gz) {
                put(level, chunk, px, g + 1, pz, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, in).setValue(FenceGateBlock.IN_WALL, true));
                continue;
            }
            put(level, chunk, px, g + 1, pz, Walls.wall((px * 5 + pz * 3 & 7) == 0 ? Blocks.MOSSY_COBBLESTONE_WALL : wallBlock, run, px, pz));
        }
    }

    private void animals(WorldGenLevel level, BoundingBox chunk, EntityType<? extends Mob> kind, int[] at, int count, int spread) {
        RandomSource place = RandomSource.create(seed ^ kind.hashCode() * 31L);
        for (int i = 0; i < count; i++) {
            int px = at[0] + place.nextInt(spread * 2 + 1) - spread, pz = at[1] + place.nextInt(spread * 2 + 1) - spread;
            BlockPos spot = new BlockPos(x + px, ground(px, pz) + 1, z + pz);
            if (!chunk.isInside(spot)) continue;
            Mob animal = kind.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (animal == null) continue;
            animal.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, place.nextFloat() * 360, 0);
            animal.setPersistenceRequired();
            level.addFreshEntity(animal);
        }
    }

    /** The sheep's walled pasture, its white sheep, a water trough. */
    private void pastureWalls(WorldGenLevel level, BoundingBox chunk) {
        int[] at = pasture(seed);
        yard(level, chunk, at, 6, 5, Blocks.COBBLESTONE_WALL);
        put(level, chunk, at[0] + 3, ground(at[0] + 3, at[1] - 3) + 1, at[1] - 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        animals(level, chunk, EntityType.SHEEP, at, 4, 3);
    }

    /** The pig pen: low walls, mud, a trough, her pigs. */
    private void penWalls(WorldGenLevel level, BoundingBox chunk) {
        int[] at = pen(seed);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if ((dx * 7 + dz * 5 & 3) != 0) put(level, chunk, at[0] + dx, ground(at[0] + dx, at[1] + dz), at[1] + dz, Blocks.MUD.defaultBlockState());
            }
        }
        yard(level, chunk, at, 4, 4, Blocks.COBBLESTONE_WALL);
        put(level, chunk, at[0] - 2, ground(at[0] - 2, at[1] + 2) + 1, at[1] + 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        animals(level, chunk, EntityType.PIG, at, 3, 2);
    }

    /** The hen house: a little spruce house, its fenced run toward the tor, her hens, and inside, the nest box. */
    private void henHouse(WorldGenLevel level, BoundingBox chunk) {
        int[] at = coop(seed);
        int floor = highest(at[0], at[1], 2, 2) + 1;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int px = at[0] + dx, pz = at[1] + dz;
                for (int y = ground(px, pz) + 1; y < floor; y++) put(level, chunk, px, y, pz, Blocks.COBBLESTONE.defaultBlockState());
                boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                put(level, chunk, px, floor - 1, pz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 2; y++) put(level, chunk, px, y, pz, wall ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                put(level, chunk, px, floor + 2, pz, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        Direction in = EighthLight.toward(Math.atan2(-at[1], -at[0]));
        // Its doorway toward the run, the hay inside, and the nest box.
        int ox = at[0] + in.getStepX() * 2, oz = at[1] + in.getStepZ() * 2;
        put(level, chunk, ox, floor, oz, Blocks.AIR.defaultBlockState());
        put(level, chunk, ox, floor + 1, oz, Blocks.AIR.defaultBlockState());
        int[] nest = nestBox(seed);
        put(level, chunk, at[0] - in.getStepX() + in.getClockWise().getStepX(), floor, at[1] - in.getStepZ() + in.getClockWise().getStepZ(), Blocks.HAY_BLOCK.defaultBlockState());
        if (put(level, chunk, nest[0], floor, nest[1], Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP))) {
            fill(level, new BlockPos(x + nest[0], floor, z + nest[1]), List.of(new ItemStack(Items.EGG, 3), new ItemStack(Items.FEATHER, 4)));
        }
        // The run: a fence round ground in front of the doorway.
        int rx = at[0] + in.getStepX() * 5, rz = at[1] + in.getStepZ() * 5;
        Set<Long> run = new HashSet<>();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int px = rx + dx, pz = rz + dz;
                boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean house = Math.abs(px - at[0]) <= 2 && Math.abs(pz - at[1]) <= 2;
                if (edge && !house) run.add(Walls.key(px, pz));
            }
        }
        for (long cell : run) {
            int px = (int) (cell >> 32), pz = (int) cell;
            boolean n = run.contains(Walls.key(px, pz - 1)) || near(at, px, pz - 1), s = run.contains(Walls.key(px, pz + 1)) || near(at, px, pz + 1);
            boolean e = run.contains(Walls.key(px + 1, pz)) || near(at, px + 1, pz), w = run.contains(Walls.key(px - 1, pz)) || near(at, px - 1, pz);
            put(level, chunk, px, ground(px, pz) + 1, pz, Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, n)
                    .setValue(CrossCollisionBlock.SOUTH, s).setValue(CrossCollisionBlock.EAST, e).setValue(CrossCollisionBlock.WEST, w));
        }
        animals(level, chunk, EntityType.CHICKEN, new int[] {rx, rz}, 4, 2);
    }

    private static boolean near(int[] house, int px, int pz) {
        return Math.abs(px - house[0]) <= 2 && Math.abs(pz - house[1]) <= 2;
    }

    /** The hen house's nest box: inside it, against its back wall. */
    public static int[] nestBox(long seed) {
        int[] at = coop(seed);
        Direction in = EighthLight.toward(Math.atan2(-at[1], -at[0]));
        return new int[] {at[0] - in.getStepX() - in.getClockWise().getStepX(), at[1] - in.getStepZ() - in.getClockWise().getStepZ()};
    }

    // ---------------------------------------------------------------- the jetty

    /** Her jetty out from the landing over the kelp, mooring posts at its end; her net shed on the shore beside it. */
    private void jettyAndShed(WorldGenLevel level, BoundingBox chunk) {
        Direction out = stairOut(seed), side = out.getClockWise();
        int[] root = jetty(seed, water);
        for (int k = -2; k <= 13; k++) {
            for (int w = -1; w <= 1; w++) {
                int px = root[0] + out.getStepX() * k + side.getStepX() * w, pz = root[1] + out.getStepZ() * k + side.getStepZ() * w;
                if (k < 0 && ground(px, pz) > water) continue;
                put(level, chunk, px, water + 1, pz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                if (Math.abs(w) == 1 && (k % 4 == 0 || k == 13)) {
                    for (int y = ground(px, pz) + 1; y <= water; y++) put(level, chunk, px, y, pz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
                    if (k >= 12) put(level, chunk, px, water + 2, pz, Blocks.SPRUCE_FENCE.defaultBlockState());
                }
            }
        }
        // The kelp in the cove, either side of the jetty.
        RandomSource kelp = RandomSource.create(seed ^ 0x6B2FB644ECCEEE15L);
        for (int k = 3; k <= 16; k++) {
            for (int w = -8; w <= 8; w++) {
                if (Math.abs(w) <= 1) continue;
                int px = root[0] + out.getStepX() * k + side.getStepX() * w, pz = root[1] + out.getStepZ() * k + side.getStepZ() * w;
                int g = ground(px, pz);
                if (g > water - 3 || kelp.nextFloat() > 0.35F) continue;
                int height = 1 + kelp.nextInt(Math.max(1, water - g - 1));
                for (int y = g + 1; y <= Math.min(water - 1, g + height); y++) {
                    put(level, chunk, px, y, pz, y == Math.min(water - 1, g + height) ? Blocks.KELP.defaultBlockState() : Blocks.KELP_PLANT.defaultBlockState());
                }
            }
        }
        // The net shed: a spruce hut on the shore, a net (cobweb) hung at its side, the last catch and a rod inside.
        int[] at = shed(seed, water);
        int floor = highest(at[0], at[1], 2, 2) + 1;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int px = at[0] + dx, pz = at[1] + dz;
                for (int y = ground(px, pz) + 1; y < floor - 1; y++) put(level, chunk, px, y, pz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
                boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                put(level, chunk, px, floor - 1, pz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = floor; y < floor + 3; y++) put(level, chunk, px, y, pz, wall ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                put(level, chunk, px, floor + 3, pz, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        Direction door = out;
        int ox = at[0] + door.getStepX() * 2, oz = at[1] + door.getStepZ() * 2;
        BlockState shedDoor = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, door.getOpposite()).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(level, chunk, ox, floor, oz, shedDoor.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunk, ox, floor + 1, oz, shedDoor.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        int[] barrel = shedBarrel(seed, water);
        if (put(level, chunk, barrel[0], floor, barrel[1], Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP))) {
            fill(level, new BlockPos(x + barrel[0], floor, z + barrel[1]), List.of(new ItemStack(Items.COD, 2), new ItemStack(Items.FISHING_ROD),
                    new ItemStack(Items.STRING, 3)));
        }
        put(level, chunk, at[0] + side.getStepX() * 3, floor + 1, at[1] + side.getStepZ() * 3, Blocks.COBWEB.defaultBlockState());
        put(level, chunk, at[0], floor + 2, at[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** The net shed's barrel: inside it, at its back. */
    public static int[] shedBarrel(long seed, int water) {
        int[] at = shed(seed, water);
        Direction out = stairOut(seed);
        return new int[] {at[0] - out.getStepX(), at[1] - out.getStepZ()};
    }

    private static void fill(WorldGenLevel level, BlockPos pos, List<ItemStack> items) {
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 2 % container.getContainerSize(), items.get(i));
        }
    }
}
