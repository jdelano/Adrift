package dev.adrift.predator;

import dev.adrift.Adrift;
import dev.adrift.hold.Hold;
import dev.adrift.raft.RaftEntity;
import dev.adrift.registry.ModRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * When the predator ({@link Scarback}) comes. Not on Peaceful.
 *
 * <ul>
 *   <li><b>Swimmers</b> (John's call): a player in deep water (4 blocks or more), off the raft, is always hunted in
 *       the end, but never right away: after {@link #SWIM_MIN} to {@link #SWIM_MAX} ticks of swimming one is sent after
 *       them, and it bites until they're eaten, climb out, or drive it off. A short dip doesn't reset the clock; ten
 *       seconds out of the water does. Driven off, another comes after a fresh wait, if they're still swimming. So a
 *       short swim is safe, a long one isn't, and nobody swims to an island far off.
 *   <li><b>Rafts:</b> one with a player near is visited now and then ({@link #RAFT_FIRST} then {@link #RAFT_EVERY},
 *       give or take a third) by one that chews an edge plank with nothing on it until it breaks, unless it's hit.
 *       With no such plank (a raft that's only its core, say), it circles a while and goes.
 *   <li><b>Storms</b> (John's call: storms bring the eel; the raft's sea, which Storms' wind raises): in a rough sea the
 *       visits come sooner ({@link #stormRate}, up to four times in a hurricane's) and the eel chews faster
 *       ({@link #biteEvery}); in a gale it goes for a second plank before it leaves, and a school of {@link Gnawfin}s
 *       comes for the planks ({@link #SCHOOL_FIRST} of it, then every {@link #SCHOOL_EVERY}).
 * </ul>
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Predator {
    /** Least and most swimming, in ticks, before the hunt: 15 to 45 seconds. */
    public static final int SWIM_MIN = 30 * 20, SWIM_MAX = 60 * 20;
    /** Out of the water this long, and the swimming clock starts afresh. */
    public static final int DRY_RESET = 10 * 20;
    /** How deep the water under a swimmer must be, in blocks. */
    public static final int DEEP = 4;
    /** The first raft visit, then the ones after, in ticks (each give or take a third): 10 minutes, then 7. */
    public static final int RAFT_FIRST = 10 * 60 * 20, RAFT_EVERY = 7 * 60 * 20;
    /** How long a plank takes to chew through, in ticks. */
    public static final int CHEW = 12 * 20;
    /** How far off a predator is sent from, and a gnawfin school, in blocks. */
    private static final double SENT_FROM = 22, SCHOOL_FROM = 14;
    /** How rough a raft's sea must be (0 to 1) for a storm to quicken the eel, and for gnawfins to come (a gale's). */
    public static final float STORMY = 0.3F, GALE_SEA = 0.5F;
    /** A gale's sea this long before the first gnawfin school, then between schools, in ticks (give or take a third). */
    public static final int SCHOOL_FIRST = 30 * 20, SCHOOL_EVERY = 3 * 60 * 20;
    /** How many fish in a school, least and most. */
    public static final int SCHOOL_MIN = 4, SCHOOL_MAX = 6;

    /** For the in-game test: the next swimming clock's length, the chewing time, and whether visits happen at all. */
    public static Integer testSwimDelay;
    public static Integer testChew;
    public static boolean enabled = true;

    private static final Map<UUID, Integer> swimLeft = new HashMap<>();
    private static final Map<UUID, Integer> dry = new HashMap<>();
    private static final Map<UUID, Scarback> hunters = new HashMap<>();
    private static final Map<Integer, Integer> raftLeft = new HashMap<>();
    private static final Map<Integer, Scarback> visitors = new HashMap<>();
    private static final Map<Integer, Integer> schoolLeft = new HashMap<>();
    private static final Map<Integer, List<Gnawfin>> schools = new HashMap<>();

    private Predator() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (!enabled || level.getDifficulty() == Difficulty.PEACEFUL) return;
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) continue;
            UUID id = player.getUUID();
            if (swimming(player)) {
                dry.remove(id);
                Scarback hunter = hunters.get(id);
                if (hunter != null && hunter.isAlive() && hunter.mode() == Scarback.Mode.HUNT) continue;
                int left = swimLeft.computeIfAbsent(id, key -> swimDelay(random)) - 1;
                if (left > 0) {
                    swimLeft.put(id, left);
                } else {
                    Scarback sent = send(level, player.position(), random);
                    if (sent != null) {
                        sent.hunt(player);
                        hunters.put(id, sent);
                        swimLeft.remove(id);
                    } else {
                        swimLeft.put(id, 20);
                    }
                }
            } else if (dry.merge(id, 1, Integer::sum) > DRY_RESET) {
                swimLeft.remove(id);
            }
        }
        // Rafts with a player near.
        for (RaftEntity raft : rafts(level)) {
            // A raft with a warding lantern lit isn't visited while it burns.
            if (warded(raft)) continue;
            int key = raft.raft();
            school(level, raft, key, random);
            Scarback visitor = visitors.get(key);
            if (visitor != null && visitor.isAlive()) continue;
            // In a storm the visit comes sooner.
            int left = raftLeft.computeIfAbsent(key, k -> spread(RAFT_FIRST, random)) - stormRate(raft);
            if (left > 0) {
                raftLeft.put(key, left);
                continue;
            }
            Scarback sent = send(level, raft.position(), random);
            if (sent != null) {
                sent.visit(raft, pickPlank(raft, random));
                visitors.put(key, sent);
                raftLeft.put(key, spread(RAFT_EVERY, random));
            } else {
                raftLeft.put(key, 20);
            }
        }
    }

    /** Sends a raft its visit now (the in-game test). */
    public static void visitNow(int raft) {
        raftLeft.put(raft, 1);
        visitors.remove(raft);
    }

    /** A raft's visiting eel, if it's still alive (the in-game test). */
    public static Scarback visitor(int raft) {
        Scarback visitor = visitors.get(raft);
        return visitor != null && visitor.isAlive() ? visitor : null;
    }

    /** How long until a raft's next visit, in ticks of its clock (the in-game test), or -1 if it has none yet. */
    public static int visitLeft(int raft) {
        return raftLeft.getOrDefault(raft, -1);
    }

    /** Sends a raft its gnawfin school as soon as its sea is a gale's (the in-game test). */
    public static void schoolNow(int raft) {
        schoolLeft.put(raft, 1);
        schools.remove(raft);
    }

    /** A raft's gnawfin school, those still alive (the in-game test). */
    public static List<Gnawfin> school(int raft) {
        List<Gnawfin> school = schools.getOrDefault(raft, List.of());
        return school.stream().filter(Gnawfin::isAlive).toList();
    }

    /**
     * How many ticks the eel's visit clock runs on for each tick, in a raft's sea: one in a calm, and from a stormy sea
     * ({@link #STORMY}) up, one and three more times the sea (four in a hurricane's).
     */
    public static int stormRate(RaftEntity raft) {
        float sea = raft.sea();
        return sea < STORMY ? 1 : 1 + Math.round(3 * sea);
    }

    /** How often a visiting eel bites its plank, in ticks: a quarter of its chew, and in a storm quicker, to twice as quick. */
    static int biteEvery(RaftEntity raft) {
        int every = Math.max(1, chewTicks() / (dev.adrift.raft.RaftPlankBlock.MAX_DAMAGE + 1));
        float sea = raft.sea();
        return sea < STORMY ? every : Math.max(1, Math.round(every / (1 + sea)));
    }

    /**
     * A raft's gnawfin school: in a gale's sea, once its clock has run down (it runs only then), a school is sent, and
     * everyone aboard is told; the next comes a while after this one's gone.
     */
    private static void school(ServerLevel level, RaftEntity raft, int key, RandomSource random) {
        List<Gnawfin> school = schools.get(key);
        if (school != null) {
            school.removeIf(fish -> !fish.isAlive());
            if (!school.isEmpty()) return;
            schools.remove(key);
        }
        if (raft.sea() < GALE_SEA) return;
        int left = schoolLeft.computeIfAbsent(key, k -> spread(SCHOOL_FIRST, random)) - 1;
        if (left > 0) {
            schoolLeft.put(key, left);
            return;
        }
        List<Gnawfin> sent = sendSchool(level, raft, random);
        if (sent.isEmpty()) {
            schoolLeft.put(key, 20);
            return;
        }
        schools.put(key, new ArrayList<>(sent));
        schoolLeft.put(key, spread(SCHOOL_EVERY, random));
        for (ServerPlayer player : level.players()) {
            if (raft.isAboard(player.position(), raft.position(), raft.getYRot()) || player.distanceTo(raft) < 24) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.gnawfins"));
            }
        }
        level.playSound(null, raft.getX(), raft.getY(), raft.getZ(), net.minecraft.sounds.SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.HOSTILE, 1.2F, 1.4F);
    }

    /** A school of gnawfins set in the water about {@link #SCHOOL_FROM} blocks off a raft, each for a plank; none if there's nowhere. */
    private static List<Gnawfin> sendSchool(ServerLevel level, RaftEntity raft, RandomSource random) {
        Vec3 from = deepSpot(level, raft.position(), SCHOOL_FROM, random);
        List<Gnawfin> school = new ArrayList<>();
        if (from == null) return school;
        int count = SCHOOL_MIN + random.nextInt(SCHOOL_MAX - SCHOOL_MIN + 1);
        for (int i = 0; i < count; i++) {
            Gnawfin fish = new Gnawfin(ModRegistry.GNAWFIN.get(), level);
            fish.setPos(from.x + random.nextDouble() * 3 - 1.5, from.y + random.nextDouble(), from.z + random.nextDouble() * 3 - 1.5);
            fish.setYRot((float) Math.toDegrees(Math.atan2(raft.getZ() - from.z, raft.getX() - from.x)) - 90);
            fish.sendTo(raft, pickPlank(raft, random));
            level.addFreshEntity(fish);
            school.add(fish);
        }
        return school;
    }

    /** Starts a player's swimming clock afresh (the in-game test). */
    public static void resetSwim(Player player) {
        swimLeft.remove(player.getUUID());
        dry.remove(player.getUUID());
    }

    private static int swimDelay(RandomSource random) {
        if (testSwimDelay != null) return testSwimDelay;
        return SWIM_MIN + random.nextInt(SWIM_MAX - SWIM_MIN + 1);
    }

    private static int spread(int ticks, RandomSource random) {
        return ticks * 2 / 3 + random.nextInt(ticks * 2 / 3 + 1);
    }

    static int chewTicks() {
        return testChew != null ? testChew : CHEW;
    }

    /**
     * Whether a player is swimming in deep water, off any raft: the water they're in is at least {@link #DEEP} blocks
     * from its surface to its floor (so diving to the seabed is no hiding place, and wading on an island's shelf is safe).
     */
    public static boolean swimming(Player player) {
        if (!player.isInWater()) return false;
        BlockPos feet = player.blockPosition();
        int depth = 0;
        for (int down = 0; down < 64 && depth < DEEP && player.level().getFluidState(feet.below(down)).is(FluidTags.WATER); down++) depth++;
        for (int up = 1; up < 64 && depth < DEEP && player.level().getFluidState(feet.above(up)).is(FluidTags.WATER); up++) depth++;
        if (depth < DEEP) return false;
        // Near a warding lantern's light, or inside the drowned tower's walls, out of its reach.
        if (nearWard(player)) return false;
        if (player.level() instanceof net.minecraft.server.level.ServerLevel server && dev.adrift.story.DrownedTower.inside(server.getSeed(), feet)) return false;
        for (RaftEntity raft : player.level().getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(32))) {
            if (raft.isAboard(player.position(), raft.position(), raft.getYRot())) return false;
        }
        return true;
    }

    /** Whether the raft carries a warding lantern that's lit (story/WardLanternBlock). */
    public static boolean warded(RaftEntity raft) {
        for (var state : raft.grid().values()) {
            if (state.is(dev.adrift.registry.ModRegistry.WARD_LANTERN.get()) && state.getValue(dev.adrift.story.WardLanternBlock.LIT)) return true;
        }
        return false;
    }

    /** Whether an entity is within a lit warding lantern's reach (one on a raft, its light where the raft is). */
    public static boolean nearWard(net.minecraft.world.entity.Entity entity) {
        double reach = dev.adrift.story.WardLanternBlock.REACH;
        for (RaftEntity raft : entity.level().getEntitiesOfClass(RaftEntity.class, entity.getBoundingBox().inflate(reach + 8))) {
            if (warded(raft) && raft.position().distanceTo(entity.position()) < reach) return true;
        }
        return false;
    }

    private static List<RaftEntity> rafts(ServerLevel level) {
        List<RaftEntity> found = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            for (RaftEntity raft : level.getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(48))) {
                if (!found.contains(raft)) found.add(raft);
            }
        }
        return found;
    }

    /** Sets a predator in the water about {@link #SENT_FROM} blocks from a point, a few blocks down; null if there's nowhere. */
    private static Scarback send(ServerLevel level, Vec3 near, RandomSource random) {
        Vec3 at = deepSpot(level, near, SENT_FROM, random);
        if (at == null) return null;
        Scarback scarback = new Scarback(ModRegistry.SCARBACK.get(), level);
        scarback.setPos(at.x, at.y, at.z);
        scarback.setYRot((float) Math.toDegrees(Math.atan2(near.z - at.z, near.x - at.x)) - 90);
        level.addFreshEntity(scarback);
        return scarback;
    }

    /** A spot in deep water a distance from a point, a few blocks down, tried all round it; null if there's nowhere. */
    private static Vec3 deepSpot(ServerLevel level, Vec3 near, double distance, RandomSource random) {
        double start = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 12; i++) {
            double angle = start + i * Math.PI / 6;
            int x = (int) Math.floor(near.x + Math.cos(angle) * distance), z = (int) Math.floor(near.z + Math.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, 0, z))) continue;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            int y = top - 3;
            boolean deep = true;
            for (int at = y - 1; at <= top; at++) deep &= level.getFluidState(new BlockPos(x, at, z)).is(FluidTags.WATER);
            if (deep) return new Vec3(x + 0.5, y + 0.2, z + 0.5);
        }
        return null;
    }

    /**
     * Whether a block of a raft can be chewed: a raft plank (not a reinforced one) in its floor, at its edge, whatever
     * stands on it (John's call: covering the deck doesn't save it; what stood on it falls when it goes: {@link #bite}).
     */
    public static boolean bitable(RaftEntity raft, BlockPos local) {
        if (local.getY() != 0 || !raft.blockAt(local).is(ModRegistry.RAFT_PLANK.get())) return false;
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (raft.blockAt(local.relative(side)).isAir()) return true;
        }
        return false;
    }

    /** An edge plank the eel could bite, at random (the test's, if it's one); null if none. */
    static BlockPos pickPlank(RaftEntity raft, RandomSource random) {
        List<BlockPos> planks = new ArrayList<>();
        for (BlockPos local : raft.grid().keySet()) {
            if (bitable(raft, local)) planks.add(local.immutable());
        }
        if (testPlank != null && planks.contains(testPlank)) return testPlank;
        return planks.isEmpty() ? null : planks.get(random.nextInt(planks.size()));
    }

    /** For the in-game test: the plank the next visit goes for, if it can be bitten. */
    public static BlockPos testPlank;

    /**
     * A bite out of a plank: it's marked (its damage one more), or, bitten through, gone (eaten, with no drop). Whether it
     * broke.
     */
    static boolean bite(ServerLevel level, RaftEntity raft, BlockPos local) {
        ServerLevel hold = level.getServer().getLevel(Hold.HOLD);
        if (hold == null) return false;
        BlockPos at = raft.origin().offset(local);
        var state = hold.getBlockState(at);
        if (state.is(ModRegistry.RAFT_PLANK.get()) && state.getValue(dev.adrift.raft.RaftPlankBlock.DAMAGE) < dev.adrift.raft.RaftPlankBlock.MAX_DAMAGE) {
            hold.setBlock(at, state.setValue(dev.adrift.raft.RaftPlankBlock.DAMAGE, state.getValue(dev.adrift.raft.RaftPlankBlock.DAMAGE) + 1), 3);
            return false;
        }
        hold.removeBlock(at, false);
        // What stood on it falls: broken where it was, its drops into the sea there (or onto the deck beside).
        for (int up = 1; up <= Hold.ABOVE; up++) {
            BlockPos above = at.above(up);
            if (hold.getBlockState(above).isAir()) break;
            hold.destroyBlock(above, true);
        }
        return true;
    }

    /**
     * A wave breaking over a raft in a hurricane's seas (John's call: storms at sea): it cracks an edge plank as a bite
     * does, the same planks (a carbon-infused plank holds), and everyone aboard is told. Whether it broke one off.
     */
    public static boolean wave(ServerLevel level, RaftEntity raft) {
        BlockPos local = pickPlank(raft, level.getRandom());
        if (local == null) return false;
        boolean broke = bite(level, raft, local);
        var at = raft.localToWorld(new Vec3(local.getX(), 0.5, local.getZ()));
        level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.WEATHER, 1.6F, 0.6F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, at.x, at.y + 0.5, at.z, 40, 0.8, 0.3, 0.8, 0.2);
        for (var player : level.players()) {
            if (raft.isAboard(player.position(), raft.position(), raft.getYRot())) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(broke ? "message.adrift.wave_broke" : "message.adrift.wave_cracked"));
            }
        }
        return broke;
    }

    /** A bite, for the in-game test. */
    public static boolean biteForTest(ServerLevel level, RaftEntity raft, BlockPos local) {
        return bite(level, raft, local);
    }

    /** The predators near a point (the in-game test). */
    public static List<Scarback> near(ServerLevel level, Vec3 at, double range) {
        return level.getEntitiesOfClass(Scarback.class, new AABB(at, at).inflate(range));
    }
}
