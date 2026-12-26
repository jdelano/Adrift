package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.client.CraftPickerScreen;
import dev.adrift.flotsam.FlotsamEntity;
import dev.adrift.flotsam.HookEntity;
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
    private static FlotsamEntity passing;
    private static int insideTicks;
    private static double closest;
    private static int plastic;
    private static int carried;
    private static int scrap;
    private static HookEntity hook;
    private static String counts = "";
    private static net.minecraft.world.item.ItemStack storyBook;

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
                // Nothing at spawn but the story book (John's call).
                StringBuilder carried = new StringBuilder();
                for (net.minecraft.world.item.ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                    if (stack.isEmpty()) continue;
                    carried.append(' ').append(stack.getCount()).append(' ').append(stack.getItem());
                    if (stack.is(net.minecraft.world.item.Items.WRITTEN_BOOK)) storyBook = stack.copy();
                }
                var content = storyBook == null ? null : storyBook.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                log("carried at the first join:" + carried + (content == null ? "; no story book"
                        : "; the story book: \"" + content.title().raw() + "\" by " + content.author() + ", " + content.pages().size() + " pages"));
                command("time set noon");
                command("adrifttest flotsam off");
                command("item replace entity @s hotbar.0 with adrift:raft_plank 16");
                command("item replace entity @s hotbar.1 with minecraft:furnace");
                command("item replace entity @s hotbar.2 with minecraft:chest");
                command("item replace entity @s hotbar.3 with adrift:helm");
            }
            case 3 -> {
                var access = storyBook == null ? null : net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess.fromItem(storyBook);
                if (access != null) mc.setScreen(new net.minecraft.client.gui.screens.inventory.BookViewScreen(access));
            }
            case 8 -> shot("0_the_story_book");
            case 12 -> mc.setScreen(null);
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
            // Flotsam. A piece in the drifting raft's way: the raft overtakes it, and it slides past along the edge.
            case 1110 -> {
                command("adrifttest current 5");
                mark = ship.position();
            }
            case 1130 -> {
                heading = ship.position().subtract(mark).normalize();
                summon("adrift:driftwood", ship.position().add(heading.scale(7)).add(0, FlotsamEntity.AFLOAT, 0));
            }
            case 1135 -> {
                Vec3 at = ship.position().add(heading.scale(7));
                passing = mc.level.getEntitiesOfClass(FlotsamEntity.class, player.getBoundingBox().inflate(32)).stream()
                        .min(Comparator.comparingDouble(f -> f.position().distanceToSqr(at.x, f.getY(), at.z))).orElse(null);
                insideTicks = 0;
                closest = Double.MAX_VALUE;
            }
            case 1200 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(35);
            }
            case 1202 -> shot("12_flotsam_sliding_past");
            case 1204 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 1340 -> {
                if (passing == null) {
                    log("the passing piece: never seen");
                } else {
                    Vec3 from = passing.position().subtract(ship.position());
                    log(String.format("the passing piece: %d ticks inside the raft, closest to the player %.2f blocks; now %.1f along and %.1f across from the raft's middle; afloat %s",
                            insideTicks, closest, from.x * heading.x + from.z * heading.z, -from.x * heading.z + from.z * heading.x, !passing.isRemoved()));
                }
                command("adrifttest current 1");
            }
            // Picked up by hand: look at it, right-click. A barrel gives its supplies.
            case 1345 -> {
                // Clear of the plank built on the core at (1, 1, 0), which would take the click (as a block in the way should).
                summon("adrift:plastic", ship.localToWorld(new Vec3(2.4, FlotsamEntity.AFLOAT, -1.6)));
                summon("minecraft:barrel", ship.localToWorld(new Vec3(-2.4, FlotsamEntity.AFLOAT, 0.5)));
            }
            case 1347 -> stand(player, ship, 1, -1);
            case 1351 -> lookAtFlotsam(mc, player, "adrift:plastic");
            case 1352 -> {
                plastic = player.getInventory().countItem(dev.adrift.registry.ModRegistry.PLASTIC.get());
                clickCrosshair(mc);
            }
            case 1356 -> stand(player, ship, 0, 0);
            case 1360 -> {
                log("after picking up the plastic: plastic " + plastic + " -> " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.PLASTIC.get())
                        + ", plastic still afloat " + afloat(mc, player, "adrift:plastic"));
                lookAtFlotsam(mc, player, "minecraft:barrel");
            }
            case 1361 -> {
                carried = carried(player);
                clickCrosshair(mc);
            }
            case 1368 -> log("after opening the barrel: items carried " + carried + " -> " + carried(player) + ", barrels carried "
                    + player.getInventory().countItem(net.minecraft.world.item.Items.BARREL) + ", barrel still afloat " + afloat(mc, player, "minecraft:barrel"));
            // The hook: thrown, it floats; a piece drifting into it is caught; reeled in, the piece comes too.
            case 1372 -> command("item replace entity @s hotbar.5 with adrift:hook");
            case 1376 -> select(player, 5);
            case 1378 -> aimAt(player, ship, new Vec3(8, 3, 0.5));
            case 1380 -> {
                log("throwing the hook");
                KeyMapping.click(mc.options.keyUse.getKey());
            }
            case 1420 -> {
                hook = mc.level.getEntitiesOfClass(HookEntity.class, player.getBoundingBox().inflate(32)).stream().findFirst().orElse(null);
                log("the hook: " + (hook == null ? "not out" : String.format("out %.1f blocks away, %.2f above the raft's water", hook.distanceTo(player), hook.getY() - ship.getY())));
                scrap = player.getInventory().countItem(dev.adrift.registry.ModRegistry.SCRAP.get());
                if (hook != null) summon("adrift:scrap", hook.position().add(0.4, 0, 0.3));
            }
            case 1424 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(25);
            }
            case 1426 -> shot("13_the_hook_out");
            case 1428 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 1432 -> {
                log("reeling in");
                KeyMapping.click(mc.options.keyUse.getKey());
            }
            case 1480 -> log("after reeling in: scrap " + scrap + " -> " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.SCRAP.get())
                    + ", hook still out " + !mc.level.getEntitiesOfClass(HookEntity.class, player.getBoundingBox().inflate(32)).isEmpty()
                    + ", hook damage " + player.getMainHandItem().getDamageValue());
            // Flotsam set afloat round the raft by itself.
            case 1490 -> {
                select(player, 4);
                command("adrifttest flotsam on");
                summon("adrift:driftwood", ship.localToWorld(new Vec3(3.2, FlotsamEntity.AFLOAT, -1.5)));
                summon("minecraft:kelp", ship.localToWorld(new Vec3(4.5, FlotsamEntity.AFLOAT, 1.5)));
                summon("minecraft:potato", ship.localToWorld(new Vec3(-3.4, FlotsamEntity.AFLOAT, -2)));
                summon("minecraft:barrel", ship.localToWorld(new Vec3(-4.5, FlotsamEntity.AFLOAT, 2.5)));
                summon("adrift:scrap", ship.localToWorld(new Vec3(1.5, FlotsamEntity.AFLOAT, 4.5)));
            }
            case 1500 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(40);
            }
            case 1502 -> shot("14_flotsam_round_the_raft");
            case 1504 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 1600 -> log("flotsam afloat near the raft after 110 ticks of spawning (5 placed): "
                    + mc.level.getEntitiesOfClass(FlotsamEntity.class, player.getBoundingBox().inflate(64)).size());
            // The crafting picker: crafts from the inventory what fits 2x2, needs a crafting table near for more.
            case 1610 -> {
                command("clear @s");
                command("give @s adrift:driftwood 4");
                command("give @s adrift:scrap 1");
                command("give @s minecraft:kelp 2");
                command("give @s minecraft:oak_planks 12");
                command("recipe give @s minecraft:chest");
            }
            case 1625 -> mc.execute(CraftPickerScreen::open);
            case 1630 -> picker(mc, "hook", dev.adrift.registry.ModRegistry.HOOK_ITEM.get());
            case 1632 -> shot("15_crafting_picker");
            case 1635 -> {
                counts = counts(player);
                if (mc.screen instanceof CraftPickerScreen screen) screen.pressCraft(false);
            }
            case 1650 -> {
                log("after crafting the hook: " + counts + " -> " + counts(player));
                picker(mc, "crafting table", net.minecraft.world.item.Items.CRAFTING_TABLE);
                if (mc.screen instanceof CraftPickerScreen screen) screen.pressCraft(false);
            }
            case 1665 -> {
                log("after crafting a crafting table: " + counts(player));
                picker(mc, "chest, with no crafting table near", net.minecraft.world.item.Items.CHEST);
                if (mc.screen instanceof CraftPickerScreen screen) screen.forceCraft();
            }
            case 1680 -> {
                log("after asking for a chest with no table near: chests " + player.getInventory().countItem(net.minecraft.world.item.Items.CHEST));
                mc.setScreen(null);
                int slot = player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE));
                log("the crafted table is in slot " + slot);
                if (slot >= 0 && slot < 9) select(player, slot);
                else command("item replace entity @s hotbar.8 with minecraft:crafting_table");
            }
            case 1684 -> {
                if (!player.getMainHandItem().is(net.minecraft.world.item.Items.CRAFTING_TABLE)) select(player, 8);
            }
            case 1688 -> useAt(mc, player, ship, new Vec3(0, 1, 2));
            case 1700 -> {
                log("crafting table on the deck: " + ship.blockAt(new BlockPos(0, 1, 2)));
                command("give @s minecraft:oak_planks 4");
                mc.execute(CraftPickerScreen::open);
            }
            case 1710 -> picker(mc, "chest, by a crafting table", net.minecraft.world.item.Items.CHEST);
            case 1712 -> {
                if (mc.screen instanceof CraftPickerScreen screen) screen.pressCraft(false);
            }
            case 1725 -> {
                log("after crafting a chest by the table: " + counts(player));
                picker(mc, "sticks", net.minecraft.world.item.Items.STICK);
                if (mc.screen instanceof CraftPickerScreen screen) screen.pressCraft(true);
            }
            case 1740 -> {
                log("after shift-crafting sticks: " + counts(player));
                mc.setScreen(null);
            }
            case 1745 -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(player));
            case 1750 -> shot("16_inventory_with_the_picker_button");
            case 1755 -> mc.setScreen(null);
            // An island dead ahead of the drifting raft, with the current sped up: the raft flows on round it, never
            // stopping, and the player stays aboard.
            case 1910 -> command("adrifttest current 10");
            case 1912 -> mark = ship.position();
            case 1932 -> {
                heading = ship.position().subtract(mark).normalize();
                // Far enough ahead that the raft reaches it after the stall its building can cause (a couple of
                // seconds, with the whole pack), so a stall isn't taken for the raft stopping.
                Vec3 center = ship.position().add(heading.scale(40));
                island = new BlockPos(Mth.floor(center.x), 0, Mth.floor(center.z));
                command("adrifttest island " + island.getX() + " " + island.getZ() + " 8");
                mark = ship.position();
                slowest = Double.MAX_VALUE;
            }
            case 1972 -> mark = ship.position();
            case 2090 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(40);
            }
            case 2092 -> shot("10_sliding_round_an_island");
            case 2094 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 2252 -> {
                Vec3 from = ship.position().subtract(island.getX() + 0.5, 0, island.getZ() + 0.5);
                double along = from.x * heading.x + from.z * heading.z;
                double across = -from.x * heading.z + from.z * heading.x;
                log(String.format("round the island: the raft is now %.1f blocks past its middle and %.1f to the side; slowest second %.2f blocks; aboard %s",
                        along, across, slowest, ship.isAboard(player.position(), ship.position(), ship.getYRot())));
                command("adrifttest current 1");
            }
            // A real island of the world, if it has any (the flat test world has none).
            case 2260 -> command("locate structure adrift:island");
            case 2280 -> {
                log("nearest island: " + (located == null ? "none" : located[0] + ", " + located[1]));
                if (located != null) {
                    command("gamemode spectator");
                    command("tp @s " + (located[0] - 24) + " 82 " + (located[1] - 24) + " -45 35");
                }
            }
            case 2340 -> {
                if (located != null) shot("11_an_island");
            }
            case 2350 -> {
                report(mc, player, "done");
                mc.stop();
            }
            default -> {}
        }
        if (tick > 1972 && tick <= 2252 && tick % 20 == 12 && ship != null) {
            slowest = Math.min(slowest, ship.position().distanceTo(mark));
            mark = ship.position();
        }
        if (passing != null && tick > 1135 && tick < 1340 && ship != null) {
            if (ship.isAboard(new Vec3(passing.getX(), ship.getY() + 0.5, passing.getZ()), ship.position(), ship.getYRot())) insideTicks++;
            closest = Math.min(closest, Math.hypot(passing.getX() - player.getX(), passing.getZ() - player.getZ()));
        }
        if (tick > 0 && tick % 20 == 0 && tick < 2260 && ship != null) {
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

    /** Picks a recipe in the open crafting picker and logs what the picker says of it. */
    private static void picker(Minecraft mc, String what, net.minecraft.world.item.Item item) {
        if (mc.screen instanceof CraftPickerScreen screen) {
            boolean shown = screen.pick(item);
            log("crafting picker, " + what + ": shown " + shown + "; " + screen.describe());
        } else {
            log("crafting picker, " + what + ": the picker isn't open (screen " + mc.screen + ")");
        }
    }

    /** What the player holds of the things the picker test makes and uses. */
    private static String counts(LocalPlayer player) {
        var inventory = player.getInventory();
        return String.format("driftwood %d, scrap %d, kelp %d, hooks %d, planks %d, crafting tables %d, chests %d, sticks %d",
                inventory.countItem(dev.adrift.registry.ModRegistry.DRIFTWOOD.get()), inventory.countItem(dev.adrift.registry.ModRegistry.SCRAP.get()),
                inventory.countItem(net.minecraft.world.item.Items.KELP), inventory.countItem(dev.adrift.registry.ModRegistry.HOOK_ITEM.get()),
                inventory.countItem(net.minecraft.world.item.Items.OAK_PLANKS), inventory.countItem(net.minecraft.world.item.Items.CRAFTING_TABLE),
                inventory.countItem(net.minecraft.world.item.Items.CHEST), inventory.countItem(net.minecraft.world.item.Items.STICK));
    }

    /** Sets a piece of flotsam afloat at a point in the world. */
    private static void summon(String item, Vec3 at) {
        command(String.format(java.util.Locale.ROOT, "summon adrift:flotsam %.2f %.2f %.2f {Item:{id:\"%s\",count:1}}", at.x, at.y, at.z, item));
    }

    private static FlotsamEntity nearestFlotsam(Minecraft mc, LocalPlayer player, String item) {
        return mc.level.getEntitiesOfClass(FlotsamEntity.class, player.getBoundingBox().inflate(16)).stream()
                .filter(f -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(f.getItem().getItem()).toString().equals(item))
                .min(Comparator.comparingDouble(f -> f.distanceToSqr(player))).orElse(null);
    }

    private static boolean afloat(Minecraft mc, LocalPlayer player, String item) {
        return nearestFlotsam(mc, player, item) != null;
    }

    /** Looks at the nearest piece of flotsam of an item. */
    private static void lookAtFlotsam(Minecraft mc, LocalPlayer player, String item) {
        FlotsamEntity piece = nearestFlotsam(mc, player, item);
        if (piece == null) {
            log("no " + item + " afloat to look at");
            return;
        }
        player.lookAt(EntityAnchorArgument.Anchor.EYES, piece.position().add(0, 0.2, 0));
        log(String.format("looking at the %s %.2f blocks away", item, piece.distanceTo(player)));
    }

    /** Right-clicks whatever's under the crosshair (Minecraft finds it at the start of each tick), as a player would. */
    private static void clickCrosshair(Minecraft mc) {
        log("right-click with the crosshair on " + (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                ? hit.getEntity().getType().toShortString() + (hit.getEntity() instanceof FlotsamEntity piece ? " (" + piece.getItem() + ")" : "")
                : mc.hitResult == null ? "nothing" : mc.hitResult.getType()) + "; the raft's aim " + RaftInput.aim(mc, mc.player, false));
        KeyMapping.click(mc.options.keyUse.getKey());
    }

    /** How many items the player carries, all told. */
    private static int carried(LocalPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) count += player.getInventory().getItem(i).getCount();
        return count;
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
