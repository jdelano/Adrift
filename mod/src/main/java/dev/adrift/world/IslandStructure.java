package dev.adrift.world;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Adrift's islands (John's call): small, far apart, and convex at every height, so a raft the current pushes against
 * one slides around it and never sticks in a bay (see {@link IslandPiece} for the shape). Spread by
 * {@code data/adrift/worldgen/structure_set/islands.json}; none is placed in the current's drift lane
 * ({@link Current#inDriftLane}), or where the sea isn't deep enough to hold one.
 */
public class IslandStructure extends Structure {
    public static final MapCodec<IslandStructure> CODEC = simpleCodec(IslandStructure::new);
    /** How many islands have a wreck beside them. */
    public static final float WRECKS = 1 / 3F;

    public IslandStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var random = context.random();
        int x = context.chunkPos().getBlockX(random.nextInt(16));
        int z = context.chunkPos().getBlockZ(random.nextInt(16));
        float a = 6 + random.nextFloat() * 8;
        float b = a * (0.6F + random.nextFloat() * 0.4F);
        if (Current.inDriftLane(context.seed(), x, z, a * IslandPiece.SKIRT + 16)) return Optional.empty();
        // Nor crowding one of the story's lighthouses, which have islands of their own.
        if (Lighthouses.crowds(context.seed(), x, z)) return Optional.empty();
        var generator = context.chunkGenerator();
        int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
        // The top water block, and the seafloor's top: there must be sea, and some depth to it.
        int water = surface - 1;
        if (water - floor < 4) return Optional.empty();
        float rotation = random.nextFloat() * (float) Math.PI;
        int peak = 2 + random.nextInt(6);
        IslandPiece piece = new IslandPiece(x, z, water, floor, a, b, rotation, peak, random.nextLong());
        // One island in three has a wreck on the rocks beside it (WreckPiece).
        WreckPiece wreck = random.nextFloat() < WRECKS ? WreckPiece.beside(piece, random) : null;
        return Optional.of(new GenerationStub(new BlockPos(x, water, z), builder -> {
            builder.addPiece(piece);
            if (wreck != null) builder.addPiece(wreck);
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModRegistry.ISLAND.get();
    }
}
