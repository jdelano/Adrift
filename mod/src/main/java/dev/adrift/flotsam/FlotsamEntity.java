package dev.adrift.flotsam;

import dev.adrift.Adrift;
import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.RaftEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Something floating on the sea: driftwood, plastic, scrap, seaweed, now and then food, or a barrel of supplies (DESIGN,
 * "The first hour"). It isn't Minecraft's dropped item, which anyone walking into picks up: it's picked up on purpose,
 * by right-clicking it in reach, or with the hook ({@link HookEntity}) (John's call).
 *
 * <p>It floats at the surface and drifts with the current, at {@link #DRIFT} of its speed: a raft drifts at all of it,
 * so a drifting raft overtakes flotsam, and an anchored one has it drift up to it. Where its way runs into a raft, it
 * slides round the raft's edge, in reach of anyone standing there. {@link FlotsamSpawner} sets it afloat around rafts;
 * it sinks away once nobody's near or it's been afloat {@link #LIFETIME} ticks.
 */
public class FlotsamEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(FlotsamEntity.class, EntityDataSerializers.ITEM_STACK);
    /** How much of the current's speed flotsam drifts at. */
    public static final double DRIFT = 0.3;
    /** How high above its block of water a piece floats (the water's surface is 0.89 up). */
    public static final double AFLOAT = 0.8;
    /** How long a piece stays afloat, in ticks: ten minutes. */
    public static final int LIFETIME = 12000;
    /** What a barrel holds. */
    public static final ResourceKey<LootTable> BARREL_LOOT = ResourceKey.create(Registries.LOOT_TABLE, Adrift.id("gameplay/flotsam_barrel"));

    private int age;
    private int slideSide = 1;
    /** Ticks touching land since agroundFrom, where it first did (see tick). */
    private int aground;
    private Vec3 agroundFrom = Vec3.ZERO;
    /** The hook it's caught on, if any: then the hook moves it. */
    HookEntity hookedBy;
    /** Where in its bob it starts, so pieces don't bob together (drawing only). */
    public final float bobOffset;

    public FlotsamEntity(EntityType<? extends FlotsamEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        bobOffset = random.nextFloat() * (float) Math.PI * 2;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, ItemStack.EMPTY);
    }

    public ItemStack getItem() {
        return entityData.get(ITEM);
    }

    public void setItem(ItemStack stack) {
        entityData.set(ITEM, stack);
    }

    /** Whether this is a barrel, whose supplies are given in its place. */
    public boolean isBarrel() {
        return getItem().is(Items.BARREL);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            // The server moves it; between its updates, keep it going the way it was.
            setPos(position().add(getDeltaMovement()));
            return;
        }
        age++;
        if (age > LIFETIME || age % 100 == 0 && level().getNearestPlayer(this, 160) == null) {
            discard();
            return;
        }
        if (hookedBy != null) {
            if (!hookedBy.isAlive()) hookedBy = null;
            return;
        }
        Vec3 next = position().add(RaftWorld.current(level()).scale(DRIFT));
        for (RaftEntity raft : level().getEntitiesOfClass(RaftEntity.class, getBoundingBox().inflate(24))) {
            next = slidePast(raft, next);
            if (!isBarrel() && caughtInNet(raft)) return;
        }
        // Run aground: along the shore instead, as a raft goes round an island. Which way the land lies is felt all round,
        // near and further out (an island's outline is a staircase of blocks, whose notches would turn a piece about), and
        // the piece goes along the shore at right angles to that, to the side it chose first, edging off it as much as it
        // must. One that's touched land for five seconds without getting anywhere (caught in a notch) washes away.
        if (!inWater(level(), next)) {
            if (aground++ == 0) agroundFrom = position();
            if (aground >= 100) {
                if (position().distanceTo(agroundFrom) < 2) {
                    discard();
                    return;
                }
                aground = 0;
            }
            Vec3 step = next.subtract(position());
            double length = step.length();
            Vec3 land = Vec3.ZERO;
            for (double reach : new double[] {0.7, 1.5, 2.5}) {
                for (int i = 0; i < 16; i++) {
                    double angle = i * Math.PI / 8;
                    Vec3 dir = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                    if (!inWater(level(), position().add(dir.scale(reach)))) land = land.add(dir);
                }
            }
            Vec3 slid = null;
            if (land.lengthSqr() > 1.0E-6 && length > 1.0E-6) {
                Vec3 normal = land.normalize();
                Vec3 along = new Vec3(-normal.z, 0, normal.x);
                double lean = along.dot(step) / length;
                if (Math.abs(lean) > 0.3) slideSide = lean > 0 ? 1 : -1;
                tries:
                for (int side : new int[] {slideSide, -slideSide}) {
                    for (double off : new double[] {0.3, 0.8, 1.5, 3}) {
                        Vec3 at = position().add(along.scale(side).subtract(normal.scale(off)).normalize().scale(length));
                        if (inWater(level(), at)) {
                            slid = at;
                            slideSide = side;
                            break tries;
                        }
                    }
                }
            }
            if (slid == null) {
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            next = slid;
        }
        setDeltaMovement(next.subtract(position()));
        setPos(next);
    }

    /**
     * Where this goes instead of {@code next} so as to pass {@code raft} rather than run into it: seen from the raft,
     * it slides sideways, to the side of the raft's middle it's on, once its way ahead runs into the raft, and so goes
     * along the edge, in reach of anyone standing there. Pushed straight out instead, a raft overtaking it would push
     * it ahead for ever.
     */
    private Vec3 slidePast(RaftEntity raft, Vec3 next) {
        Vec3 raftMoved = raft.position().subtract(raft.xo, raft.yo, raft.zo);
        Vec3 relative = next.subtract(position()).subtract(raftMoved).multiply(1, 0, 1);
        double speed = relative.length();
        Vec3 way = speed > 1.0E-6 ? relative.scale(1 / speed) : new Vec3(1, 0, 0);
        Vec3 side = new Vec3(-way.z, 0, way.x);
        double sign = Math.signum(new Vec3(getX() - raft.getX(), 0, getZ() - raft.getZ()).dot(side));
        if (sign == 0) sign = (getId() & 1) == 0 ? 1 : -1;
        side = side.scale(sign);
        // Its way ahead runs into the raft: start sliding.
        Vec3 ahead = next.add(way.scale(2 + speed * 10));
        if (blocked(raft, ahead) || blocked(raft, next.add(way))) next = next.add(side.scale(0.05 + speed));
        // Inside all the same (the raft turned, or it was set afloat there): out sideways.
        for (int tries = 0; tries < 80 && blocked(raft, next); tries++) next = next.add(side.scale(0.25));
        return next;
    }

    /**
     * Whether the raft is in this piece's way at {@code at}: any of its blocks but a flotsam net lashed on at the waterline,
     * which a piece drifts into and is caught by (John's call: they went round nets as round the raft), unless it's a
     * barrel, too big for a net, which goes round it too.
     */
    private boolean blocked(RaftEntity raft, Vec3 at) {
        if (!aboard(raft, at)) return false;
        if (isBarrel()) return true;
        Vec3 local = raft.worldToLocal(new Vec3(at.x, raft.getY(), at.z));
        return !raft.blockAt(net.minecraft.core.BlockPos.containing(local.x + 0.5, 0, local.z + 0.5)).is(dev.adrift.registry.ModRegistry.FLOTSAM_NET.get());
    }

    /** Whether something floating at {@code at} is over water (its block of water is just under it). */
    static boolean inWater(Level level, Vec3 at) {
        return level.getFluidState(net.minecraft.core.BlockPos.containing(at.x, at.y - AFLOAT + 0.5, at.z)).is(FluidTags.WATER);
    }

    /**
     * Whether a flotsam net on the raft has caught this piece: one within a block of it, sideways (a piece slides
     * along the raft's edge about that far out from the edge's blocks). What doesn't fit stays afloat.
     */
    private boolean caughtInNet(RaftEntity raft) {
        if (!(level() instanceof ServerLevel level) || Math.hypot(raft.getX() - getX(), raft.getZ() - getZ()) > raft.radius() + 2) return false;
        java.util.List<net.minecraft.core.BlockPos> nets = new java.util.ArrayList<>();
        raft.grid().forEach((local, state) -> {
            if (state.is(dev.adrift.registry.ModRegistry.FLOTSAM_NET.get())) nets.add(local.immutable());
        });
        for (net.minecraft.core.BlockPos local : nets) {
            Vec3 at = raft.localToWorld(new Vec3(local.getX(), 0, local.getZ()));
            if (Math.hypot(at.x - getX(), at.z - getZ()) > 1.15) continue;
            ServerLevel hold = level.getServer().getLevel(dev.adrift.hold.Hold.HOLD);
            if (hold == null || !(hold.getBlockEntity(raft.origin().offset(local)) instanceof FlotsamNetBlockEntity net)) continue;
            ItemStack left = net.insertItem(getItem().copy());
            net.setChanged();
            if (left.getCount() == getItem().getCount()) continue;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3F, 0.8F);
            if (left.isEmpty()) {
                discard();
                return true;
            }
            setItem(left);
        }
        return false;
    }

    static boolean aboard(RaftEntity raft, Vec3 at) {
        return raft.isOver(new Vec3(at.x, raft.getY() + 0.5, at.z), raft.position(), raft.getYRot());
    }

    /** Gives what this is to a player (a barrel's supplies, for a barrel), dropping at their feet what won't fit. */
    public void give(Player player) {
        if (!(level() instanceof ServerLevel level)) return;
        if (isBarrel()) {
            LootTable table = level.getServer().reloadableRegistries().getLootTable(BARREL_LOOT);
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
                    .withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            for (ItemStack stack : table.getRandomItems(params)) handTo(player, stack);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BARREL_OPEN, SoundSource.PLAYERS, 0.8F, 1.0F);
        } else {
            handTo(player, getItem().copy());
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.2F);
        discard();
    }

    private static void handTo(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!level().isClientSide() && isAlive()) give(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return isAlive();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setItem(input.read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        age = input.getIntOr("Age", 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (!getItem().isEmpty()) output.store("Item", ItemStack.CODEC, getItem());
        output.putInt("Age", age);
    }
}
