package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.raft.RaftEntity;
import java.util.Comparator;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * An in-game test of the raft and its hold, run with ADRIFT_TEST set while joining a world (tools/raft_test.sh). The
 * player starts on the raft's 3x3 core; the test lashes planks onto the water beside it, places a furnace, a chest and
 * a helm on them, loads the furnace, opens it and sails with it open, takes the helm and steers, checks the furnace
 * smelted on the way, breaks the chest and looks for its drop on the deck, and tries to break the core. It logs
 * "[adrift-test]" lines and takes screenshots, then closes the game. Does nothing otherwise.
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class RaftTestDriver {
    private static final boolean ENABLED = System.getenv("ADRIFT_TEST") != null;
    private static int tick = -1;
    private static int inWorld;

    private RaftTestDriver() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (++inWorld < 60) {
            if (inWorld % 10 == 1) {
                RaftEntity near = raft(mc, player);
                log("joining, tick " + inWorld + ": player at " + player.position() + ", onGround " + player.onGround() + ", inWater " + player.isInWater()
                        + (near == null ? ", no raft yet" : ", raft at " + near.position() + " with " + near.grid().size() + " blocks and " + near.getParts().length + " parts"));
            }
            return;
        }
        tick++;
        RaftEntity ship = raft(mc, player);
        switch (tick) {
            case 0 -> {
                report(mc, player, "joined");
                command("time set noon");
                command("item replace entity @s hotbar.0 with adrift:raft_plank 16");
                command("item replace entity @s hotbar.1 with minecraft:furnace");
                command("item replace entity @s hotbar.2 with minecraft:chest");
                command("item replace entity @s hotbar.3 with adrift:helm");
            }
            // Stand at the core's south edge, and lash three planks onto the water beyond it.
            case 20 -> {
                select(player, 0);
                stand(player, ship, 0, 1);
            }
            case 25 -> useAt(mc, player, ship, new Vec3(-1, 0, 2));
            case 30 -> useAt(mc, player, ship, new Vec3(0, 0, 2));
            case 35 -> useAt(mc, player, ship, new Vec3(1, 0, 2));
            case 45 -> report(mc, player, "after lashing three planks");
            // A furnace and a chest on the new planks, a helm on the core's north edge facing north.
            case 50 -> {
                select(player, 1);
                useAt(mc, player, ship, new Vec3(1, 1, 2));
            }
            case 56 -> {
                select(player, 2);
                useAt(mc, player, ship, new Vec3(-1, 1, 2));
            }
            case 62 -> {
                select(player, 3);
                useAt(mc, player, ship, new Vec3(0, 1, -1));
            }
            case 72 -> {
                report(mc, player, "after placing a furnace, a chest and a helm");
                shot("1_built");
            }
            // Load the furnace (in the hold) with raw iron and coal, then open it on the deck.
            case 80 -> {
                BlockPos furnace = ship.origin().offset(1, 1, 2);
                command("execute in adrift:hold run item replace block " + at(furnace) + " container.0 with minecraft:raw_iron 8");
                command("execute in adrift:hold run item replace block " + at(furnace) + " container.1 with minecraft:coal 2");
            }
            case 90 -> {
                select(player, 4);
                useAt(mc, player, ship, new Vec3(1, 1.5, 1.5));
            }
            case 100 -> log("furnace screen open: " + (mc.screen instanceof AbstractFurnaceScreen<?>) + " (" + screenName(mc) + ")");
            case 105 -> command("adrift raft go 0.15 0.5");
            case 165 -> {
                log("after sailing 60 ticks with it open, furnace screen still open: " + (mc.screen instanceof AbstractFurnaceScreen<?>)
                        + ", menu " + player.containerMenu.getClass().getSimpleName());
                shot("2_furnace_open_while_sailing");
            }
            case 166 -> player.closeContainer();
            case 168 -> {
                aimAt(player, ship, new Vec3(0, 1.1, 2.6));
                mc.options.hideGui = true;
            }
            case 170 -> shot("3_chest_and_furnace_while_sailing");
            case 174 -> {
                mc.options.hideGui = false;
                command("adrift raft go 0 0");
            }
            // Take the helm (aim at its south face) and steer: forward, then right.
            case 180 -> useAt(mc, player, ship, new Vec3(0, 1.5, -0.5));
            case 190 -> {
                log("riding the raft after clicking the helm: " + (player.getVehicle() instanceof RaftEntity));
                hold(mc.options.keyUp, true);
            }
            case 270 -> hold(mc.options.keyRight, true);
            case 310 -> {
                hold(mc.options.keyRight, false);
                hold(mc.options.keyUp, false);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(30);
            }
            case 320 -> shot("4_steering");
            case 330 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                hold(mc.options.keyShift, true);
            }
            case 335 -> hold(mc.options.keyShift, false);
            case 360 -> command("adrift raft go 0 0");
            case 380 -> {
                report(mc, player, "after steering");
                command("execute in adrift:hold run data get block " + at(ship.origin().offset(1, 1, 2)) + " Items");
            }
            // Break the chest by hand (it takes a few seconds), and look for it on the deck.
            case 390 -> {
                select(player, 5);
                stand(player, ship, 0, 1);
            }
            case 395 -> {
                aimAt(player, ship, new Vec3(-1, 1.4, 2));
                hold(mc.options.keyAttack, true);
                KeyMapping.click(mc.options.keyAttack.getKey());
            }
            case 495 -> hold(mc.options.keyAttack, false);
            case 505 -> {
                long drops = mc.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6)).stream()
                        .filter(item -> item.getItem().is(net.minecraft.world.item.Items.CHEST)).count();
                log("chest broken: " + ship.blockAt(new BlockPos(-1, 1, 2)).isAir() + ", chest items on the deck: " + drops
                        + ", chests in the player's inventory: " + player.getInventory().countItem(net.minecraft.world.item.Items.CHEST));
            }
            // Try to break a core block: it shouldn't budge.
            case 510 -> {
                aimAt(player, ship, new Vec3(1, 0.9, 0));
                hold(mc.options.keyAttack, true);
                KeyMapping.click(mc.options.keyAttack.getKey());
            }
            case 570 -> {
                hold(mc.options.keyAttack, false);
                log("core block still there after 60 ticks of hitting it: " + !ship.blockAt(new BlockPos(1, 0, 0)).isAir());
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 580 -> shot("5_end");
            case 600 -> {
                report(mc, player, "done");
                mc.stop();
            }
            default -> {}
        }
        if (tick > 0 && tick % 20 == 0 && tick < 600 && ship != null) {
            Vec3 local = ship.worldToLocal(player.position());
            log(String.format("t=%d raft %.1f %.1f %.1f yaw %.1f, %d blocks | player on it at %.2f %.2f %.2f, aboard %s, onGround %s, inWater %s",
                    tick, ship.getX(), ship.getY(), ship.getZ(), ship.getYRot(), ship.grid().size(), local.x, local.y, local.z,
                    ship.isAboard(player.position(), ship.position(), ship.getYRot()), player.onGround(), player.isInWater()));
        }
    }

    private static RaftEntity raft(Minecraft mc, LocalPlayer player) {
        return mc.level.getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(48)).stream()
                .min(Comparator.comparingDouble(r -> r.distanceToSqr(player))).orElse(null);
    }

    private static void report(Minecraft mc, LocalPlayer player, String when) {
        RaftEntity ship = raft(mc, player);
        if (ship == null) {
            log(when + ": no raft near; player at " + player.position());
            return;
        }
        StringBuilder blocks = new StringBuilder();
        ship.grid().forEach((local, state) -> {
            if (!state.is(dev.adrift.registry.ModRegistry.RAFT_CORE.get())) blocks.append(' ').append(local.toShortString()).append('=').append(state.getBlock().getName().getString());
        });
        log(String.format("%s: raft %d, %d blocks (%d block entities, %d parts), hold at %s; player aboard %s; besides the core:%s", when,
                ship.raft(), ship.grid().size(), ship.blockEntities().size(), ship.getParts().length, ship.origin().toShortString(),
                ship.isAboard(player.position(), ship.position(), ship.getYRot()), blocks));
    }

    private static String screenName(Minecraft mc) {
        return mc.screen == null ? "none" : mc.screen.getClass().getSimpleName();
    }

    private static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    private static void select(LocalPlayer player, int slot) {
        player.getInventory().setSelectedSlot(slot);
    }

    /** Puts the player on the deck at a local column, standing on the core. */
    private static void stand(LocalPlayer player, RaftEntity ship, double x, double z) {
        Vec3 at = ship.localToWorld(new Vec3(x, 1, z));
        player.setPos(at.x, at.y, at.z);
        log("standing at local " + x + ", 1, " + z);
    }

    private static void aimAt(LocalPlayer player, RaftEntity ship, Vec3 local) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, ship.localToWorld(local));
    }

    /** Looks at a point on the raft (local, in the ship's frame) and right-clicks, as a player would. */
    private static void useAt(Minecraft mc, LocalPlayer player, RaftEntity ship, Vec3 local) {
        aimAt(player, ship, local);
        RaftInput.Target target = RaftInput.aim(mc, player, player.getMainHandItem().is(dev.adrift.registry.ModRegistry.RAFT_PLANK_ITEM.get()));
        log("right-click at local " + local + ": aiming at " + (target == null ? "nothing on the raft"
                : (target.water() ? "water beside " : "block ") + target.local().toShortString() + " face " + target.face()));
        KeyMapping.click(mc.options.keyUse.getKey());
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

    private static void log(String message) {
        Adrift.LOGGER.info("[adrift-test] {}", message);
    }
}
