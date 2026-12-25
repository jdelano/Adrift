package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.raft.HelmBlock;
import dev.adrift.raft.RaftEntity;
import dev.adrift.raft.RaftPart;
import java.util.Comparator;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * An in-game test of the sailing raft, run with ADRIFT_TEST set and a world loaded (./gradlew runClient -PquickPlay=...).
 * It builds a raft, sets sail, sails and turns with the player walking about on deck, takes the helm and steers, drops
 * anchor, and logs "[adrift-test]" lines and takes screenshots on the way; then it closes the game. Does nothing
 * otherwise.
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class RaftTestDriver {
    private static final boolean ENABLED = System.getenv("ADRIFT_TEST") != null;
    private static int tick = -1;
    private static int inWorld;
    private static Vec3 lastRaft;

    private RaftTestDriver() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (++inWorld < 60) return;
        tick++;
        switch (tick) {
            case 0 -> command("gamerule send_command_feedback true");
            case 5 -> command("time set noon");
            case 10 -> command("adrift raft build");
            case 40 -> shot("1_built");
            case 50 -> command("adrift raft sail");
            case 60 -> dumpParts(mc, player);
            case 70 -> shot("2_under_sail");
            // A: the raft still, square on; strafe right into the rail.
            case 80 -> hold(mc.options.keyRight, true);
            case 100 -> hold(mc.options.keyRight, false);
            // B: turn the raft 45 degrees and stop; strafe left into the other rail.
            case 110 -> command("adrift raft go 0 3");
            case 125 -> command("adrift raft go 0 0");
            case 135 -> hold(mc.options.keyLeft, true);
            case 165 -> hold(mc.options.keyLeft, false);
            // C: sail and turn; walk forward, then strafe right into the rail.
            case 175 -> command("adrift raft go 0.2 0.6");
            case 185 -> hold(mc.options.keyUp, true);
            case 205 -> hold(mc.options.keyUp, false);
            case 210 -> hold(mc.options.keyRight, true);
            case 235 -> hold(mc.options.keyRight, false);
            case 240 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(35);
            }
            case 250 -> shot("3_sailing_third_person");
            case 255 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            // D: stop, take the helm and steer.
            case 260 -> command("adrift raft go 0 0");
            case 270 -> takeHelm(mc, player);
            case 280 -> hold(mc.options.keyUp, true);
            case 340 -> hold(mc.options.keyRight, true);
            case 380 -> hold(mc.options.keyRight, false);
            case 400 -> {
                hold(mc.options.keyUp, false);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 410 -> shot("4_steering");
            case 420 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                hold(mc.options.keyShift, true);
            }
            case 425 -> hold(mc.options.keyShift, false);
            // E: drop anchor.
            case 470 -> {
                lastRaft = raft(mc, player) == null ? null : raft(mc, player).position();
                command("adrift raft anchor");
            }
            case 490 -> {
                checkAnchored(mc, player);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 500 -> shot("5_anchored");
            case 520 -> {
                log("done");
                mc.stop();
            }
            default -> {}
        }
        if (tick >= 80 && tick <= 240 && tick % 5 == 0) report(mc, player);
        else if (tick % 10 == 0 && tick >= 50 && tick < 470) report(mc, player);
    }

    private static void command(String command) {
        log("> /" + command);
        Minecraft.getInstance().player.connection.sendCommand(command);
    }

    private static void hold(KeyMapping key, boolean down) {
        log((down ? "press " : "release ") + key.getName());
        key.setDown(down);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "adrift_" + name + ".png", mc.getMainRenderTarget(), 1, message -> log("screenshot " + name));
    }

    private static RaftEntity raft(Minecraft mc, LocalPlayer player) {
        return mc.level.getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(32)).stream()
                .min(Comparator.comparingDouble(r -> r.distanceToSqr(player))).orElse(null);
    }

    /** Where the player is on the raft, and whether they're still aboard. */
    private static void report(Minecraft mc, LocalPlayer player) {
        RaftEntity raft = raft(mc, player);
        if (raft == null) {
            log(String.format("t=%d no raft; player at %.2f %.2f %.2f", tick, player.getX(), player.getY(), player.getZ()));
            return;
        }
        Vec3 local = RaftEntity.toRaft(player.getX() - raft.getX(), player.getY() - raft.getY(), player.getZ() - raft.getZ(), raft.getYRot());
        log(String.format("t=%d raft %.2f %.2f %.2f yaw %.1f | player on it at %.2f %.2f %.2f, aboard %s, onGround %s, inWater %s, riding %s",
                tick, raft.getX(), raft.getY(), raft.getZ(), raft.getYRot(), local.x, local.y, local.z,
                raft.isAboard(player.position(), raft.position(), raft.getYRot()), player.onGround(), player.isInWater(), player.isPassenger()));
    }

    /** Logs the raft's collision boxes, relative to the helm, to check them against what was built. */
    private static void dumpParts(Minecraft mc, LocalPlayer player) {
        RaftEntity raft = raft(mc, player);
        if (raft == null) return;
        int active = 0;
        StringBuilder rails = new StringBuilder();
        for (RaftPart part : raft.getParts()) {
            if (!part.active()) continue;
            active++;
            var box = part.getBoundingBox().move(-raft.getX(), -raft.getY(), -raft.getZ());
            if (box.maxY > 1.01) rails.append(String.format(" [%.3f..%.3f, %.2f..%.2f, %.3f..%.3f]", box.minX, box.maxX, box.minY, box.maxY, box.minZ, box.maxZ));
        }
        log("parts: " + active + " active; above the deck:" + rails);
    }

    /** Right-clicks the helm's collision part, as a player would, to take the wheel. */
    private static void takeHelm(Minecraft mc, LocalPlayer player) {
        RaftEntity raft = raft(mc, player);
        if (raft == null) {
            log("takeHelm: no raft");
            return;
        }
        for (RaftPart part : raft.getParts()) {
            if (part.active() && raft.isHelm(part.blocks())) {
                log("takeHelm: right-clicking the helm, part " + part.index());
                mc.gameMode.interact(player, part, new EntityHitResult(part), InteractionHand.MAIN_HAND);
                return;
            }
        }
        log("takeHelm: no helm part");
    }

    /** After dropping anchor: the helm and the chest are blocks again, near the player. */
    private static void checkAnchored(Minecraft mc, LocalPlayer player) {
        int helms = 0, chests = 0, planks = 0;
        BlockPos chest = null;
        BlockPos around = lastRaft == null ? player.blockPosition() : BlockPos.containing(lastRaft);
        for (BlockPos at : BlockPos.betweenClosed(around.offset(-10, -3, -10), around.offset(10, 4, 10))) {
            var state = mc.level.getBlockState(at);
            if (state.getBlock() instanceof HelmBlock) helms++;
            if (state.getBlock() instanceof ChestBlock) {
                chests++;
                chest = at.immutable();
            }
            if (state.is(dev.adrift.registry.ModRegistry.RAFT_PLANK.get())) planks++;
        }
        log(String.format("anchored: %d helm, %d chest, %d raft planks where the raft was; rafts left %s; player at %.2f %.2f %.2f onGround %s inWater %s",
                helms, chests, planks, raft(mc, player) != null, player.getX(), player.getY(), player.getZ(), player.onGround(), player.isInWater()));
        if (chest != null) command("data get block " + chest.getX() + " " + chest.getY() + " " + chest.getZ() + " Items");
    }

    private static void log(String message) {
        Adrift.LOGGER.info("[adrift-test] {}", message);
    }
}
