package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.raft.RaftEntity;
import dev.adrift.raft.RaftGraves;
import dev.adrift.survival.Survival;
import java.util.Comparator;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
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
    private static Vec3 mark = Vec3.ZERO;
    private static float health;
    private static BlockPos grave;
    private static BlockPos island;
    private static Vec3 heading = Vec3.ZERO;
    private static double slowest;
    private static int[] located;

    /** Catches /locate's answer: "The nearest adrift:island is at [x, ~, z] ...". */
    @SubscribeEvent
    public static void onSystemChat(net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System event) {
        if (!ENABLED) return;
        var match = java.util.regex.Pattern.compile("adrift:island is at \\[(-?\\d+), ~, (-?\\d+)\\]").matcher(event.getMessage().getString());
        if (match.find()) located = new int[] {Integer.parseInt(match.group(1)), Integer.parseInt(match.group(2))};
    }

    private RaftTestDriver() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        // Wait until the server has let go of the player (a second after this client says it has the deck), or 30 s.
        if (++inWorld < 60 || inWorld < 600 && (RaftClient.sinceBoarded() < 0 || RaftClient.sinceBoarded() < 40)) {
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
                for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16))) {
                    log("  item near: " + item.getItem() + " at local " + ship.worldToLocal(item.position()) + ", in water " + item.isInWater());
                }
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
            // The current: with nobody steering, the raft drifts.
            case 590 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                command("item replace entity @s hotbar.6 with adrift:anchor");
                command("item replace entity @s hotbar.7 with adrift:kelp_bandage 4");
                command("adrift raft go 0 0");
                stand(player, ship, 0, 1);
            }
            // A raft plank clicked on top of the core, where it can't be lashed: it's built there, as any block would be,
            // and doesn't end up in the sea.
            case 594 -> select(player, 0);
            case 596 -> useAt(mc, player, ship, new Vec3(1, 1, 0));
            case 600 -> mark = ship.position();
            case 640 -> {
                log(String.format("drifted %.2f blocks in 40 ticks with the anchor up (current %.2f a tick)", ship.position().distanceTo(mark), 0.03));
                long stray = BlockPos.betweenClosedStream(BlockPos.containing(ship.position()).offset(-6, -3, -6), BlockPos.containing(ship.position()).offset(6, 2, 6))
                        .filter(pos -> mc.level.getBlockState(pos).is(dev.adrift.registry.ModRegistry.RAFT_PLANK.get())).count();
                log("raft plank clicked on top of the core: on the raft " + ship.blockAt(new BlockPos(1, 1, 0)) + "; raft planks in the sea around the raft: "
                        + stray + ", planks in hand " + player.getInventory().getItem(0).getCount());
            }
            // Drop an anchor on the core: the raft stops, and won't sail.
            case 645 -> {
                select(player, 6);
                useAt(mc, player, ship, new Vec3(-1, 1, 0));
            }
            case 652 -> {
                select(player, 4);
                useAt(mc, player, ship, new Vec3(-1, 1.3, 0));
            }
            case 660 -> {
                log("anchor placed: " + ship.blockAt(new BlockPos(-1, 1, 0)) + ", raft anchored: " + ship.anchored());
                mark = ship.position();
                command("adrift raft go 0.2 1");
            }
            case 700 -> log(String.format("anchored, told to sail at 0.2: moved %.3f blocks in 40 ticks", ship.position().distanceTo(mark)));
            case 702 -> {
                command("adrift raft go 0 0");
                player.setXRot(20);
                mc.options.hideGui = true;
            }
            case 704 -> shot("6_anchor_down");
            // A patch of fresh water in the sea, to see the two blues side by side.
            case 705 -> {
                command("fill ~3 ~-2 ~-2 ~7 ~-2 ~2 adrift:fresh_water replace minecraft:water");
                player.setYRot(-90);
                player.setXRot(35);
            }
            case 712 -> shot("7_salt_and_fresh_water");
            case 714 -> {
                mc.options.hideGui = false;
                useAt(mc, player, ship, new Vec3(-1, 1.3, 0));
            }
            case 720 -> {
                log("anchor raised, raft anchored: " + ship.anchored());
                mark = ship.position();
            }
            case 760 -> log(String.format("anchor up again: drifted %.2f blocks in 40 ticks", ship.position().distanceTo(mark)));
            // Thirst: salt water makes it worse, fresh water quenches it.
            case 762 -> {
                command("difficulty easy");
                command("adrift thirst 10");
                command("item replace entity @s hotbar.8 with adrift:salt_water_bottle");
                command("gamerule natural_health_regeneration");
            }
            case 770 -> {
                log("thirst before drinking: " + Survival.thirst(player));
                select(player, 8);
                player.setXRot(-60);
                hold(mc.options.keyUse, true);
            }
            case 815 -> {
                hold(mc.options.keyUse, false);
                log("after a bottle of salt water: thirst " + Survival.thirst(player) + ", holding " + player.getMainHandItem());
                command("item replace entity @s hotbar.8 with minecraft:potion[potion_contents={potion:\"minecraft:water\"}]");
            }
            case 820 -> hold(mc.options.keyUse, true);
            case 865 -> {
                hold(mc.options.keyUse, false);
                log("after a bottle of fresh water: thirst " + Survival.thirst(player) + ", holding " + player.getMainHandItem());
            }
            // Dip the empty bottle in the sea past the planks: salt water.
            case 870 -> aimAt(player, ship, new Vec3(0, 0.4, 3.2));
            case 872 -> KeyMapping.click(mc.options.keyUse.getKey());
            case 880 -> log("bottle dipped in the sea holds: " + player.getMainHandItem());
            // Healing: a full stomach doesn't heal, a bandage does.
            case 885 -> {
                command("damage @s 8 minecraft:generic");
                player.setXRot(-60);
            }
            case 890 -> health = player.getHealth();
            case 950 -> log(String.format("hurt to %.1f with full hunger (%d, saturation %.1f): %.1f after 60 ticks", health,
                    player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel(), player.getHealth()));
            case 952 -> {
                select(player, 7);
                health = player.getHealth();
                hold(mc.options.keyUse, true);
            }
            case 1000 -> {
                hold(mc.options.keyUse, false);
                log(String.format("kelp bandage: health %.1f -> %.1f, bandages left %d", health, player.getHealth(), player.getMainHandItem().getCount()));
                command("adrift thirst");
            }
            case 1005 -> shot("8_thirst_bar");
            // Dying: the grave (Corail Tombstone's, when the pack is loaded) goes on the raft, and gives the things back.
            case 1010 -> {
                command("gamerule immediate_respawn true");
                command("item replace entity @s hotbar.4 with minecraft:diamond 5");
            }
            case 1015 -> {
                log("tombstone loaded: " + net.neoforged.fml.ModList.get().isLoaded("tombstone") + "; diamonds before dying: "
                        + player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND));
                command("kill @s");
            }
            case 1080 -> {
                grave = ship.grid().entrySet().stream().filter(e -> dev.adrift.raft.RaftGraves.isGrave(e.getValue())).map(java.util.Map.Entry::getKey)
                        .findFirst().orElse(null);
                log("after dying and respawning: aboard " + ship.isAboard(player.position(), ship.position(), ship.getYRot()) + ", grave on the raft at "
                        + grave + (grave == null ? "" : " (" + ship.blockAt(grave) + ")") + ", diamonds in hand " + player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND));
                if (grave != null) {
                    aimAt(player, ship, new Vec3(grave.getX(), grave.getY() + 0.4, grave.getZ()));
                    mc.options.hideGui = true;
                }
            }
            case 1082 -> shot("9_grave_on_the_raft");
            case 1085 -> {
                mc.options.hideGui = false;
                if (grave != null) {
                    select(player, 8);
                    useAt(mc, player, ship, new Vec3(grave.getX(), grave.getY() + 0.4, grave.getZ()));
                }
            }
            case 1086, 1091 -> {
                var hit = mc.hitResult;
                log("at the grave click: Minecraft's crosshair " + (hit == null ? "null" : hit.getType() + " at " + hit.getLocation()
                        + (hit instanceof net.minecraft.world.phys.EntityHitResult e ? " on " + e.getEntity() : "")
                        + (hit instanceof net.minecraft.world.phys.BlockHitResult b ? " block " + mc.level.getBlockState(b.getBlockPos()) : ""))
                        + "; raft aim " + RaftInput.aim(mc, player, false) + "; screen " + mc.screen + ", hands busy " + player.isHandsBusy()
                        + ", using " + player.isUsingItem() + ", holding " + player.getMainHandItem());
            }
            case 1090 -> {
                if (grave != null && RaftGraves.isGrave(ship.blockAt(grave))) useAt(mc, player, ship, new Vec3(grave.getX(), grave.getY() + 0.4, grave.getZ()));
            }
            case 1100 -> log("after opening the grave: diamonds " + player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND)
                    + ", grave still there " + (grave != null && dev.adrift.raft.RaftGraves.isGrave(ship.blockAt(grave))));
            // An island dead ahead of the drifting raft, with the current sped up: the raft flows on round it, never
            // stopping, and the player stays aboard.
            case 1110 -> command("adrifttest current 10");
            case 1112 -> mark = ship.position();
            case 1132 -> {
                heading = ship.position().subtract(mark).normalize();
                Vec3 center = ship.position().add(heading.scale(26));
                island = new BlockPos(Mth.floor(center.x), 0, Mth.floor(center.z));
                command("adrifttest island " + island.getX() + " " + island.getZ() + " 8");
                mark = ship.position();
                slowest = Double.MAX_VALUE;
            }
            case 1290 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(40);
            }
            case 1292 -> shot("10_sliding_round_an_island");
            case 1294 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 1452 -> {
                Vec3 from = ship.position().subtract(island.getX() + 0.5, 0, island.getZ() + 0.5);
                double along = from.x * heading.x + from.z * heading.z;
                double across = -from.x * heading.z + from.z * heading.x;
                log(String.format("round the island: the raft is now %.1f blocks past its middle and %.1f to the side; slowest second %.2f blocks; aboard %s",
                        along, across, slowest, ship.isAboard(player.position(), ship.position(), ship.getYRot())));
                command("adrifttest current 1");
            }
            // A real island of the world, if it has any (the flat test world has none).
            case 1460 -> command("locate structure adrift:island");
            case 1480 -> {
                log("nearest island: " + (located == null ? "none" : located[0] + ", " + located[1]));
                if (located != null) {
                    command("gamemode spectator");
                    command("tp @s " + (located[0] - 24) + " 82 " + (located[1] - 24) + " -45 35");
                }
            }
            case 1540 -> {
                if (located != null) shot("11_an_island");
            }
            case 1550 -> {
                report(mc, player, "done");
                mc.stop();
            }
            default -> {}
        }
        if (tick > 1132 && tick <= 1452 && tick % 20 == 12 && ship != null) {
            slowest = Math.min(slowest, ship.position().distanceTo(mark));
            mark = ship.position();
        }
        if (tick > 0 && tick % 20 == 0 && tick < 1460 && ship != null) {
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
