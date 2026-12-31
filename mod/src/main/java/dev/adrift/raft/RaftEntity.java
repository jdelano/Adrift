package dev.adrift.raft;

import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.mixin.ServerGamePacketListenerImplAccessor;
import dev.adrift.mixin.ServerLevelAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * A raft's ship: the raft as it sails the ocean. Its real blocks are in the {@link Hold}, where they never move, so
 * machines work there; the ship shows them where it is on the ocean, carries everyone and everything standing on it,
 * and passes on what players do to its blocks (see {@link RaftInteraction}).
 *
 * <p>The ship's position is the middle of the bottom of its core's middle block, and it turns about that point. "Local"
 * positions are relative to that block: local {@code (x, y, z)} is hold position {@code origin + (x, y, z)}, and in the
 * ship's own frame the block spans {@code x - 0.5 .. x + 0.5} across and {@code y .. y + 1} up.
 *
 * <p>Players walk on it through its {@link RaftPart}s, one collision box per block (stacked blocks with the same
 * footprint share one), which the game's own collision treats as solid. A player at a helm rides the ship and steers:
 * forward and back to speed up and slow down, left and right to turn.
 */
public class RaftEntity extends Entity implements IEntityWithComplexSpawn {
    /** The most collision boxes a raft can have; each raft keeps this many entity IDs for its parts. */
    public static final int MAX_PARTS = 1024;
    /** The top of the raft's floor, in its frame: boxes below it (the deck) are never merged with ones above. */
    private static final double DECK_TOP = 1.0 - 1.0E-6;
    /** Top speed, in blocks a tick (5 blocks a second), and in reverse. */
    public static final double MAX_SPEED = 0.25;
    /**
     * The helm's top speed with no engine, one paddle wheel with fuel, two, and three or more (John's call: a sail steers,
     * at the current's speed; an engine gives speed).
     */
    public static final double[] ENGINE_SPEEDS = {0, 0.15, 0.22, MAX_SPEED};
    public static final double MAX_REVERSE = 0.08;
    /** How much forward or back changes the speed each tick. */
    public static final double ACCEL = 0.004;
    /** How fast the raft turns, in degrees a tick, at full speed and when still. */
    public static final float TURN_FAST = 1.5F;
    public static final float TURN_SLOW = 0.5F;

    /** Ships that moved this tick on the client, for the client to carry its own player along (see RaftClient). */
    public static final List<Motion> CLIENT_MOTIONS = new ArrayList<>();

    /** A ship's move over one tick: where its pivot was and is, and which way it faced and faces. */
    public record Motion(RaftEntity raft, Vec3 oldPivot, float oldYaw, Vec3 newPivot, float newYaw) {}

    /** A change to one of the raft's blocks, sent to clients: its local position, its state, and its block entity's data. */
    public record Change(BlockPos local, int state, Optional<CompoundTag> data) {}

    /** A collision box, local: its middle across, its half widths, its bottom and top, and its blocks. */
    private record Box(double cx, double cz, double hx, double hz, double minY, double maxY, List<BlockPos> blocks) {}

    private int raft = -1;
    private BlockPos origin = BlockPos.ZERO;
    private RaftPart[] parts = new RaftPart[0];
    /** One step, so the client's ship trails the server's as little as it can. */
    private final InterpolationHandler interpolation = new InterpolationHandler(this, 1);
    /** The raft's blocks, by local position: read from the hold on the server, sent to the client. */
    private final Map<BlockPos, BlockState> grid = new HashMap<>();
    /** On the client, copies of the raft's block entities, to draw them (chests and the like). */
    private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
    /** Counts changes to the blocks, so the renderer knows when to look again. */
    private int version;
    /** For each column (x, z) the raft fills, its lowest and highest block. */
    private final Map<Long, int[]> columns = new HashMap<>();
    private final List<Box> boxes = new ArrayList<>();
    private int floor;
    private int top;
    /** Whether an anchor on the raft is down: then it doesn't move at all. */
    private boolean anchored;
    private double radius = 1;

    /** On the server: the hold positions that changed since the last tick, and whether to read the whole raft again. */
    private final Set<BlockPos> changed = new LinkedHashSet<>();
    private boolean rescan = true;

    private double speed;
    private boolean commanded;
    private double commandSpeed;
    private float commandTurn;
    /** The helm being steered from (local), and the way it faces, which is the way the raft sails; the client needs both to place the helmsman. */
    private static final EntityDataAccessor<BlockPos> HELM = SynchedEntityData.defineId(RaftEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Direction> FORWARD = SynchedEntityData.defineId(RaftEntity.class, EntityDataSerializers.DIRECTION);
    /** How rough the sea is where it is, 0 calm to 1 a hurricane's (players' games rock the raft by it). */
    private static final EntityDataAccessor<Float> SEA = SynchedEntityData.defineId(RaftEntity.class, EntityDataSerializers.FLOAT);
    /**
     * The weather (John's call: storms at sea, his Storms mod's): how far the wind pushes a raft, in blocks a tick for each
     * metre a second of it, and how much more a set sail catches; the wind past which a gale furls the sails, holds the
     * anchor no longer (it drags, a share of the push), and raises seas that break over the raft (metres a second).
     */
    public static final double PUSH = 0.0035, SAIL_CATCH = 1.5, GALE = 22, ANCHOR_HOLDS = 26, DRAG = 0.3, WAVES = 30;
    /**
     * The fastest the wind drives a raft, in blocks a tick, and how quickly it takes up the wind's push (a share a tick): a
     * raft has its weight, and eases into a gust rather than lurching with each.
     */
    public static final double STORM_TOP = 0.12, TAKE_UP = 0.05;
    /** How quickly a dropped anchor bites (a share of the raft's way taken off a tick). */
    public static final double BITE = 0.25;
    private float sea;
    /** How the wind is moving it now, in blocks a tick. */
    private Vec3 blown = Vec3.ZERO;
    /** How far it turned in its last tick, to turn its passenger with it. */
    private float lastTurn;

    public RaftEntity(EntityType<? extends RaftEntity> type, Level level) {
        super(type, level);
        // The parts' IDs follow the ship's, as the ender dragon's do, so the client and server agree on them.
        this.setId(ENTITY_COUNTER.getAndAdd(MAX_PARTS + 1) + 1);
        this.noPhysics = true;
    }

    // ---------------------------------------------------------------- the raft and its blocks

    public void setRaft(int raft) {
        this.raft = raft;
        this.origin = Hold.origin(raft);
        this.rescan = true;
    }

    public int raft() {
        return raft;
    }

    /** The hold position of the middle block of the raft's core. */
    public BlockPos origin() {
        return origin;
    }

    public Map<BlockPos, BlockState> grid() {
        return grid;
    }

    public Map<BlockPos, BlockEntity> blockEntities() {
        return blockEntities;
    }

    public int version() {
        return version;
    }

    public int boxCount() {
        return boxes.size();
    }

    public double speed() {
        return speed;
    }

    public boolean anchored() {
        return anchored;
    }

    /** How far the raft reaches from its middle, in blocks. */
    public double radius() {
        return radius;
    }

    public BlockState blockAt(BlockPos local) {
        return grid.getOrDefault(local, Blocks.AIR.defaultBlockState());
    }

    /** On the server: a block in this raft's hold changed (see the ServerLevel mixin). */
    public void holdChanged(BlockPos holdPos) {
        changed.add(holdPos.immutable());
    }

    private @Nullable ServerLevel hold() {
        return level() instanceof ServerLevel server ? server.getServer().getLevel(Hold.HOLD) : null;
    }

    /** Reads every block of the raft's region in the hold. */
    private void scan(ServerLevel hold) {
        grid.clear();
        int reach = Hold.RADIUS;
        for (int cx = (origin.getX() - reach) >> 4; cx <= (origin.getX() + reach) >> 4; cx++) {
            for (int cz = (origin.getZ() - reach) >> 4; cz <= (origin.getZ() + reach) >> 4; cz++) {
                LevelChunk chunk = hold.getChunk(cx, cz);
                for (int y = origin.getY() - Hold.BELOW; y <= origin.getY() + Hold.ABOVE; y += 16) {
                    int index = chunk.getSectionIndex(y);
                    if (index < 0 || index >= chunk.getSectionsCount()) continue;
                    LevelChunkSection section = chunk.getSection(index);
                    if (section.hasOnlyAir()) continue;
                    int baseY = chunk.getSectionYFromSectionIndex(index) << 4;
                    for (int i = 0; i < 4096; i++) {
                        int x = i & 15, z = (i >> 4) & 15, sy = i >> 8;
                        BlockState state = section.getBlockState(x, sy, z);
                        if (state.isAir()) continue;
                        BlockPos pos = new BlockPos((cx << 4) + x, baseY + sy, (cz << 4) + z);
                        if (Hold.inRegion(origin, pos)) grid.put(pos.subtract(origin), state);
                    }
                }
            }
        }
        rebuild();
        changed.clear();
        PacketDistributor.sendToPlayersTrackingEntity(this, new RaftNet.Blocks(getId(), true, allChanges(hold)));
    }

    /** Every block of the raft as changes, with its block entity's data, to send to a client. */
    private List<Change> allChanges(ServerLevel hold) {
        List<Change> all = new ArrayList<>(grid.size());
        for (Map.Entry<BlockPos, BlockState> entry : grid.entrySet()) all.add(change(hold, entry.getKey(), entry.getValue()));
        return all;
    }

    private Change change(ServerLevel hold, BlockPos local, BlockState state) {
        Optional<CompoundTag> data = Optional.empty();
        if (state.hasBlockEntity()) {
            BlockEntity blockEntity = hold.getBlockEntity(origin.offset(local));
            if (blockEntity != null) data = Optional.of(blockEntity.getUpdateTag(registryAccess()));
        }
        return new Change(local, Block.getId(state), data);
    }

    /** On the server: reads what changed in the hold since the last tick, and tells the clients. */
    private void flushChanges(ServerLevel hold) {
        if (changed.isEmpty()) return;
        List<Change> changes = new ArrayList<>();
        boolean reshaped = false;
        for (BlockPos pos : changed) {
            if (!Hold.inRegion(origin, pos)) continue;
            BlockPos local = pos.subtract(origin);
            BlockState state = hold.getBlockState(pos);
            BlockState was = grid.getOrDefault(local, Blocks.AIR.defaultBlockState());
            if (state != was) {
                reshaped = true;
                if (state.isAir()) grid.remove(local);
                else grid.put(local, state);
            }
            changes.add(change(hold, local, state));
        }
        changed.clear();
        if (reshaped) rebuild();
        if (!changes.isEmpty()) PacketDistributor.sendToPlayersTrackingEntity(this, new RaftNet.Blocks(getId(), false, changes));
    }

    /** On the client: applies changes the server sent. */
    public void applyChanges(boolean full, List<Change> changes) {
        if (full) {
            grid.clear();
            blockEntities.clear();
        }
        for (Change change : changes) {
            BlockState state = Block.stateById(change.state());
            if (state.isAir()) {
                grid.remove(change.local());
                blockEntities.remove(change.local());
                continue;
            }
            grid.put(change.local(), state);
            if (state.getBlock() instanceof EntityBlock entityBlock) {
                BlockEntity blockEntity = entityBlock.newBlockEntity(origin.offset(change.local()), state);
                if (blockEntity != null) {
                    blockEntity.setLevel(level());
                    change.data().ifPresent(tag -> blockEntity.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING, registryAccess(), tag)));
                    blockEntities.put(change.local(), blockEntity);
                }
            } else {
                blockEntities.remove(change.local());
            }
        }
        version++;
        rebuild();
    }

    /** Works out the raft's collision boxes, columns and size from its blocks. */
    private void rebuild() {
        columns.clear();
        List<Box> raw = new ArrayList<>();
        floor = Integer.MAX_VALUE;
        top = Integer.MIN_VALUE;
        radius = 1;
        for (Map.Entry<BlockPos, BlockState> entry : grid.entrySet()) {
            BlockPos at = entry.getKey();
            floor = Math.min(floor, at.getY());
            top = Math.max(top, at.getY());
            columns.merge(column(at.getX(), at.getZ()), new int[] {at.getY(), at.getY()},
                    (a, b) -> new int[] {Math.min(a[0], b[0]), Math.max(a[1], b[1])});
            radius = Math.max(radius, Math.hypot(Math.abs(at.getX()) + 1, Math.abs(at.getZ()) + 1));
            for (AABB box : entry.getValue().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
                raw.add(new Box(at.getX() - 0.5 + (box.minX + box.maxX) / 2, at.getZ() - 0.5 + (box.minZ + box.maxZ) / 2,
                        (box.maxX - box.minX) / 2, (box.maxZ - box.minZ) / 2, at.getY() + box.minY, at.getY() + box.maxY, List.of(at)));
            }
        }
        if (grid.isEmpty()) floor = top = 0;
        anchored = grid.values().stream().anyMatch(AnchorBlock::holds);
        // Boxes stacked one on another with the same footprint (a wall, a post) become one, but never with the deck's own:
        // Minecraft lets something already inside a box pass through it (so it can get out), and a player pushed a little
        // into a chest or the helm (by the wind, or the raft turning under them) then fell through the deck beneath it too,
        // when the two were one box (John's report).
        raw.sort(Comparator.comparingDouble(Box::cx).thenComparingDouble(Box::cz).thenComparingDouble(Box::hx)
                .thenComparingDouble(Box::hz).thenComparingDouble(Box::minY));
        boxes.clear();
        for (Box box : raw) {
            Box last = boxes.isEmpty() ? null : boxes.getLast();
            if (last != null && last.cx == box.cx && last.cz == box.cz && last.hx == box.hx && last.hz == box.hz
                    && box.minY <= last.maxY + 1.0E-6 && last.minY >= DECK_TOP && box.minY >= DECK_TOP) {
                List<BlockPos> both = new ArrayList<>(last.blocks);
                for (BlockPos at : box.blocks) if (!both.contains(at)) both.add(at);
                boxes.set(boxes.size() - 1, new Box(last.cx, last.cz, last.hx, last.hz, last.minY, Math.max(last.maxY, box.maxY), List.copyOf(both)));
            } else {
                boxes.add(box);
            }
        }
        resizeParts();
        updateParts();
    }

    /**
     * Makes exactly as many parts as the raft has boxes (up to {@link #MAX_PARTS}). The game keeps a level's parts in a
     * list it scans on every collision check, so a raft registers only the parts it uses, and swaps them in and out of
     * that list itself when its shape changes after it has joined the level.
     */
    @SuppressWarnings("unchecked")
    private void resizeParts() {
        int count = Math.min(boxes.size(), MAX_PARTS);
        if (parts.length == count) return;
        RaftPart[] old = parts;
        RaftPart[] made = new RaftPart[count];
        for (int i = 0; i < count; i++) {
            made[i] = i < old.length ? old[i] : new RaftPart(this, i);
            made[i].setId(getId() + 1 + i);
        }
        parts = made;
        if (level().getEntity(getId()) != this) return;
        if (level() instanceof ServerLevel server) {
            var registered = ((ServerLevelAccessor) server).adrift$dragonParts();
            for (RaftPart part : old) registered.remove(part.getId());
            for (RaftPart part : made) registered.put(part.getId(), part);
        } else {
            Collection<PartEntity<?>> registered = (Collection<PartEntity<?>>) (Collection<?>) level().dragonParts();
            registered.removeAll(Arrays.asList(old));
            registered.addAll(Arrays.asList(made));
        }
    }

    private static long column(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    // ---------------------------------------------------------------- between the ship's frame and the world's

    /** A vector in the ship's frame, turned to the world's for a ship facing {@code yaw}. */
    public static Vec3 toWorld(double x, double y, double z, float yaw) {
        double a = Math.toRadians(-yaw);
        double cos = Math.cos(a), sin = Math.sin(a);
        return new Vec3(x * cos + z * sin, y, -x * sin + z * cos);
    }

    /** A vector in the world's frame, turned to the ship's for a ship facing {@code yaw}. */
    public static Vec3 toRaft(double x, double y, double z, float yaw) {
        return toWorld(x, y, z, -yaw);
    }

    /** A point in the ship's frame (local, with blocks centred on whole numbers across) to the world, where it is now. */
    public Vec3 localToWorld(Vec3 local) {
        return position().add(toWorld(local.x, local.y, local.z, getYRot()));
    }

    /** A point in the world to the ship's frame, where it is now. */
    public Vec3 worldToLocal(Vec3 world) {
        return toRaft(world.x - getX(), world.y - getY(), world.z - getZ(), getYRot());
    }

    /** A point in the hold to the world, where the ship is now. */
    public Vec3 holdToWorld(Vec3 hold) {
        return localToWorld(new Vec3(hold.x - origin.getX() - 0.5, hold.y - origin.getY(), hold.z - origin.getZ() - 0.5));
    }

    /** Whether something at {@code at} stands on (or in) the raft, were the ship's pivot at {@code pivot} facing {@code yaw}. */
    public boolean isAboard(Vec3 at, Vec3 pivot, float yaw) {
        // Its middle, or any corner of a player's footprint: one sneaking at the edge leans out past it, feet still on the
        // deck, and counting them off then (uncarried for a tick, the raft sliding out from under them, then carried
        // again) shook their view.
        for (double[] offset : FOOTPRINT) {
            Vec3 local = toRaft(at.x + offset[0] - pivot.x, at.y - pivot.y, at.z + offset[1] - pivot.z, yaw);
            int[] range = columns.get(column(Mth.floor(local.x + 0.5), Mth.floor(local.z + 0.5)));
            if (range != null && local.y >= range[0] - 0.25 && local.y <= range[1] + 2.5) return true;
        }
        return false;
    }

    /** Whether a point (not something with width: see isAboard) is over one of the raft's columns. */
    public boolean isOver(Vec3 at, Vec3 pivot, float yaw) {
        Vec3 local = toRaft(at.x - pivot.x, at.y - pivot.y, at.z - pivot.z, yaw);
        int[] range = columns.get(column(Mth.floor(local.x + 0.5), Mth.floor(local.z + 0.5)));
        return range != null && local.y >= range[0] - 0.25 && local.y <= range[1] + 2.5;
    }

    /** A player's footprint, from their middle: the middle itself, then the corners of their width. */
    private static final double[][] FOOTPRINT = {{0, 0}, {0.3, 0.3}, {0.3, -0.3}, {-0.3, 0.3}, {-0.3, -0.3}};

    /** Where something at {@code at} ends up when the ship moves from one pivot and facing to another. */
    public static Vec3 carry(Vec3 at, Vec3 oldPivot, float oldYaw, Vec3 newPivot, float newYaw) {
        Vec3 local = toRaft(at.x - oldPivot.x, at.y - oldPivot.y, at.z - oldPivot.z, oldYaw);
        return newPivot.add(toWorld(local.x, local.y, local.z, newYaw));
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void tick() {
        Vec3 oldPivot = new Vec3(xo, yo, zo);
        float oldYaw = yRotO;
        super.tick();
        if (level().isClientSide()) {
            interpolation.interpolate();
        } else {
            ServerLevel hold = hold();
            if (hold != null && raft >= 0) {
                RaftWorld world = RaftWorld.get(hold.getServer());
                world.shipAlive(this);
                if (tickCount % 20 == 0) world.seen(this);
                if (rescan) {
                    rescan = false;
                    scan(hold);
                }
                flushChanges(hold);
            }
            sail();
            dev.adrift.flotsam.FlotsamSpawner.tick(this);
        }
        lastTurn = getYRot() - oldYaw;
        updateParts();
        if (level().isClientSide()) {
            if (!position().equals(oldPivot) || getYRot() != oldYaw) CLIENT_MOTIONS.add(new Motion(this, oldPivot, oldYaw, position(), getYRot()));
        } else {
            carryAboard(oldPivot, oldYaw);
        }
    }

    /** How rough the sea is where it is, 0 calm to 1 a hurricane's (on both sides). */
    public float sea() {
        return entityData.get(SEA);
    }

    /** The wind where it is, in metres a second, level (on the server; still air without Storms). */
    public Vec3 wind() {
        return level() instanceof ServerLevel server ? Weather.wind(server, position()) : Vec3.ZERO;
    }

    /**
     * The sea the wind raises: rougher as it blows harder, eased toward (so a gust doesn't jolt the raft), and sent to the
     * players' games; in a hurricane's seas, now and then a wave breaks over the raft and cracks an edge plank (as the eel
     * bites one: carbon-infused planks don't crack).
     */
    private void weather(double gale) {
        float target = (float) Mth.clamp((gale - 4) / 36, 0, 1);
        sea += (target - sea) * 0.02F;
        if (tickCount % 10 == 0 && Math.abs(entityData.get(SEA) - sea) > 0.01F) entityData.set(SEA, sea);
        if (gale > WAVES && random.nextFloat() < (gale - WAVES) / 30 / 200) dev.adrift.predator.Predator.wave((ServerLevel) level(), this);
    }

    /** A gale furls its sails, before it tears them: whether any were set. */
    private boolean furlInGale() {
        ServerLevel hold = hold();
        if (hold == null) return false;
        boolean furled = false;
        for (Map.Entry<BlockPos, BlockState> part : grid.entrySet()) {
            BlockState state = part.getValue();
            if (state.is(dev.adrift.registry.ModRegistry.SAIL.get()) && state.getValue(SailBlock.SET) != SailBlock.Set.FURLED) {
                hold.setBlock(origin().offset(part.getKey()), state.setValue(SailBlock.SET, SailBlock.Set.FURLED), Block.UPDATE_ALL);
                furled = true;
            }
        }
        if (furled) {
            for (Player player : level().players()) {
                if (isAboard(player.position(), position(), getYRot())) player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.gale_furls"));
            }
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.WOOL_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        return furled;
    }

    /** How the wind is moving it now, in blocks a tick (on the server). */
    public Vec3 blown() {
        return blown;
    }

    /**
     * The wind's push taken up: eased toward (an anchor down, quickly: it bites), no faster than {@link #STORM_TOP}. What
     * it moves the raft by this tick.
     */
    private Vec3 blow(Vec3 push) {
        if (push.length() > STORM_TOP) push = push.normalize().scale(STORM_TOP);
        // No quicker than the helm speeds it (an anchor biting, three times that), however suddenly the wind rises.
        Vec3 change = push.subtract(blown).scale(anchored ? BITE : TAKE_UP);
        double most = anchored ? 3 * ACCEL : ACCEL;
        if (change.length() > most) change = change.normalize().scale(most);
        blown = blown.add(change);
        if (blown.lengthSqr() < 1.0E-10) blown = Vec3.ZERO;
        return blown;
    }

    /** Moves it by a push (the wind's on an anchored raft, dragging), sliding along what it meets. */
    private void drag(Vec3 push) {
        if (push.lengthSqr() == 0) return;
        Vec3 newPos = position().add(push);
        if (fits(newPos, getYRot())) setPos(newPos);
        else slide(push);
    }

    /** Steers and moves the ship (on the server). */
    private void sail() {
        // The wind where the raft is (Storms' weather, when it's loaded), and the sea it raises.
        Vec3 wind = wind();
        gale = wind.length();
        weather(gale);
        float turn;
        if (anchored) {
            // Nothing moves an anchored raft; a helmsman trying to is told why.
            speed = 0;
            if (getFirstPassenger() instanceof ServerPlayer player && tickCount % 40 == 0) {
                Input input = player.getLastClientInput();
                if (input.forward() || input.backward() || input.left() || input.right()) {
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.anchored"));
                }
            }
            // The anchor holds through a gale; past it, it drags.
            drag(blow(gale > ANCHOR_HOLDS ? wind.scale(PUSH * DRAG * (gale - ANCHOR_HOLDS) / gale) : Vec3.ZERO));
            return;
        }
        driving = commanded ? commandSpeed > 0 : false;
        double set = 0;
        if (commanded) {
            speed = commandSpeed;
            turn = commandTurn;
        } else {
            Input input = getFirstPassenger() instanceof ServerPlayer player ? player.getLastClientInput() : Input.EMPTY;
            double top = topSpeed();
            if (sails() == 0) {
                // No sail: the helm does nothing, and the raft drifts (John's call: steering needs sails).
                if ((input.forward() || input.backward() || input.left() || input.right()) && tickCount % 40 == 0
                        && getFirstPassenger() instanceof ServerPlayer player) {
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.no_sail"));
                }
                input = Input.EMPTY;
            } else if (getFirstPassenger() instanceof ServerPlayer) {
                // A sail set takes the current's push and turns it the way the raft's headed (John's call: a sail steers,
                // at the current's speed); only with someone at the helm, so a raft left alone drifts down the lane.
                set = sailSet();
            }
            // The throttle is an engine's: forward and back do nothing without one burning.
            driving = input.forward() && top > 0;
            if (input.forward() && top > 0) speed = Math.min(top, speed + ACCEL);
            else if (speed > top) speed = Math.max(top, speed - ACCEL);
            else if (input.backward() && top > 0) speed = Math.max(-MAX_REVERSE, speed - ACCEL);
            else speed *= 0.995;
            if (Math.abs(speed) < 1.0E-4) speed = 0;
            float rate = Mth.lerp((float) Math.min(1, Math.abs(speed) / MAX_SPEED), TURN_SLOW, TURN_FAST);
            turn = input.left() == input.right() ? 0 : input.left() ? -rate : rate;
        }
        // The current carries every raft that isn't anchored, whether anyone steers or not.
        Vec3 drift = RaftWorld.current(level());
        float newYaw = getYRot() + turn;
        Vec3 ahead = toWorld(forward().getStepX(), 0, forward().getStepZ(), newYaw);
        Vec3 sailed = drift.scale(1 - set).add(ahead.scale(drift.length() * set));
        // And the wind's push, a set sail's far more; a gale furls the sails.
        double canvas = sailSet();
        if (canvas > 0 && gale > GALE && furlInGale()) canvas = 0;
        Vec3 blownNow = blow(wind.scale(PUSH * (1 + SAIL_CATCH * canvas)));
        Vec3 newPos = position().add(ahead.scale(speed)).add(sailed).add(blownNow);
        if (newPos.equals(position()) && turn == 0) return;
        if (fits(newPos, newYaw)) {
            setPos(newPos);
            setYRot(newYaw);
            return;
        }
        // Run into something: the helmsman's push stops, but the current still carries the raft, sliding it along
        // what it hit and turning it if it has to, so it flows on around an island (whose every level is convex) and
        // only an anchor holds it still (John's call).
        speed = 0;
        if (commanded) commandSpeed = 0;
        slide(drift.add(blownNow));
    }

    /** How many sails the raft carries (each sail's mast foot; a square sail of old is one too). */
    public int sails() {
        int sails = 0;
        for (BlockState state : grid.values()) {
            if (state.is(dev.adrift.registry.ModRegistry.SAIL.get()) && state.getValue(SailBlock.PART) == SailBlock.Part.BOTTOM
                    || state.is(dev.adrift.registry.ModRegistry.SQUARE_SAIL.get())) {
                sails++;
            }
        }
        return sails;
    }

    /** How far the raft's sails are set, its most set: 0 furled (or none), 0.5 half, 1 full (a square sail of old: full). */
    public double sailSet() {
        double set = 0;
        for (BlockState state : grid.values()) {
            if (state.is(dev.adrift.registry.ModRegistry.SQUARE_SAIL.get())) set = 1;
            else if (state.is(dev.adrift.registry.ModRegistry.SAIL.get())) set = Math.max(set, state.getValue(SailBlock.SET).ordinal() / 2.0);
        }
        return set;
    }

    /** How many engines it has burning: paddle wheels with fuel. */
    public int engines() {
        int engines = 0;
        for (BlockState state : grid.values()) {
            if (state.is(dev.adrift.registry.ModRegistry.PADDLE_WHEEL.get()) && state.getValue(PaddleWheelBlock.FUELED)) engines++;
        }
        return engines;
    }

    /** Whether the helm is driving it forward now (a paddle wheel burns its fuel only then). */
    private boolean driving;

    public boolean driving() {
        return driving && !anchored;
    }

    /** The fastest the helm can drive the raft, from how many engines it has burning ({@link #ENGINE_SPEEDS}). */
    public double topSpeed() {
        return ENGINE_SPEEDS[Math.min(engines(), ENGINE_SPEEDS.length - 1)];
    }

    /** Which way the raft last slid along something, so it keeps on round it rather than dithering: 1 or -1. */
    private int slideSide = 1;

    /**
     * Moves the raft by the current's push turned as little as will fit, at full or half length: every turn to the side
     * it slid last time first, so it keeps on round an island rather than going back and forth at the point the
     * current pushes straight at, then the other side. Past a right angle the raft backs off a little, which frees it
     * from the staircase of a shore's blocks; failing all that, it turns a little.
     */
    private void slide(Vec3 drift) {
        float yaw = getYRot();
        for (int side : new int[] {slideSide, -slideSide}) {
            for (int step = 1; step <= 11; step++) {
                for (double length : new double[] {1, 0.5}) {
                    double angle = Math.toRadians(15 * step * side);
                    Vec3 turned = new Vec3(drift.x * Math.cos(angle) - drift.z * Math.sin(angle), 0,
                            drift.x * Math.sin(angle) + drift.z * Math.cos(angle)).scale(length);
                    Vec3 to = position().add(turned);
                    if (fits(to, yaw)) {
                        setPos(to);
                        slideSide = side;
                        return;
                    }
                }
            }
        }
        for (float twist : new float[] {2 * slideSide, -2 * slideSide, 5 * slideSide, -5 * slideSide, 10 * slideSide, -10 * slideSide}) {
            if (fits(position(), yaw + twist)) {
                setYRot(yaw + twist);
                return;
            }
        }
    }

    /** Whether every block of the raft would be clear of the world, and its floor still on water, at this pivot and facing. */
    private boolean fits(Vec3 pivot, float yaw) {
        Level level = level();
        for (BlockPos at : grid.keySet()) {
            Vec3 offset = toWorld(at.getX(), 0, at.getZ(), yaw);
            BlockPos cell = BlockPos.containing(pivot.x + offset.x, pivot.y + at.getY() + 0.5, pivot.z + offset.z);
            if (!level.isLoaded(cell)) return false;
            BlockState there = level.getBlockState(cell);
            if (!there.isAir() && !there.canBeReplaced() && there.getFluidState().isEmpty()) return false;
            if (at.getY() == floor && level.getFluidState(cell.below()).isEmpty()) return false;
        }
        return true;
    }

    /** The wind's strength where it is now, metres a second (on the server, from {@link #sail}). */
    private double gale;
    /** When each player was last on a raft's deck (game time, on the server): see {@link #onDeck}. */
    private static final Map<java.util.UUID, Long> ON_DECK = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Whether a player is on a raft's deck now (on the server). Their own game carries them as it moves and keeps them from
     * walking off its edge; the server leaves it to them (its raft's parts don't stop players: {@link RaftPart}).
     */
    public static boolean onDeck(ServerPlayer player) {
        Long at = ON_DECK.get(player.getUUID());
        return at != null && player.level().getGameTime() - at <= 2;
    }

    /** On the server, carries what stands on the ship (dropped items, mobs) and keeps players on it from counting as flying. */
    private void carryAboard(Vec3 oldPivot, float oldYaw) {
        AABB area = cullingBox().inflate(1);
        boolean moved = !position().equals(oldPivot) || getYRot() != oldYaw;
        // Flotsam and a thrown hook float in the sea beside the ship, not on it: they find their own way past.
        for (Entity entity : level().getEntities(this, area, e -> !(e instanceof RaftPart) && !e.isPassenger()
                && !(e instanceof dev.adrift.flotsam.FlotsamEntity) && !(e instanceof dev.adrift.flotsam.HookEntity))) {
            if (entity instanceof ServerPlayer player) {
                // Players move themselves (their client carries them); over open water the server would otherwise think
                // a player standing on the deck was flying, and kick them.
                if (isAboard(player.position(), position(), getYRot())) {
                    ((ServerGamePacketListenerImplAccessor) player.connection).adrift$setAboveGroundTickCount(0);
                    ON_DECK.put(player.getUUID(), level().getGameTime());
                    // Aboard, they hold on against the wind: mostly standing, wholly crouching.
                    HoldOn.aboard(player, gale);
                }
            } else if (moved && isAboard(entity.position(), oldPivot, oldYaw)) {
                entity.setPos(carry(entity.position(), oldPivot, oldYaw, position(), getYRot()));
                entity.setYRot(entity.getYRot() + getYRot() - oldYaw);
            }
        }
    }

    /** Puts each collision part where its box is now. */
    private void updateParts() {
        float yaw = getYRot();
        double a = Math.toRadians(-yaw);
        double cos = Math.abs(Math.cos(a)), sin = Math.abs(Math.sin(a));
        for (int i = 0; i < parts.length; i++) {
            Box box = boxes.get(i);
            Vec3 middle = position().add(toWorld(box.cx, 0, box.cz, yaw));
            double hx = cos * box.hx + sin * box.hz, hz = sin * box.hx + cos * box.hz;
            parts[i].place(new AABB(middle.x - hx, getY() + box.minY, middle.z - hz, middle.x + hx, getY() + box.maxY, middle.z + hz), box.blocks);
        }
    }

    /** A box around the whole ship, wherever it's turned. */
    public AABB cullingBox() {
        return new AABB(getX() - radius, getY() + floor, getZ() - radius, getX() + radius, getY() + top + 1, getZ() + radius);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    // ---------------------------------------------------------------- the helm

    /** A player takes the helm at {@code helm} (local), which faces {@code facing}: the ship sails that way. */
    public void takeHelm(Player player, BlockPos helm, Direction facing) {
        if (isVehicle()) return;
        entityData.set(HELM, helm);
        entityData.set(FORWARD, facing);
        this.commanded = false;
        player.startRiding(this);
    }

    /** For /adrift raft go: sail at a fixed speed and turn without anyone steering. A speed of 0 and turn of 0 ends it. */
    public void command(double speed, float turn) {
        this.commanded = speed != 0 || turn != 0;
        this.commandSpeed = speed;
        this.commandTurn = turn;
        if (!commanded) this.speed = 0;
    }

    /** Where the helmsman stands: a block behind the helm. */
    public Vec3 seat() {
        BlockPos helm = helm();
        Direction forward = forward();
        return localToWorld(new Vec3(helm.getX() - forward.getStepX(), helm.getY(), helm.getZ() - forward.getStepZ()));
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        if (!hasPassenger(passenger)) return;
        Vec3 seat = seat();
        moveFunction.accept(passenger, seat.x, seat.y, seat.z);
        passenger.setYRot(passenger.getYRot() + lastTurn);
        passenger.setYHeadRot(passenger.getYHeadRot() + lastTurn);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return seat();
    }

    /** The helmsman stands at the wheel. */
    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player;
    }

    // ---------------------------------------------------------------- entity plumbing

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel server) {
            dev.adrift.Adrift.LOGGER.info("Raft {} taken out of the world at {} ({})", raft, blockPosition(), reason);
            RaftWorld.get(server.getServer()).shipGone(this);
        }
        super.remove(reason);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) {
            for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public RaftPart[] getParts() {
        return parts;
    }

    @Override
    public @Nullable InterpolationHandler getInterpolation() {
        return interpolation;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HELM, BlockPos.ZERO);
        builder.define(FORWARD, Direction.NORTH);
        builder.define(SEA, 0.0F);
    }

    private BlockPos helm() {
        return entityData.get(HELM);
    }

    private Direction forward() {
        return entityData.get(FORWARD);
    }

    /** The way the raft points (its helm's forward), in the world's frame, for a raft turned to {@code yaw}. */
    public Vec3 ahead(float yaw) {
        return toWorld(forward().getStepX(), 0, forward().getStepZ(), yaw);
    }

    /** On the server, reads the raft's blocks as soon as it joins the level, so its first players get its deck with it. */
    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        ServerLevel hold = hold();
        if (hold != null && raft >= 0) {
            RaftWorld.get(hold.getServer()).shipAlive(this);
            rescan = false;
            scan(hold);
        }
    }

    /** Whether the ship has read its blocks from the hold (it does as it joins the level). */
    public boolean ready() {
        return !rescan;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("raft", raft);
        output.store("helm", BlockPos.CODEC, helm());
        output.store("forward", Direction.CODEC, forward());
        output.putFloat("speed", (float) speed);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setRaft(input.getIntOr("raft", 0));
        entityData.set(HELM, input.read("helm", BlockPos.CODEC).orElse(BlockPos.ZERO));
        entityData.set(FORWARD, input.read("forward", Direction.CODEC).orElse(Direction.NORTH));
        speed = input.getFloatOr("speed", 0);
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(raft);
        ServerLevel hold = hold();
        List<Change> all = hold == null ? List.of() : allChanges(hold);
        RaftNet.CHANGES.encode(buffer, all);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buffer) {
        setRaft(buffer.readVarInt());
        applyChanges(true, RaftNet.CHANGES.decode(buffer));
    }
}
