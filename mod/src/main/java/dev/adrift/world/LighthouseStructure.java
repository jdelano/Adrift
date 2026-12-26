package dev.adrift.world;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The nine lighthouses, each where {@link Lighthouses#at} puts it: the structure set looks at every chunk, and this
 * finds the light whose tower is in it (if any), and builds its island and then its lighthouse ({@link LighthousePiece}).
 */
public class LighthouseStructure extends Structure {
    public static final MapCodec<LighthouseStructure> CODEC = simpleCodec(LighthouseStructure::new);

    public LighthouseStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            BlockPos at = Lighthouses.at(context.seed(), n);
            if (at.getX() >> 4 != context.chunkPos().x() || at.getZ() >> 4 != context.chunkPos().z()) continue;
            var generator = context.chunkGenerator();
            int surface = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            int floor = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            int water = surface - 1;
            IslandPiece island = new IslandPiece(at.getX(), at.getZ(), water, floor, Lighthouses.A, Lighthouses.B, 0, Lighthouses.PEAK, context.seed() ^ n);
            LighthousePiece lighthouse = new LighthousePiece(n, at.getX(), at.getZ(), water, context.seed());
            return Optional.of(new GenerationStub(at.atY(water), builder -> {
                builder.addPiece(island);
                builder.addPiece(lighthouse);
            }));
        }
        return Optional.empty();
    }

    @Override
    public StructureType<?> type() {
        return ModRegistry.LIGHTHOUSE.get();
    }
}
