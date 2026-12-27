package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.raft.RaftEntity;
import dev.adrift.raft.RaftGetter;
import dev.adrift.raft.RaftNet;
import dev.adrift.raft.RaftPart;
import dev.adrift.registry.ModRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * Aiming at a raft's blocks and clicking them. The raft's real blocks are in the hold, so the game's own crosshair never
 * finds them: this traces the player's line of sight through each ship nearby, in the ship's own frame, and when it hits
 * a raft block nearer than anything in the world, the click goes to the server for that block instead (see
 * RaftInteraction). Right-click uses the block or places against it; right-clicking the water beside the raft with a
 * raft plank lashes it on; left-click breaks the block, taking as long as it would anywhere.
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class RaftInput {
    /** A raft block (or, if {@code water}, a cell of water beside the raft) in the player's sights. */
    public record Target(RaftEntity ship, BlockPos local, Direction face, Vec3 hit, boolean water, double distance) {}

    private static @Nullable Target breaking;
    private static float progress;

    private RaftInput() {}

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || player.isSpectator()) return;
        ItemStack stack = player.getItemInHand(event.getHand());
        if (event.isUseItem()) {
            // Eating and drinking work as anywhere, whatever's in front of you, but for a bottle into what takes one
            // (a still, a cauldron).
            Target target = aim(mc, player, dev.adrift.raft.RaftInteraction.lashable(stack));
            if (stack.has(DataComponents.CONSUMABLE) && (target == null || target.water() || !target.ship().blockAt(target.local()).is(ModRegistry.TAKES_BOTTLES))) return;
            if (target == null) return;
            if (target.water()) {
                ClientPacketDistributor.sendToServer(new RaftNet.Lash(target.ship().getId(), target.local(), event.getHand()));
            } else {
                ClientPacketDistributor.sendToServer(new RaftNet.Use(target.ship().getId(), target.local(), target.face(), target.hit(), event.getHand(), player.getYRot()));
            }
            event.setCanceled(true);
            event.setSwingHand(true);
        } else if (event.isAttack()) {
            Target target = aim(mc, player, false);
            if (target == null) return;
            event.setCanceled(true);
            event.setSwingHand(true);
            if (player.isCreative()) {
                ClientPacketDistributor.sendToServer(new RaftNet.Break(target.ship().getId(), target.local()));
            } else {
                breaking = target;
                progress = 0;
            }
        }
    }

    /** Breaking a raft block over time, while the attack button stays down and the block stays in sight. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (breaking == null) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !mc.options.keyAttack.isDown() || mc.screen != null) {
            breaking = null;
            return;
        }
        Target now = aim(mc, player, false);
        if (now == null) {
            breaking = null;
            return;
        }
        if (now.ship() != breaking.ship() || !now.local().equals(breaking.local())) {
            breaking = now;
            progress = 0;
        }
        BlockState state = now.ship().blockAt(now.local());
        if (dev.adrift.raft.RaftInteraction.loaded(now.ship(), now.local()) && state.is(ModRegistry.RAFT_FRAME)
                && player.getMainHandItem().getItem() instanceof dev.adrift.raft.HammerItem) {
            // A floor plank with something on it stays until that's taken off.
            if (player.tickCount % 20 == 0) player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.plank_loaded"));
            if (player.tickCount % 4 == 0) player.swing(InteractionHand.MAIN_HAND);
            return;
        }
        if (needsHammer(player, state)) {
            // The raft's frame comes apart only with a hammer (John's call): say so, once a swing or so.
            if (player.tickCount % 20 == 0) player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.needs_hammer"));
            if (player.tickCount % 4 == 0) player.swing(InteractionHand.MAIN_HAND);
            return;
        }
        progress += state.getDestroyProgress(player, new RaftGetter(now.ship()), now.local());
        if (player.tickCount % 4 == 0) {
            player.swing(InteractionHand.MAIN_HAND);
            // As Minecraft does while a block's being broken: its hit sound, and chips of it flying off the face struck.
            Vec3 at = now.ship().localToWorld(new Vec3(now.local().getX(), now.local().getY() + 0.5, now.local().getZ()));
            var sound = state.getSoundType();
            mc.level.playLocalSound(at.x, at.y, at.z, sound.getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F,
                    sound.getPitch() * 0.5F, false);
            Vec3 face = now.ship().localToWorld(now.hit().subtract(0.5, 0, 0.5));
            for (int i = 0; i < 3; i++) {
                mc.level.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, state),
                        face.x + (mc.level.getRandom().nextDouble() - 0.5) * 0.3, face.y + (mc.level.getRandom().nextDouble() - 0.5) * 0.3,
                        face.z + (mc.level.getRandom().nextDouble() - 0.5) * 0.3, 0, 0, 0);
            }
        }
        if (progress >= 1) {
            ClientPacketDistributor.sendToServer(new RaftNet.Break(now.ship().getId(), now.local()));
            breaking = null;
            progress = 0;
        }
    }

    /** Whether a raft block is part of the raft's frame, which only a hammer takes apart, and the player has none in hand. */
    public static boolean needsHammer(net.minecraft.world.entity.player.Player player, BlockState state) {
        return state.is(ModRegistry.RAFT_FRAME) && !(player.getMainHandItem().getItem() instanceof dev.adrift.raft.HammerItem) && !player.isCreative();
    }

    /** The raft block the player is breaking, if any (for its cracks: RaftRenderer). */
    public static @Nullable Target breakingTarget() {
        return breaking;
    }

    /** How far through breaking a raft block the player is, 0 to 1, or -1. */
    public static float breakingProgress() {
        return breaking == null ? -1 : Mth.clamp(progress, 0, 1);
    }

    /**
     * The nearest raft block in the player's sights, within reach and nearer than anything in the world; with
     * {@code water}, an empty cell of water beside the raft counts too, where a plank could be lashed on.
     */
    public static @Nullable Target aim(Minecraft mc, LocalPlayer player, boolean water) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        Target best = null;
        for (RaftEntity ship : mc.level.getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(64))) {
            // The ship's frame, shifted half a block so each block sits on the whole-number grid as ray tracing expects.
            Vec3 from = ship.worldToLocal(eye).add(0.5, 0, 0.5);
            Vec3 to = ship.worldToLocal(end).add(0.5, 0, 0.5);
            BlockHitResult hit = new RaftGetter(ship).clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.BLOCK) {
                double distance = hit.getLocation().distanceTo(from);
                if (best == null || distance < best.distance()) best = new Target(ship, hit.getBlockPos(), hit.getDirection(), hit.getLocation(), false, distance);
            } else if (water && from.y > 1 && to.y < 1) {
                // The raft's floor sits in the water's top layer, so the surface is at the floor's top, local height 1.
                Vec3 at = from.add(to.subtract(from).scale((from.y - 1) / (from.y - to.y)));
                BlockPos cell = new BlockPos(Mth.floor(at.x), 0, Mth.floor(at.z));
                boolean beside = false;
                for (Direction side : Direction.Plane.HORIZONTAL) beside |= !ship.blockAt(cell.relative(side)).isAir();
                double distance = at.distanceTo(from);
                if (ship.blockAt(cell).isAir() && beside && (best == null || distance < best.distance())) {
                    best = new Target(ship, cell, Direction.UP, at, true, distance);
                }
            }
        }
        if (best == null) return null;
        HitResult world = mc.hitResult;
        if (world != null && world.getType() != HitResult.Type.MISS && !(world instanceof EntityHitResult entity && entity.getEntity() instanceof RaftPart)
                && world.getLocation().distanceTo(eye) < best.distance()) {
            return null;
        }
        return best;
    }
}
