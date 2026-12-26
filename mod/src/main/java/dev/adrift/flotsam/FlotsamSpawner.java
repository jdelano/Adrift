package dev.adrift.flotsam;

import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.RaftEntity;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Sets flotsam afloat around each raft with a player near, where its drift will carry it past the raft: ahead of a
 * drifting raft (which overtakes it), upwind of an anchored one (which it drifts up to). About half comes straight at
 * the raft and slides round its edge, in reach; the rest passes further off, for the hook.
 */
public final class FlotsamSpawner {
    /** Ticks between pieces, per raft. */
    public static final int EVERY = 50;
    /** No more than this many pieces afloat within 64 blocks of a raft. */
    public static final int MOST = 24;
    /** How far off, along its way past the raft, a piece starts. */
    private static final double DISTANCE = 32;
    /** Whether pieces are set afloat (the in-game test turns it off, so none gets in the way of its clicks). */
    public static boolean enabled = true;

    private FlotsamSpawner() {}

    /** Called every tick for each ship, on the server. */
    public static void tick(RaftEntity raft) {
        if (!enabled || !(raft.level() instanceof ServerLevel level) || (raft.tickCount + raft.getId()) % EVERY != 0) return;
        if (level.getNearestPlayer(raft, 128) == null) return;
        if (level.getEntitiesOfClass(FlotsamEntity.class, raft.getBoundingBox().inflate(64)).size() >= MOST) return;
        RandomSource random = raft.getRandom();
        Vec3 current = RaftWorld.current(level);
        Vec3 raftMoving = raft.position().subtract(raft.xo, raft.yo, raft.zo);
        // How a piece moves seen from the raft, which sets where it has to start to come past.
        Vec3 past = current.scale(FlotsamEntity.DRIFT).subtract(raftMoving);
        Vec3 way = past.horizontalDistanceSqr() > 1.0E-6 ? past.normalize() : current.lengthSqr() > 0 ? current.normalize() : new Vec3(1, 0, 0);
        Vec3 side = new Vec3(-way.z, 0, way.x);
        double edge = raft.radius() + 1;
        double across = random.nextBoolean() ? (random.nextDouble() * 2 - 1) * edge : (edge + random.nextDouble() * 14) * (random.nextBoolean() ? 1 : -1);
        Vec3 at = raft.position().subtract(way.scale(DISTANCE)).add(side.scale(across));
        BlockPos column = BlockPos.containing(at.x, 0, at.z);
        if (!level.isLoaded(column)) return;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
        if (!level.getBlockState(column.atY(top)).is(Blocks.WATER)) return;
        FlotsamEntity piece = new FlotsamEntity(ModRegistry.FLOTSAM.get(), level);
        piece.setItem(pick(random));
        piece.setPos(at.x, top + FlotsamEntity.AFLOAT, at.z);
        piece.setYRot(random.nextFloat() * 360);
        level.addFreshEntity(piece);
    }

    /** What floats by: mostly driftwood, then plastic, scrap and seaweed, now and then food or a barrel. */
    static ItemStack pick(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 34) return new ItemStack(ModRegistry.DRIFTWOOD.get(), 1 + random.nextInt(2));
        if (roll < 54) return new ItemStack(ModRegistry.PLASTIC.get());
        if (roll < 69) return new ItemStack(ModRegistry.SCRAP.get());
        if (roll < 82) return new ItemStack(Items.KELP, 1 + random.nextInt(2));
        if (roll < 92) {
            Item[] food = {Items.POTATO, Items.CARROT, Items.BEETROOT, Items.MELON_SLICE};
            return new ItemStack(food[random.nextInt(food.length)]);
        }
        // One in fifty, a letter in a bottle (the story: see story/MessageBottleItem).
        if (roll < 94) return new ItemStack(ModRegistry.MESSAGE_BOTTLE.get());
        return new ItemStack(Items.BARREL);
    }
}
