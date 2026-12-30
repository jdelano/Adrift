package dev.adrift.story;

import net.minecraft.world.phys.Vec3;

/**
 * The epilogue's camera path (see {@link Epilogue}): through its key shots, close on the survivors on the Rise, pulling
 * back as the sea drains, the pan along the valley looking out over the plain to its horizon, and the push in on the town. One smooth curve through them all
 * (a cubic Hermite spline, each key's speed taken from its neighbours), easing in only at its start and out only at its
 * end, so it never stops between shots; where it looks follows a curve of its own. Each player's game works it out
 * every frame ({@code client/EpilogueClient}), so the shot glides however the server is doing; the server works out the
 * same, for its camera entity, which the players' loaded chunks follow.
 */
public final class EpilogueCamera {
    /** Where the camera is and which way it looks. */
    public record Pose(double x, double y, double z, float yaw, float pitch) {}

    private static final int IX = EpilogueScene.ISLAND_X, IZ = EpilogueScene.ISLAND_Z, TOP = EpilogueScene.ISLAND_TOP;
    /** The key shots' times, in ticks from the scene's start. */
    private static final int[] MARKS = {0, 220, Epilogue.PAN, Epilogue.PAN_END, Epilogue.END};
    /** Where the camera is at each key shot, and what it looks at (relative to the scene's origin). */
    private static final Vec3[] AT = {
            new Vec3(IX + 0.5, TOP + 2.6, IZ + 9.5),
            new Vec3(IX - 4, TOP + 7, IZ + 21),
            new Vec3(IX + 8, 86, 66),
            new Vec3(196, 84, 64),
            new Vec3(204, 76, 46)};
    private static final Vec3[] LOOK = {
            new Vec3(IX + 0.5, TOP + 2.4, IZ + 1.5),
            new Vec3(IX + 0.5, TOP + 1.8, IZ + 1.5),
            new Vec3(IX + 52, 46, -40),
            new Vec3(238, 45, -40),
            new Vec3(208, 45, -12)};

    private EpilogueCamera() {}

    /** The camera at a time (ticks from the scene's start, fractions too), the scene's origin at ox, oy, oz. */
    public static Pose at(double ox, double oy, double oz, double t) {
        t = Math.max(0, Math.min(MARKS[MARKS.length - 1], t));
        Vec3 pos = curve(AT, t), look = curve(LOOK, t);
        Vec3 to = look.subtract(pos);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        return new Pose(pos.x + ox, pos.y + oy, pos.z + oz, yaw, pitch);
    }

    private static Vec3 curve(Vec3[] keys, double t) {
        int k = 0;
        while (k < MARKS.length - 2 && t >= MARKS[k + 1]) k++;
        double d = MARKS[k + 1] - MARKS[k], u = (t - MARKS[k]) / d, u2 = u * u, u3 = u2 * u;
        Vec3 m0 = speed(keys, k).scale(d), m1 = speed(keys, k + 1).scale(d);
        return keys[k].scale(2 * u3 - 3 * u2 + 1).add(m0.scale(u3 - 2 * u2 + u)).add(keys[k + 1].scale(-2 * u3 + 3 * u2)).add(m1.scale(u3 - u2));
    }

    /** The curve's speed through key i, from its neighbours (still at the first and last). */
    private static Vec3 speed(Vec3[] keys, int i) {
        if (i == 0 || i == keys.length - 1) return Vec3.ZERO;
        return keys[i + 1].subtract(keys[i - 1]).scale(1.0 / (MARKS[i + 1] - MARKS[i - 1]));
    }
}
