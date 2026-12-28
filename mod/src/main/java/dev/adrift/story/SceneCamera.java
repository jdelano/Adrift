package dev.adrift.story;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The epilogue's camera: an unseen point the {@link Epilogue} moves along its shots, which every watching player looks
 * through (a spectator's camera, as when spectating a mob). It isn't saved; the epilogue removes it when it ends.
 */
public class SceneCamera extends Entity {
    /** Its eye's height above its feet: a player's, so the view doesn't glide up or down when it switches to it. */
    public static final float EYE = 1.62F;

    public SceneCamera(EntityType<? extends SceneCamera> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvisible(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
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
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
