package dev.adrift.world;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import dev.adrift.story.Fleet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** The fleet's lost boats, where {@link Fleet#at} puts them: the structure set looks at every chunk, as the lights' does. */
public class DerelictStructure extends Structure {
    public static final MapCodec<DerelictStructure> CODEC = simpleCodec(DerelictStructure::new);

    public DerelictStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        for (int n = 0; n < Fleet.COUNT; n++) {
            BlockPos at = Fleet.at(context.seed(), n);
            if (at.getX() >> 4 != context.chunkPos().x() || at.getZ() >> 4 != context.chunkPos().z()) continue;
            var generator = context.chunkGenerator();
            int water = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()) - 1;
            int floor = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            if (water - floor < 3) return Optional.empty();
            int boat = n;
            int turn = (int) Math.floorMod(context.seed() * 31 + n * 7L, 4L);
            return Optional.of(new GenerationStub(at.atY(water), builder -> builder.addPiece(new DerelictPiece(boat, at.getX(), at.getZ(), water, turn))));
        }
        return Optional.empty();
    }

    @Override
    public StructureType<?> type() {
        return ModRegistry.DERELICT.get();
    }
}
