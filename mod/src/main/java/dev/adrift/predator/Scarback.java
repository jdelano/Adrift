package dev.adrift.predator;

import dev.adrift.raft.RaftEntity;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Scarback: Adrift's predator, a long, scarred eel (DESIGN's idea; a working name for the boys to change). It isn't
 * spawned by the world: {@link Predator} sends one after a swimmer who's been in deep water a while, or to a raft to
 * chew an edge plank, and it leaves when it's done, driven off, or has nothing left to do.
 *
 * <ul>
 *   <li><b>Hunting</b> a swimmer: it closes in, circles for a moment, then lunges and bites, and keeps on until they're
 *       eaten (John's call), it's hit, or they climb out of the water (on the raft or ashore) and stay out.
 *   <li><b>At a raft:</b> it swims to an edge plank with nothing on it and chews until the plank breaks, unless someone
 *       hits it first. The core can't be bitten (John's call).
 *   <li><b>Driven off:</b> any hit from a player sends it away (a spear's reach keeps the player out of its bite).
 * </ul>
 * It moves itself (no pathfinding), always under the surface, and is drawn by {@code client/ScarbackRenderer}.
 */
public class Scarback extends Monster {
    public enum Mode { HUNT, RAFT, LEAVE }

    private static final EntityDataAccessor<Boolean> BITING = SynchedEntityData.defineId(Scarback.class, EntityDataSerializers.BOOLEAN);
    /** How far ahead of its middle its jaws are, in blocks. */
    public static final double JAWS = 0.9;
    /** How near its jaws must come to bite, in blocks. */
    private static final double BITE_REACH = 1.9;

    Mode mode = Mode.LEAVE;
    Player target;
    RaftEntity raft;
    /** The plank being chewed, in the raft's frame, or null to circle the raft for a while. */
    BlockPos plank;
    int chewed;
    /** Planks it's chewed through this visit (in a gale it goes for a second: Predator). */
    private int eaten;
    private int modeTicks;
    private int biteCooldown;
    private int circleFor;
    private int outOfWater;
    private int bitingFor;
    /** Ticks left backing off after a hit, and from where it was hit. */
    private int recoil;
    private Vec3 hitFrom = Vec3.ZERO;
    /** How long a hit drives it back before it comes on again (John's call: it can be killed, so it isn't gone for good). */
    public static final int RECOIL = 3 * 20;
    private int outOfReach;
    private float circleSide = 1;

    public Scarback(EntityType<? extends Scarback> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        // Sixteen health: five or six jabs of a copper spear (John's call: it can be killed, and drops its meat).
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 1.0).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BITING, false);
    }

    /** Whether its jaws are working (drawn open). */
    public boolean biting() {
        return entityData.get(BITING);
    }

    public Mode mode() {
        return mode;
    }

    /** Planks it's chewed through this visit. */
    public int eaten() {
        return eaten;
    }

    void hunt(Player player) {
        mode = Mode.HUNT;
        target = player;
        modeTicks = 0;
        circleFor = 40 + random.nextInt(50);
        circleSide = random.nextBoolean() ? 1 : -1;
    }

    void visit(RaftEntity ship, BlockPos local) {
        mode = Mode.RAFT;
        raft = ship;
        plank = local;
        chewed = 0;
        eaten = 0;
        modeTicks = 0;
    }

    void leave(String why) {
        dev.adrift.Adrift.LOGGER.info("The Scarback leaves ({}), after {} ticks of {}", why, modeTicks, mode);
        mode = Mode.LEAVE;
        modeTicks = 0;
        target = null;
        entityData.set(BITING, false);
    }

    @Override
    protected void registerGoals() {
        // It moves itself: see customServerAiStep.
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** It doesn't shove what it touches (a player off the raft's edge, say), nor get shoved. */
    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** It swims under a raft rather than against it (a raft's blocks are collision parts, entities). */
    @Override
    public boolean canCollideWith(net.minecraft.world.entity.Entity entity) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(net.minecraft.world.entity.Entity other) {
        return false;
    }

    @Override
    public void travel(Vec3 input) {
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && isAlive() && source.getEntity() instanceof Player player && mode != Mode.LEAVE) {
            // Driven back a while, then it comes on again: hit it enough and it dies (John's call), and another comes
            // in time (Predator).
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_HURT, SoundSource.HOSTILE, 1.0F, 1.4F);
            dev.adrift.Adrift.LOGGER.info("The Scarback is driven back (health {}), in {}", getHealth(), mode);
            recoil = RECOIL;
            hitFrom = player.position();
            entityData.set(BITING, false);
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        modeTicks++;
        if (bitingFor > 0 && --bitingFor == 0) entityData.set(BITING, false);
        if (biteCooldown > 0) biteCooldown--;
        outOfWater = isInWater() ? 0 : outOfWater + 1;
        if (outOfWater > 40 || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            discard();
            return;
        }
        if (recoil > 0 && mode != Mode.LEAVE) {
            // Backing off from where it was hit, deeper.
            recoil--;
            Vec3 away = position().subtract(hitFrom).multiply(1, 0, 1);
            away = away.lengthSqr() > 1.0E-4 ? away.normalize() : getLookAngle();
            steer(position().add(away.x * 8, -3, away.z * 8), 0.4);
            if (recoil == 0) {
                modeTicks = 0;
                circleFor = 30 + random.nextInt(30);
            }
            return;
        }
        switch (mode) {
            case HUNT -> huntStep(level);
            case RAFT -> raftStep(level);
            case LEAVE -> {
                Vec3 away = getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 ? getDeltaMovement().normalize() : getLookAngle();
                steer(position().add(away.x * 8, -3, away.z * 8), 0.3);
                if (modeTicks > 100) discard();
            }
        }
    }

    private void huntStep(ServerLevel level) {
        if (target != null && (Predator.nearWard(target) || Predator.nearWard(this))) {
            leave("a warding lantern's light");
            return;
        }
        if (target == null || !target.isAlive() || target.isRemoved() || target.level() != level() || modeTicks > 20 * 120) {
            leave(target == null ? "no one to hunt" : !target.isAlive() || target.isRemoved() ? "its prey is gone" : "hunted long enough");
            return;
        }
        if (!Predator.swimming(target)) {
            // Out of the water, or back in the shallows: wait about a moment, then give up.
            if (modeTicks % 20 == 0 && ++outOfReach > 1) {
                leave("its prey is out of the water");
                return;
            }
            circle(target.position(), 6, 0.18);
            return;
        }
        outOfReach = 0;
        Vec3 jaws = jaws();
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.4, 0);
        double distance = jaws.distanceTo(aim);
        if (modeTicks < circleFor && distance < 9) {
            circle(target.position(), 5, 0.22);
        } else if (biteCooldown > 0) {
            circle(target.position(), 4, 0.24);
        } else {
            steer(aim, distance < 6 ? 0.42 : 0.26);
            if (distance < BITE_REACH) bite(level, target);
        }
    }

    private void bite(ServerLevel level, Player player) {
        DamageSource eaten = level.damageSources().source(ModRegistry.EATEN, this);
        player.hurtServer(level, eaten, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        chomp(level);
        biteCooldown = 28 + random.nextInt(14);
        circleSide = -circleSide;
    }

    private void chomp(ServerLevel level) {
        entityData.set(BITING, true);
        bitingFor = 10;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.0F, 0.6F + random.nextFloat() * 0.2F);
    }

    private void raftStep(ServerLevel level) {
        if (raft != null && Predator.warded(raft)) {
            leave("a warding lantern's light");
            return;
        }
        if (raft == null || raft.isRemoved() || modeTicks > 20 * 90) {
            leave(raft == null || raft.isRemoved() ? "the raft is gone" : "couldn't get at a plank");
            return;
        }
        if (plank == null || !Predator.bitable(raft, plank)) {
            // Nothing to bite (or someone built on it): circle the raft a while, menacing, then go.
            circle(raft.position(), raft.radius() + 3, 0.2);
            if (modeTicks > 20 * 20) leave("nothing to bite");
            return;
        }
        Vec3 middle = raft.localToWorld(new Vec3(plank.getX(), 0.5, plank.getZ()));
        Vec3 out = new Vec3(middle.x - raft.getX(), 0, middle.z - raft.getZ());
        out = out.lengthSqr() > 1.0E-4 ? out.normalize() : new Vec3(1, 0, 0);
        // Just off the plank's outer side, its jaws to the plank, under the surface.
        Vec3 spot = middle.add(out.scale(0.6 + JAWS)).add(0, -0.8, 0);
        if (position().distanceTo(spot) > 1.2) {
            steer(spot, 0.25);
            return;
        }
        setDeltaMovement(getDeltaMovement().scale(0.5));
        face(out.scale(-1), 0);
        if (++chewed % 15 == 1) {
            chomp(level);
            level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.7F, 0.8F);
        }
        // A bite every quarter of its chew (quicker in a storm): three leave their marks on the plank, the fourth breaks it
        // off (John's call). The marks stay if it's driven off, so the next one finishes the job sooner.
        if (chewed % Predator.biteEvery(raft) == 0 && Predator.bite(level, raft, plank)) {
            level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 1.0F, 0.9F);
            eaten++;
            // In a gale it goes for another before it leaves (John's call: storms bring the eel).
            BlockPos next = eaten < 2 && raft.sea() >= Predator.GALE_SEA ? Predator.pickPlank(raft, random) : null;
            if (next != null) {
                dev.adrift.Adrift.LOGGER.info("The Scarback goes for another plank in the storm");
                plank = next;
                chewed = 0;
                modeTicks = 0;
            } else {
                leave("chewed through");
            }
        }
    }

    /** Where its jaws are. */
    public Vec3 jaws() {
        return position().add(getLookAngle().scale(JAWS));
    }

    /** Swims round a point, at a radius, as it does before a lunge. */
    private void circle(Vec3 around, double radius, double speed) {
        Vec3 from = new Vec3(getX() - around.x, 0, getZ() - around.z);
        double angle = Math.atan2(from.z, from.x) + circleSide * 0.35;
        steer(new Vec3(around.x + Math.cos(angle) * radius, around.y - 1.5, around.z + Math.sin(angle) * radius), speed);
    }

    /** Heads for a point (never above the surface, and under a raft rather than through its deck), turning gradually. */
    private void steer(Vec3 to, double speed) {
        double top = surfaceAbove() - 0.7;
        Vec3 ahead = position().add(getDeltaMovement().scale(6));
        for (RaftEntity ship : level().getEntitiesOfClass(RaftEntity.class, getBoundingBox().inflate(24))) {
            for (Vec3 at : new Vec3[] {position(), ahead}) {
                if (ship.isAboard(new Vec3(at.x, ship.getY() + 0.5, at.z), ship.position(), ship.getYRot())) top = Math.min(top, ship.getY() - 1.6);
            }
        }
        Vec3 goal = new Vec3(to.x, Math.min(to.y, top), to.z);
        Vec3 want = goal.subtract(position());
        double length = want.length();
        want = length > 1.0E-4 ? want.scale(Math.min(speed, length) / length) : Vec3.ZERO;
        Vec3 motion = getDeltaMovement().scale(0.8).add(want.scale(0.2));
        setDeltaMovement(motion);
        if (motion.lengthSqr() > 1.0E-4) face(motion, motion.y);
    }

    private void face(Vec3 direction, double climb) {
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.rotLerp(0.3F, getYRot(), yaw));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        double flat = direction.horizontalDistance();
        setXRot(Mth.clamp((float) (-Mth.atan2(climb, Math.max(flat, 1.0E-4)) * Mth.RAD_TO_DEG), -40, 40));
    }

    /** The height of the water's surface above it. */
    private double surfaceAbove() {
        BlockPos.MutableBlockPos at = blockPosition().mutable();
        int limit = 24;
        while (limit-- > 0 && level().getFluidState(at.above()).is(FluidTags.WATER)) at.move(0, 1, 0);
        return at.getY() + 0.89;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return mode == Mode.LEAVE ? null : SoundEvents.GUARDIAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GUARDIAN_DEATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

}
