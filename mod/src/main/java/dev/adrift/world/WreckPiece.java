package dev.adrift.world;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Wrecks;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A wreck (DESIGN, "Exploring": wrecks hold loot, story notes and salvaged plans): a boat the fog put on the rocks, lying
 * on a shelf of rock that juts from an island's underwater cliff, {@link #KEEL_DEPTH} blocks down, along the cliff, her
 * back broken (the bow a block lower), her sides holed, her mast a stump. In her hold a chest of cargo
 * ({@code data/adrift/loot_table/chests/wreck.json}); under her after deck the captain's chest, with the ship's log
 * ({@link Wrecks}, drafts for John) and a plan. One island in three has one ({@link IslandStructure}).
 *
 * <p>It only ever replaces water, so where it meets the island it's wedged against the rock rather than cut into it, and
 * nothing of it comes within eight blocks of the surface, so a raft passes over it.
 */
public class WreckPiece extends StructurePiece {
    /** How far below the water's top block her keel lies. */
    public static final int KEEL_DEPTH = 12;
    /** The cargo chest's loot. */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> CARGO =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, dev.adrift.Adrift.id("chests/wreck"));
    private static final int HALF_LENGTH = 7, HALF_WIDTH = 4;

    private final int x, z, keel, floor, bow;
    private final boolean alongX;
    private final long seed;
    /** Her log, if she's a ship of the story's own (the Tern, on the Third's reef); else one by her seed. */
    private final String log;

    public WreckPiece(int x, int z, int keel, int floor, boolean alongX, int bow, long seed) {
        this(x, z, keel, floor, alongX, bow, seed, "");
    }

    public WreckPiece(int x, int z, int keel, int floor, boolean alongX, int bow, long seed, String log) {
        super(ModRegistry.WRECK_PIECE.get(), 0, box(x, z, keel, floor, alongX));
        this.x = x;
        this.z = z;
        this.keel = keel;
        this.floor = floor;
        this.alongX = alongX;
        this.bow = bow;
        this.seed = seed;
        this.log = log;
    }

    public WreckPiece(CompoundTag tag) {
        super(ModRegistry.WRECK_PIECE.get(), tag);
        this.x = tag.getIntOr("X", 0);
        this.z = tag.getIntOr("Z", 0);
        this.keel = tag.getIntOr("Keel", 50);
        this.floor = tag.getIntOr("Floor", 0);
        this.alongX = tag.getBooleanOr("AlongX", true);
        this.bow = tag.getIntOr("Bow", 1);
        this.seed = tag.getLongOr("Seed", 0);
        this.log = tag.getStringOr("Log", "");
    }

    private static BoundingBox box(int x, int z, int keel, int floor, boolean alongX) {
        int hx = alongX ? HALF_LENGTH : HALF_WIDTH, hz = alongX ? HALF_WIDTH : HALF_LENGTH;
        return new BoundingBox(x - hx, Math.min(floor, keel) - 16, z - hz, x + hx, keel + 5, z + hz);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Keel", keel);
        tag.putInt("Floor", floor);
        tag.putBoolean("AlongX", alongX);
        tag.putInt("Bow", bow);
        tag.putLong("Seed", seed);
        if (!log.isEmpty()) tag.putString("Log", log);
    }

    /**
     * A wreck beside the island, or none if its water's too shallow: on the cliff below the shelf's edge along one of
     * the island's angles, lying along the cliff.
     */
    public static WreckPiece beside(IslandPiece island, RandomSource random) {
        int keel = island.water() - KEEL_DEPTH;
        if (keel - 2 <= island.floor()) return null;
        double angle = random.nextDouble() * Math.PI * 2;
        BlockPos lip = null;
        for (float d = 0.9F; d <= IslandPiece.SKIRT + 0.5F; d += 0.02F) {
            BlockPos spot = island.at(angle, d);
            if (island.heightAt(spot.getX(), spot.getZ()) >= keel) lip = spot;
            else if (lip != null) break;
        }
        if (lip == null) return null;
        double ox = lip.getX() - island.x(), oz = lip.getZ() - island.z(), length = Math.max(1, Math.sqrt(ox * ox + oz * oz));
        boolean alongX = Math.abs(oz) > Math.abs(ox);
        int mx = lip.getX() + (int) Math.round(ox / length * 5), mz = lip.getZ() + (int) Math.round(oz / length * 5);
        return new WreckPiece(mx, mz, keel, island.floor(), alongX, random.nextBoolean() ? 1 : -1, random.nextLong());
    }

    /** Where in the world a point of hers is: u along her from stern (-) to bow (+), v across, h up from the keel. */
    private BlockPos at(int u, int v, int h) {
        int du = u * bow;
        return alongX ? new BlockPos(x + du, keel + h + sag(u), z + v) : new BlockPos(x + v, keel + h + sag(u), z + du);
    }

    /** Her broken back: the bow lies a block lower. */
    private static int sag(int u) {
        return u >= 2 ? -1 : 0;
    }

    /** The captain's chest, under the after deck. */
    public BlockPos captainsChest() {
        return at(-3, 0, 1);
    }

    /** The cargo chest, in the hold. */
    public BlockPos cargoChest() {
        return at(3, 1, 1);
    }

    /** Puts a block where there's water now (never into the island), if it's in the chunk being built. */
    private void put(WorldGenLevel level, BoundingBox chunk, BlockPos pos, BlockState state) {
        if (!chunk.isInside(pos) || !level.getFluidState(pos).isSource() || !level.getBlockState(pos).is(Blocks.WATER)) return;
        level.setBlock(pos, state, 2);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        // The rock she struck: a shelf jutting from the cliff, sand on top, from the seafloor up to under her.
        for (int u = -HALF_LENGTH + 1; u <= HALF_LENGTH - 1; u++) {
            for (int v = -HALF_WIDTH + 1; v <= HALF_WIDTH - 1; v++) {
                if (Math.abs(u) == HALF_LENGTH - 1 && Math.abs(v) == HALF_WIDTH - 1) continue;
                BlockPos top = at(u, v, -1);
                if (!chunk.isInside(top)) continue;
                int bottom = level.getHeight(level instanceof net.minecraft.server.level.ServerLevel ? Heightmap.Types.OCEAN_FLOOR
                        : Heightmap.Types.OCEAN_FLOOR_WG, top.getX(), top.getZ());
                for (int y = bottom; y <= top.getY(); y++) {
                    put(level, chunk, top.atY(y), y == top.getY() ? Blocks.SAND.defaultBlockState() : Blocks.STONE.defaultBlockState());
                }
            }
        }
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState(), dark = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        for (int u = -5; u <= 5; u++) {
            for (int v = -2; v <= 2; v++) {
                // The same block each time, whichever chunk builds it.
                RandomSource cell = RandomSource.create(seed ^ (u * 341873128712L + v * 132897987541L));
                BlockState wood = cell.nextFloat() < 0.3F ? dark : plank;
                boolean holed = cell.nextFloat() < 0.18F;
                // The keel and bottom boards.
                if (Math.abs(v) <= 1 && Math.abs(u) <= 4 || v == 0 && Math.abs(u) == 5) put(level, chunk, at(u, v, 0), wood);
                // Her sides, narrowing to the stem and the stern post.
                boolean side = Math.abs(u) <= 3 ? Math.abs(v) == 2 : Math.abs(u) == 4 ? Math.abs(v) == 1 : Math.abs(u) == 5 && v == 0;
                for (int h = 1; h <= 2; h++) {
                    if (side && !(holed && h == 2) && !(cell.nextFloat() < 0.1F)) put(level, chunk, at(u, v, h), wood);
                }
                // The gunwale, and the after deck over the captain's cabin; both holed.
                if (Math.abs(u) <= 3 && Math.abs(v) == 2 && cell.nextFloat() > 0.3F) put(level, chunk, at(u, v, 3), wood);
                if (u >= -4 && u <= -1 && Math.abs(v) <= 1 && cell.nextFloat() > 0.25F) put(level, chunk, at(u, v, 3), wood);
            }
        }
        // The mast, broken off.
        for (int h = 1; h <= 4; h++) put(level, chunk, at(1, 0, h), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        // The cargo, and the captain's chest.
        Direction across = alongX ? Direction.SOUTH : Direction.EAST;
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true);
        BlockPos cargo = cargoChest();
        if (chunk.isInside(cargo) && level.getBlockState(cargo).is(Blocks.WATER)) {
            level.setBlock(cargo, chest.setValue(ChestBlock.FACING, across.getOpposite()), 2);
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed + 1), cargo, CARGO);
        }
        BlockPos captain = captainsChest();
        if (chunk.isInside(captain) && level.getBlockState(captain).is(Blocks.WATER)) {
            level.setBlock(captain, chest.setValue(ChestBlock.FACING, alongX ? (bow > 0 ? Direction.EAST : Direction.WEST) : (bow > 0 ? Direction.SOUTH : Direction.NORTH)), 2);
            if (level.getBlockEntity(captain) instanceof Container container) {
                List<ItemStack> items = Wrecks.captainsChest(seed, log);
                for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) container.setItem(i * 3 % container.getContainerSize(), items.get(i));
            }
        }
    }
}
