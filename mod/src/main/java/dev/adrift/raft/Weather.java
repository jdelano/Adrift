package dev.adrift.raft;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * The weather at sea (John's call: storms at sea, his Storms mod's weather, which is in the pack): the wind there, and the
 * storms about, read from Storms when it's loaded ({@link StormsBridge}); without it, still air and none. If Storms' classes
 * ever don't match what Adrift expects, it says so once and carries on without them.
 */
public final class Weather {
    /** What a storm is, for the radar: rain (a rain storm or a thunderstorm), a hurricane, or another kind. */
    public static final int RAIN = 0, HURRICANE = 1, OTHER = 2;
    private static boolean on = ModList.get() != null && ModList.get().isLoaded("storms");

    private Weather() {}

    /** A storm: where its middle is, how wide it is (blocks), and what it is. */
    public record Storm(double x, double z, double radius, int kind) {}

    /** Whether there's weather to read (Storms is loaded, and its classes are as expected). */
    public static boolean on() {
        return on;
    }

    /** The wind at a place, in metres a second, level; still air without Storms. */
    public static Vec3 wind(ServerLevel level, Vec3 at) {
        if (!on) return Vec3.ZERO;
        try {
            return StormsBridge.wind(level, at);
        } catch (LinkageError | RuntimeException e) {
            off(e);
            return Vec3.ZERO;
        }
    }

    /** The storms in a level; none without Storms. */
    public static List<Storm> storms(ServerLevel level) {
        if (!on) return List.of();
        try {
            return StormsBridge.storms(level);
        } catch (LinkageError | RuntimeException e) {
            off(e);
            return List.of();
        }
    }

    private static void off(Throwable e) {
        on = false;
        dev.adrift.Adrift.LOGGER.warn("Storms' weather can't be read (its classes aren't as Adrift expects); the raft carries on without it", e);
    }
}
