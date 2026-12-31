package dev.adrift.predator;

import dev.adrift.raft.RaftEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * A gnawfin: a small, sharp-toothed fish that comes in a school with a storm (DESIGN's "school of biters that swarm in a
 * storm"; John's call: storms bring the eel; the name is a placeholder for the boys to change). Never spawned by the
 * world: {@link Predator} sends a school to a raft in a gale.
 *
 * <ul>
 *   <li>Each settles just off an edge plank the eel could bite and nibbles at it: a bite mark every few nibbles, the
 *       plank's fourth breaking it off, as the eel's do; then it picks another.
 *   <li>A swimmer near it is nipped instead (half a heart).
 *   <li>Weak, alone: a stab or two of the spear kills one. Hit, it darts away a moment and comes back.
 *   <li>It goes when the storm passes (the raft's sea calms), the raft is warded (a lit warding lantern), or it's been
 *       at it a minute.
 * </ul>
 * It moves itself, always under the surface, as the eel does, and is drawn by {@code client/GnawfinRenderer}.
 */
public class Gnawfin extends Monster {
    private static final EntityDataAccessor<Boolean> BITING = SynchedEntityData.defineId(Gnawfin.class, EntityDataSerializers.BOOLEAN);
    /** How often one nibbles, in ticks, and how many nibbles make a bite mark on a plank. */
    public static final int NIBBLE = 60, NIBBLES_A_BITE = 3;
    /** How long a school stays at most, in ticks, and how calm the sea must be for it to go (the raft's sea, 0 to 1). */
    public static final int STAYS = 60 * 20;
    public static final float CALM = 0.25F;
    /** How near a swimmer must be for it to go for them instead of the planks, and how near its jaws must come to bite. */
    private static final double SWIMMER_NEAR = 8, BITE_REACH = 1.0;
    /** For the in-game test: how often one nibbles. */
    public static Integer testNibble;

    RaftEntity raft;
    BlockPos plank;
    private boolean leaving;
    private int age;
    private int nibbles;
    private int cooldown;
    private int bitingFor;
    private int outOfWater;
    private int recoil;
    private Vec3 hitFrom = Vec3.ZERO;
    private float circleSide = 1;

    public Gnawfin(EntityType<? extends Gnawfin> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        // Four health: a copper spear's stab or two.
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.MOVEMENT_SPEED, 1.0).add(Attributes.FOLLOW_RANGE, 48);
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

    /** Whether it's going (the storm passed, or it's been long enough). */
    public boolean leaving() {
        return leaving;
    }

    /** The plank it's after, in its raft's frame (null if none). */
    public BlockPos plank() {
        return plank;
    }

    void sendTo(RaftEntity ship, BlockPos local) {
        raft = ship;
        plank = local;
        circleSide = random.nextBoolean() ? 1 : -1;
        cooldown = random.nextInt(20);
    }

    private void leave() {
        leaving = true;
        age = 0;
        entityData.set(BITING, false);
    }

    private static int nibbleTicks() {
        return testNibble != null ? testNibble : NIBBLE;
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

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** It swims under a raft rather than against it, as the eel does. */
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
        if (hurt && isAlive() && source.getEntity() instanceof Player player) {
            // Darts away a moment, then back to its plank.
            recoil = 20;
            hitFrom = player.position();
            entityData.set(BITING, false);
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        age++;
        if (bitingFor > 0 && --bitingFor == 0) entityData.set(BITING, false);
        if (cooldown > 0) cooldown--;
        outOfWater = isInWater() ? 0 : outOfWater + 1;
        if (outOfWater > 40 || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            discard();
            return;
        }
        if (leaving) {
            Vec3 away = raft != null ? position().subtract(raft.position()).multiply(1, 0, 1) : getLookAngle();
            away = away.lengthSqr() > 1.0E-4 ? away.normalize() : getLookAngle();
            steer(position().add(away.x * 8, -3, away.z * 8), 0.35);
            if (age > 100) discard();
            return;
        }
        if (raft == null || raft.isRemoved() || Predator.warded(raft) || raft.sea() < CALM || age > STAYS) {
            leave();
            return;
        }
        if (recoil > 0) {
            recoil--;
            Vec3 away = position().subtract(hitFrom).multiply(1, 0, 1);
            away = away.lengthSqr() > 1.0E-4 ? away.normalize() : getLookAngle();
            steer(position().add(away.x * 6, -2, away.z * 6), 0.4);
            return;
        }
        // A swimmer near: nipped.
        Player swimmer = null;
        for (Player player : level.players()) {
            if (!player.isSpectator() && !player.isCreative() && player.distanceTo(this) < SWIMMER_NEAR && Predator.swimming(player)
                    && (swimmer == null || player.distanceTo(this) < swimmer.distanceTo(this))) {
                swimmer = player;
            }
        }
        if (swimmer != null) {
            Vec3 aim = swimmer.position().add(0, swimmer.getBbHeight() * 0.4, 0);
            Vec3 jaws = position().add(getLookAngle().scale(0.4));
            if (cooldown > 0) {
                circle(swimmer.position(), 2.5, 0.3);
            } else {
                steer(aim, 0.4);
                if (jaws.distanceTo(aim) < BITE_REACH) {
                    swimmer.hurtServer(level, level.damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                    chomp(level, 1.6F);
                    cooldown = 20 + random.nextInt(15);
                    circleSide = -circleSide;
                }
            }
            return;
        }
        // The planks: its own, or another the eel could bite.
        if (plank == null || !Predator.bitable(raft, plank)) {
            plank = Predator.pickPlank(raft, random);
            nibbles = 0;
        }
        if (plank == null) {
            circle(raft.position(), raft.radius() + 2, 0.25);
            return;
        }
        // Just off the plank's open side (half a block out, where a spear from its edge reaches), nose to it, under the
        // surface; a little to one side, so a school spreads along it.
        Direction side = openSide(raft, plank);
        Vec3 inRaft = new Vec3(plank.getX(), 0.5, plank.getZ());
        Vec3 middle = raft.localToWorld(inRaft);
        Vec3 spot = raft.localToWorld(inRaft.add(side.getStepX() * 0.95 - side.getStepZ() * 0.3 * circleSide, -0.7,
                side.getStepZ() * 0.95 + side.getStepX() * 0.3 * circleSide));
        Vec3 out = new Vec3(spot.x - middle.x, 0, spot.z - middle.z).normalize();
        if (position().distanceTo(spot) > 0.6) {
            steer(spot, 0.3);
            return;
        }
        setDeltaMovement(getDeltaMovement().scale(0.4));
        face(out.scale(-1), 0);
        if (cooldown == 0) {
            chomp(level, 1.3F + random.nextFloat() * 0.3F);
            level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.35F, 1.5F);
            cooldown = nibbleTicks();
            // A bite mark every few nibbles, the fourth bite breaking the plank off (as the eel's: Predator.bite).
            if (++nibbles % NIBBLES_A_BITE == 0 && Predator.bite(level, raft, plank)) {
                level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 0.8F, 1.3F);
                plank = null;
            }
        }
    }

    /** The side of a plank open to the sea (of those, the one most out from the raft's middle). */
    private static Direction openSide(RaftEntity raft, BlockPos plank) {
        Direction best = Direction.NORTH;
        double most = -2;
        double length = Math.max(1.0E-4, Math.sqrt(plank.getX() * plank.getX() + plank.getZ() * plank.getZ()));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!raft.blockAt(plank.relative(side)).isAir()) continue;
            double outward = (side.getStepX() * plank.getX() + side.getStepZ() * plank.getZ()) / length;
            if (outward > most) {
                most = outward;
                best = side;
            }
        }
        return best;
    }

    private void chomp(ServerLevel level, float pitch) {
        entityData.set(BITING, true);
        bitingFor = 8;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 0.45F, pitch);
    }

    /** Swims round a point, at a radius. */
    private void circle(Vec3 around, double radius, double speed) {
        Vec3 from = new Vec3(getX() - around.x, 0, getZ() - around.z);
        double angle = Math.atan2(from.z, from.x) + circleSide * 0.5;
        steer(new Vec3(around.x + Math.cos(angle) * radius, around.y - 1.2, around.z + Math.sin(angle) * radius), speed);
    }

    /** Heads for a point (never above the surface, and under a raft rather than through its deck), turning quickly. */
    private void steer(Vec3 to, double speed) {
        double top = surfaceAbove() - 0.4;
        for (RaftEntity ship : level().getEntitiesOfClass(RaftEntity.class, getBoundingBox().inflate(24))) {
            if (ship.isAboard(new Vec3(getX(), ship.getY() + 0.5, getZ()), ship.position(), ship.getYRot())) top = Math.min(top, ship.getY() - 0.9);
        }
        Vec3 goal = new Vec3(to.x, Math.min(to.y, top), to.z);
        Vec3 want = goal.subtract(position());
        double length = want.length();
        want = length > 1.0E-4 ? want.scale(Math.min(speed, length) / length) : Vec3.ZERO;
        Vec3 motion = getDeltaMovement().scale(0.7).add(want.scale(0.3));
        setDeltaMovement(motion);
        if (motion.lengthSqr() > 1.0E-4) face(motion, motion.y);
    }

    private void face(Vec3 direction, double climb) {
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.rotLerp(0.45F, getYRot(), yaw));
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
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }
}
