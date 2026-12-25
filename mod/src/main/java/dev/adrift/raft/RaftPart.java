package dev.adrift.raft;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * One collision box of a raft under sail: what players stand on and bump into, and what they right-click. The raft
 * places each part every tick.
 *
 * <p>On the server, players pass through the parts: each player's own client moves them on the deck and the server
 * takes its word, as it would for a player on a boat. Mobs and dropped items collide on both sides.
 */
public class RaftPart extends PartEntity<RaftEntity> {
    private final int index;
    private boolean active;
    private List<BlockPos> blocks = List.of();

    public RaftPart(RaftEntity raft, int index) {
        super(raft);
        this.index = index;
        this.noPhysics = true;
    }

    /** Puts the part at a box, standing for some of the raft's blocks (one, or a stack of them). */
    void place(AABB box, List<BlockPos> blocks) {
        this.active = true;
        this.blocks = blocks;
        setPosRaw((box.minX + box.maxX) / 2, box.minY, (box.minZ + box.maxZ) / 2);
        setBoundingBox(box);
    }

    /** Puts an unneeded part out of the way. */
    void retire(Vec3 at) {
        this.active = false;
        setPosRaw(at.x, at.y, at.z);
        setBoundingBox(new AABB(at, at));
    }

    public int index() {
        return index;
    }

    /** Whether the part stands for one of the raft's blocks (unneeded parts don't). */
    public boolean active() {
        return active;
    }

    /** The raft blocks this part stands for, relative to the helm. */
    public List<BlockPos> blocks() {
        return blocks;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        if (!active) return false;
        return level().isClientSide() || !(other instanceof Player);
    }

    @Override
    public boolean isPickable() {
        return active;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return active ? getParent().interactAt(blocks, player, hand) : InteractionResult.PASS;
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
