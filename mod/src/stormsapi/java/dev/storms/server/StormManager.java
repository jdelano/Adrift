package dev.storms.server;

import dev.storms.sim.StormState;
import java.util.Collection;
import net.minecraft.server.level.ServerLevel;

/** A stub of Storms' class of this name (see the build's stormsapi source set): only what Adrift calls. */
public final class StormManager {
    private StormManager() {}

    public static StormManager existing(ServerLevel level) {
        throw new UnsupportedOperationException("a stub");
    }

    public Collection<StormState> storms() {
        throw new UnsupportedOperationException("a stub");
    }
}
