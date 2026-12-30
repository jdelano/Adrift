package dev.adrift.raft;

import dev.storms.server.StormManager;
import dev.storms.sim.StormKind;
import dev.storms.sim.StormState;
import dev.storms.sim.WindField;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Storms' weather, read for the raft (see {@link Weather}): the only class of Adrift's that names Storms' own, loaded only
 * when Storms is (it's in the pack, not required).
 */
final class StormsBridge {
    private static final WindField FIELD = new WindField();
    private static final double[] OUT = new double[3];

    private StormsBridge() {}

    /** The wind at a place, in metres a second, level (Storms' own, summed over its storms there). */
    static Vec3 wind(ServerLevel level, Vec3 at) {
        StormManager manager = StormManager.existing(level);
        if (manager == null || manager.storms().isEmpty()) return Vec3.ZERO;
        synchronized (FIELD) {
            FIELD.sample(manager.storms(), at.x, at.y + 2, at.z, OUT);
            return new Vec3(OUT[0], 0, OUT[2]);
        }
    }

    /** The storms in a level, for the radar. */
    static List<Weather.Storm> storms(ServerLevel level) {
        StormManager manager = StormManager.existing(level);
        List<Weather.Storm> storms = new ArrayList<>();
        if (manager == null) return storms;
        for (StormState storm : manager.storms()) {
            int kind = storm.kind == StormKind.HURRICANE ? Weather.HURRICANE : storm.kind == StormKind.RAINSTORM || storm.kind == StormKind.SUPERCELL
                    ? Weather.RAIN : Weather.OTHER;
            storms.add(new Weather.Storm(storm.x, storm.z, storm.radius, kind));
        }
        return storms;
    }
}
