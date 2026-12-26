package dev.adrift.flotsam;

import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.RaftEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The hook, thrown ({@link HookItem}): it flies, lands and floats, drifting with the current, and catches any flotsam
 * that comes within {@link #CATCH} blocks of it. Used again, it's reeled in, bringing what it caught; once it's
 * back, the catch goes to the thrower. It isn't saved: a hook left out when the world closes is gone, and so is the line.
 */
public class HookEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.INT);
    /** Which hook it is (drawn as that hook). */
    private static final EntityDataAccessor<net.minecraft.world.item.ItemStack> KIND = SynchedEntityData.defineId(HookEntity.class,
            EntityDataSerializers.ITEM_STACK);
    /** How near flotsam must come to be caught, in blocks. */
    public static final double CATCH = 1.25;
    /** How far the line reaches: past this, it's reeled in by itself. */
    public static final double LINE = 24;
    /** Each player's hook out, on the server. */
    private static final Map<UUID, HookEntity> OUT = new HashMap<>();
    /** Each player's hook out, on the client, by the player's entity id (to draw the held hook as a coil of line). */
    private static final Map<Integer, HookEntity> CLIENT_OUT = new HashMap<>();

    private enum State { FLYING, FLOATING, REELING }

    private State state = State.FLYING;
    private Player owner;
    /** Its line, reel and reach: those of the hook that threw it. */
    private double line = LINE, reel = 0.4, reach = CATCH;
    private final List<FlotsamEntity> caught = new ArrayList<>();

    public HookEntity(EntityType<? extends HookEntity> type, Level level) {
        super(type, level);
    }

    /** A hook thrown by {@code owner} from where they look, the way they look. */
    public static HookEntity thrown(EntityType<? extends HookEntity> type, Player owner, HookItem kind) {
        HookEntity hook = new HookEntity(type, owner.level());
        hook.owner = owner;
        hook.entityData.set(OWNER, owner.getId());
        hook.entityData.set(KIND, new net.minecraft.world.item.ItemStack(kind));
        hook.line = kind.line;
        hook.reel = kind.reel;
        hook.reach = kind.reach;
        Vec3 eye = owner.getEyePosition();
        hook.setPos(eye.x, eye.y - 0.1, eye.z);
        hook.setDeltaMovement(owner.getViewVector(1).scale(kind.throwSpeed).add(owner.getDeltaMovement().multiply(1, 0, 1)));
        OUT.put(owner.getUUID(), hook);
        return hook;
    }

    /** The hook {@code player} has out, if any. */
    public static HookEntity of(Player player) {
        HookEntity hook = OUT.get(player.getUUID());
        return hook != null && hook.isAlive() ? hook : null;
    }

    /** The hook {@code player} has out, as this client sees it, if any. */
    public static HookEntity clientOut(Player player) {
        HookEntity hook = CLIENT_OUT.get(player.getId());
        return hook != null && !hook.isRemoved() && hook.level() == player.level() ? hook : null;
    }

    /** Its thrower, on the client too (for the line). */
    public Player owner() {
        if (owner == null && level().getEntity(entityData.get(OWNER)) instanceof Player player) owner = player;
        return owner;
    }

    public void reelIn() {
        state = State.REELING;
    }

    public boolean reeling() {
        return state == State.REELING;
    }

    /** Which hook it is, to draw it as. */
    public net.minecraft.world.item.ItemStack kind() {
        return entityData.get(KIND);
    }

    /** How far its line reaches (for the in-game test). */
    public double line() {
        return line;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(KIND, new net.minecraft.world.item.ItemStack(dev.adrift.registry.ModRegistry.HOOK_ITEM.get()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            setPos(position().add(getDeltaMovement()));
            CLIENT_OUT.put(entityData.get(OWNER), this);
            return;
        }
        Player player = owner;
        if (player == null || !player.isAlive() || player.level() != level() || !(player.getMainHandItem().getItem() instanceof HookItem
                || player.getOffhandItem().getItem() instanceof HookItem)) {
            release();
            return;
        }
        Vec3 motion = getDeltaMovement();
        switch (state) {
            case FLYING -> {
                motion = motion.add(0, -0.04, 0).scale(0.98);
                Vec3 next = position().add(motion);
                BlockPos at = BlockPos.containing(next);
                if (level().getFluidState(at).is(FluidTags.WATER)) {
                    // It's landed: up to the surface, and float there.
                    int y = at.getY();
                    while (level().getFluidState(BlockPos.containing(next.x, y + 1, next.z)).is(FluidTags.WATER)) y++;
                    next = new Vec3(next.x, y + FlotsamEntity.AFLOAT, next.z);
                    motion = Vec3.ZERO;
                    state = State.FLOATING;
                    // Thrown onto a raft (its deck is in the sea's top layer): straight back.
                    for (RaftEntity raft : level().getEntitiesOfClass(RaftEntity.class, new AABB(next, next).inflate(24))) {
                        if (FlotsamEntity.aboard(raft, next)) state = State.REELING;
                    }
                    level().playSound(null, next.x, next.y, next.z, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.3F, 1.2F);
                } else if (!level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) {
                    // It's hit land: it stays there until it's reeled in.
                    motion = Vec3.ZERO;
                    next = position();
                    state = State.FLOATING;
                }
                setPos(next);
            }
            case FLOATING -> {
                Vec3 drift = RaftWorld.current(level()).scale(FlotsamEntity.DRIFT);
                motion = FlotsamEntity.inWater(level(), position()) ? drift : Vec3.ZERO;
                setPos(position().add(motion));
                if (distanceTo(player) > line) state = State.REELING;
            }
            case REELING -> {
                Vec3 to = player.position().add(0, 0.5, 0).subtract(position());
                double distance = to.length();
                if (distance < 1.8) {
                    for (FlotsamEntity piece : caught) {
                        if (piece.isAlive()) piece.give(player);
                    }
                    caught.clear();
                    discard();
                    return;
                }
                motion = to.scale(Math.min(reel, distance) / distance);
                setPos(position().add(motion));
            }
        }
        setDeltaMovement(motion);
        if (state != State.FLYING) catchFlotsam();
        for (int i = 0; i < caught.size(); i++) {
            FlotsamEntity piece = caught.get(i);
            if (piece.isAlive()) {
                piece.setPos(getX() + (i % 2) * 0.3, piece.getY(), getZ() + (i / 2) * 0.3);
                piece.setDeltaMovement(motion);
            }
        }
    }

    private void catchFlotsam() {
        for (FlotsamEntity piece : level().getEntitiesOfClass(FlotsamEntity.class, getBoundingBox().inflate(reach))) {
            if (piece.hookedBy == null && piece.isAlive()) {
                piece.hookedBy = this;
                caught.add(piece);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, 0.4F, 1.4F);
            }
        }
    }

    /** Lets go of what it caught, and goes. */
    private void release() {
        for (FlotsamEntity piece : caught) piece.hookedBy = null;
        caught.clear();
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (owner != null) OUT.remove(owner.getUUID(), this);
        if (level().isClientSide()) CLIENT_OUT.remove(entityData.get(OWNER), this);
        for (FlotsamEntity piece : caught) piece.hookedBy = null;
        super.remove(reason);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
