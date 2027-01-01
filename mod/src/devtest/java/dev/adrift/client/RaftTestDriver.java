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
    private static int predPhase, phaseStart, firstSeen, firstBite, hitAt, stabAt, aimAt, stabs, blocksBefore;
    private static boolean eaten;
    private static float lastHealth, healthMark, lowest;
    private static double seenFrom, hitFrom;
    private static float stabbedHealth;
    private static FlotsamEntity aroundIsland;
    private static int[] lighthouse;
    private static int waited;
    private static boolean clockHeld;
    private static int[] lighthouseFound;
    private static java.util.List<int[]> clicks;
    private static int clickAt;
    private static boolean shotTaken;

    /** Logs the replies the test asks for in player chat ("story: ... done", from /say). */
    @SubscribeEvent
    public static void onPlayerChat(net.neoforged.neoforge.client.event.ClientChatReceivedEvent.Player event) {
        if (ENABLED && event.getMessage().getString().contains("story: ")) log("chat: " + event.getMessage().getString());
    }

    /** Catches /locate's answer: "The nearest adrift:island is at [x, ~, z] ...". */
    @SubscribeEvent
    public static void onSystemChat(net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System event) {
        if (!ENABLED) return;
        var match = java.util.regex.Pattern.compile("adrift:island is at \\[(-?\\d+), ~, (-?\\d+)\\]").matcher(event.getMessage().getString());
        if (match.find()) located = new int[] {Integer.parseInt(match.group(1)), Integer.parseInt(match.group(2))};
        var built = java.util.regex.Pattern.compile("lighthouse (\\d) at (-?\\d+), (-?\\d+), water (-?\\d+)").matcher(event.getMessage().getString());
        if (built.find()) lighthouse = new int[] {Integer.parseInt(built.group(2)), Integer.parseInt(built.group(3)), Integer.parseInt(built.group(4))};
        var answer = java.util.regex.Pattern.compile("answer \\d \\(\\w+\\):((?: -?\\d+,-?\\d+)+)").matcher(event.getMessage().getString());
        if (answer.find()) {
            clicks = new java.util.ArrayList<>();
            for (String pair : answer.group(1).trim().split(" ")) {
                String[] xz = pair.split(",");
                clicks.add(new int[] {Integer.parseInt(xz[0]), Integer.parseInt(xz[1])});
            }
        }
        var wreckAt = java.util.regex.Pattern.compile("^wreck at (-?\\d+), (-?\\d+), (-?\\d+)").matcher(event.getMessage().getString());
        if (wreckAt.find()) wreck = new BlockPos(Integer.parseInt(wreckAt.group(1)), Integer.parseInt(wreckAt.group(2)), Integer.parseInt(wreckAt.group(3)));
        var pocketAt = java.util.regex.Pattern.compile("a pocket at (-?\\d+) (-?\\d+) (-?\\d+)").matcher(event.getMessage().getString());
        if (pocketAt.find()) pocket = new BlockPos(Integer.parseInt(pocketAt.group(1)), Integer.parseInt(pocketAt.group(2)), Integer.parseInt(pocketAt.group(3)));
        var rise = java.util.regex.Pattern.compile("the Rise at (-?\\d+), (-?\\d+) \\(water (-?\\d+)\\)").matcher(event.getMessage().getString());
        if (rise.find()) {
            riseWater = Integer.parseInt(rise.group(3));
            riseSeenAt = tick;
        }
        var view = java.util.regex.Pattern.compile("^view \\d (-?[\\d.]+ -?[\\d.]+ -?[\\d.]+ facing -?[\\d.]+ -?[\\d.]+ -?[\\d.]+)").matcher(event.getMessage().getString());
        if (view.find()) puzzleView = view.group(1);
        var radio = java.util.regex.Pattern.compile("^radio: the Second Light on (\\d+), bearing (\\d+), about (\\d+) blocks").matcher(event.getMessage().getString());
        if (radio.find()) {
            radioFrequency = Integer.parseInt(radio.group(1));
            radioBearing = Integer.parseInt(radio.group(2));
            radioDistance = Integer.parseInt(radio.group(3));
        }
        var first = java.util.regex.Pattern.compile("^1\\. the First Light at (-?\\d+), (-?\\d+)").matcher(event.getMessage().getString());
        if (first.find()) firstLight = new int[] {Integer.parseInt(first.group(1)), Integer.parseInt(first.group(2))};
        var derelict = java.util.regex.Pattern.compile("derelict 3 at (-?\\d+), (-?\\d+)").matcher(event.getMessage().getString());
        if (derelict.find()) realDerelict = new int[] {Integer.parseInt(derelict.group(1)), Integer.parseInt(derelict.group(2))};
        var real = java.util.regex.Pattern.compile("the real Rise at (-?\\d+), (-?\\d+)").matcher(event.getMessage().getString());
        if (real.find()) realRise = new int[] {Integer.parseInt(real.group(1)), Integer.parseInt(real.group(2))};
        var sceneAt = java.util.regex.Pattern.compile("the epilogue: scene tick (-?\\d+)").matcher(event.getMessage().getString());
        if (sceneAt.find()) serverScene = Integer.parseInt(sceneAt.group(1));
        var resonator = java.util.regex.Pattern.compile("the Fault Resonator on the Rise at (-?\\d+) (-?\\d+) (-?\\d+)").matcher(event.getMessage().getString());
        if (resonator.find()) resonatorAt = new BlockPos(Integer.parseInt(resonator.group(1)), Integer.parseInt(resonator.group(2)), Integer.parseInt(resonator.group(3)));
        if (event.getMessage().getString().startsWith("ninth light: note ")) {
            ninthPlaces.clear();
            ninthWay.clear();
            for (String part : event.getMessage().getString().substring("ninth light: ".length()).split("; ")) {
                String[] words = part.split(" ");
                if (words[0].equals("way")) {
                    for (int i = 1; i < words.length; i++) {
                        String[] xz = words[i].split(",");
                        ninthWay.add(new int[] {Integer.parseInt(xz[0]), Integer.parseInt(xz[1])});
                    }
                } else ninthPlaces.put(words[0], new int[] {Integer.parseInt(words[1]), Integer.parseInt(words[2])});
            }
        }
        if (event.getMessage().getString().startsWith("eighth light: stair ")) {
            eighthPlaces.clear();
            eighthAsked.clear();
            for (String part : event.getMessage().getString().substring("eighth light: ".length()).split("; ")) {
                String[] words = part.split(" ");
                if (words[0].equals("stair")) eighthOut = net.minecraft.core.Direction.byName(words[1]);
                else if (words[0].equals("asked")) for (int i = 1; i < words.length; i++) eighthAsked.add(Integer.parseInt(words[i]));
                else eighthPlaces.put(words[0], new int[] {Integer.parseInt(words[1]), Integer.parseInt(words[2])});
            }
        }
        var seventhLit = java.util.regex.Pattern.compile("^seventh light: ladder (-?\\d+) (-?\\d+) (\\w+); locker (-?\\d+) (-?\\d+) (-?\\d+); room (-?\\d+) (-?\\d+); vanes ((?:-?\\d+,-?\\d+,\\d+,\\d+ ?)+)$").matcher(event.getMessage().getString());
        if (seventhLit.find()) {
            seventhPlaces = new int[] {Integer.parseInt(seventhLit.group(1)), Integer.parseInt(seventhLit.group(2)), Integer.parseInt(seventhLit.group(4)),
                    Integer.parseInt(seventhLit.group(5)), Integer.parseInt(seventhLit.group(6)), Integer.parseInt(seventhLit.group(7)), Integer.parseInt(seventhLit.group(8))};
            seventhOut = net.minecraft.core.Direction.byName(seventhLit.group(3));
            seventhVanes.clear();
            for (String vane : seventhLit.group(9).trim().split(" ")) {
                String[] parts = vane.split(",");
                seventhVanes.add(new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])});
            }
        }
        var sixthLit = java.util.regex.Pattern.compile("^sixth light: signs (-?\\d+),(-?\\d+) (-?\\d+),(-?\\d+) (-?\\d+),(-?\\d+); mouth (-?\\d+) (-?\\d+); cottage (-?\\d+) (-?\\d+); boats (-?\\d+) (-?\\d+); code (\\d{3}); garden (-?\\d+) (-?\\d+)$").matcher(event.getMessage().getString());
        if (sixthLit.find()) {
            sixthPlaces = new int[14];
            for (int i = 0; i < 12; i++) sixthPlaces[i] = Integer.parseInt(sixthLit.group(i + 1));
            sixthCode = sixthLit.group(13);
            sixthPlaces[12] = Integer.parseInt(sixthLit.group(14));
            sixthPlaces[13] = Integer.parseInt(sixthLit.group(15));
        }
        var fifthLit = java.util.regex.Pattern.compile("^fifth light: quarry (-?\\d+) (-?\\d+); magazine (-?\\d+) (-?\\d+) (-?\\d+); rubble (\\d+); key (-?\\d+) (-?\\d+)$").matcher(event.getMessage().getString());
        if (fifthLit.find()) {
            fifthPlaces = new int[8];
            for (int i = 0; i < 8; i++) fifthPlaces[i] = Integer.parseInt(fifthLit.group(i + 1));
        }
        var fourthLit = java.util.regex.Pattern.compile("^fourth light: hub (-?\\d+) (-?\\d+) (-?\\d+); blades ((?:-?\\d+,-?\\d+ ?)+); signal (-?\\d+) (-?\\d+); goodnight ([\\d ]+)$").matcher(event.getMessage().getString());
        if (fourthLit.find()) {
            fourthHub = new int[] {Integer.parseInt(fourthLit.group(1)), Integer.parseInt(fourthLit.group(2)), Integer.parseInt(fourthLit.group(3))};
            fourthBlades.clear();
            for (String blade : fourthLit.group(4).trim().split(" ")) {
                String[] parts = blade.split(",");
                fourthBlades.add(new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1])});
            }
            fourthSignal = new int[] {Integer.parseInt(fourthLit.group(5)), Integer.parseInt(fourthLit.group(6))};
            fourthGoodnight.clear();
            for (String flash : fourthLit.group(7).trim().split(" ")) fourthGoodnight.add(Integer.parseInt(flash));
        }
        var thirdLit = java.util.regex.Pattern.compile("^third light: shore (-?\\d+); buoy (-?\\d+) (-?\\d+); tern (-?\\d+) (-?\\d+); casks ((?:-?\\d+,-?\\d+ ?)+); rift (-?\\d+) (-?\\d+); levers ([\\d ]+)$").matcher(event.getMessage().getString());
        if (thirdLit.find()) {
            thirdPlaces = new int[] {Integer.parseInt(thirdLit.group(1)), Integer.parseInt(thirdLit.group(2)), Integer.parseInt(thirdLit.group(3)),
                    Integer.parseInt(thirdLit.group(4)), Integer.parseInt(thirdLit.group(5)), Integer.parseInt(thirdLit.group(7)), Integer.parseInt(thirdLit.group(8))};
            thirdCasks.clear();
            for (String cask : thirdLit.group(6).trim().split(" ")) {
                String[] parts = cask.split(",");
                thirdCasks.add(new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1])});
            }
            thirdLevers.clear();
            for (String up : thirdLit.group(9).trim().split(" ")) thirdLevers.add(Integer.parseInt(up));
        }
        var secondLit = java.util.regex.Pattern.compile("^second light: quay (-?\\d+); bells ((?:-?\\d+,-?\\d+,\\d+ ?)+); tune ([\\d ]+)$").matcher(event.getMessage().getString());
        if (secondLit.find()) {
            secondQuay = Integer.parseInt(secondLit.group(1));
            secondBells.clear();
            for (String bell : secondLit.group(2).trim().split(" ")) {
                String[] parts = bell.split(",");
                secondBells.add(new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])});
            }
            secondTune.clear();
            for (String metal : secondLit.group(3).trim().split(" ")) secondTune.add(Integer.parseInt(metal));
        }
        var firstLit = java.util.regex.Pattern.compile("^first light: boathouse (-?\\d+) (-?\\d+); locker (-?\\d+) (-?\\d+) (-?\\d+); fires (.*)").matcher(event.getMessage().getString());
        if (firstLit.find()) {
            firstPlaces = new int[] {Integer.parseInt(firstLit.group(1)), Integer.parseInt(firstLit.group(2)), Integer.parseInt(firstLit.group(3)), Integer.parseInt(firstLit.group(4)),
                    Integer.parseInt(firstLit.group(5))};
            firstFires.clear();
            for (String fire : firstLit.group(6).trim().split(" ")) {
                String[] parts = fire.split(",");
                firstFires.add(new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1])});
            }
        }
        var brazier = java.util.regex.Pattern.compile("^brazier (\\S+) .*: at (-?\\d+) (-?\\d+) (-?\\d+)").matcher(event.getMessage().getString());
        if (brazier.find()) braziersSeen.add(new String[] {brazier.group(1), brazier.group(2), brazier.group(3), brazier.group(4)});
        var journeyed = java.util.regex.Pattern.compile("^Journey to .* \\(it stands at (-?\\d+), (-?\\d+)\\)").matcher(event.getMessage().getString());
        if (journeyed.find()) journeyTarget = new int[] {Integer.parseInt(journeyed.group(1)), Integer.parseInt(journeyed.group(2))};
        var located = java.util.regex.Pattern.compile("adrift:lighthouse is at \\[(-?\\d+), ~, (-?\\d+)\\]").matcher(event.getMessage().getString());
        if (located.find()) lighthouseFound = new int[] {Integer.parseInt(located.group(1)), Integer.parseInt(located.group(2))};
        if (event.getMessage().getString().contains("burns again") || event.getMessage().getString().contains("lock clicks open")
                || event.getMessage().getString().startsWith("item at ")
                || event.getMessage().getString().contains("story: ")
                || event.getMessage().getString().startsWith("1. the First Light")
                || event.getMessage().getString().contains("lights burn") || event.getMessage().getString().startsWith("wreck at ")
                || event.getMessage().getString().startsWith("radio: ") || event.getMessage().getString().startsWith("radar: ")
                || event.getMessage().getString().startsWith("puzzle ") || event.getMessage().getString().startsWith("storm: ")
                || event.getMessage().getString().startsWith("Journey to ") || event.getMessage().getString().startsWith("lamp ")
                || event.getMessage().getString().startsWith("braziers: ") || event.getMessage().getString().startsWith("brazier ")
                || event.getMessage().getString().startsWith("first light: ") || event.getMessage().getString().startsWith("stacked: ")
                || event.getMessage().getString().startsWith("second light: ") || event.getMessage().getString().startsWith("third light: ")
                || event.getMessage().getString().startsWith("fourth light: ") || event.getMessage().getString().startsWith("fifth light: ")
                || event.getMessage().getString().startsWith("sixth light: ") || event.getMessage().getString().startsWith("seventh light: ")
                || event.getMessage().getString().startsWith("eighth light: ") || event.getMessage().getString().startsWith("ninth light: ")
                || event.getMessage().getString().startsWith("Found no open sea") || event.getMessage().getString().startsWith("The raft isn't")
                || event.getMessage().getString().startsWith("The raft is anchored") || event.getMessage().getString().startsWith("The raft was lost")
                || event.getMessage().getString().startsWith("no wreck") || event.getMessage().getString().startsWith("drowned tower at ")
                || event.getMessage().getString().startsWith("the drowned tower's") || event.getMessage().getString().startsWith("warding: ")
                || event.getMessage().getString().startsWith("bites:") || event.getMessage().getString().startsWith("bitten through:")
                || event.getMessage().getString().startsWith("placing oak planks") || event.getMessage().getString().startsWith("journal: ")
                || event.getMessage().getString().startsWith("the lower lab") || event.getMessage().getString().startsWith("the Rise at")
                || event.getMessage().getString().startsWith("said: ") || event.getMessage().getString().startsWith("the Fault Resonator")
                || event.getMessage().getString().startsWith("the resonator fired") || event.getMessage().getString().startsWith("the ending:")
                || event.getMessage().getString().contains("adrift:rise") || event.getMessage().getString().startsWith("the real Rise")
                || event.getMessage().getString().startsWith("the world's Rise") || event.getMessage().getString().startsWith("Showing the epilogue")
                || event.getMessage().getString().startsWith("lights: ") || event.getMessage().getString().contains("derelict")
                || event.getMessage().getString().startsWith("the signal fires") || event.getMessage().getString().startsWith("back aboard")
                || event.getMessage().getString().startsWith("<Maren Tal>") || event.getMessage().getString().startsWith("It's untuned")
                || event.getMessage().getString().startsWith("The resonator takes") || event.getMessage().getString().startsWith("The Fault Resonator is charged")) {
            log("chat: " + event.getMessage().getString());
        }
        if (event.getMessage().getString().contains("was eaten by")) {
            eaten = true;
            log("chat: " + event.getMessage().getString());
        }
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
        // The test's clock stands still while it waits for something the server builds a chunk a tick (the lighthouse's
        // island), so what comes later at set times doesn't start early.
        if (!clockHeld) tick++;
        clockHeld = false;
        // ADRIFT_TEST_ENDING=1: straight to the ending, skipping the rest (for working on it; the full run checks it too).
        if (tick == 40 && System.getenv("ADRIFT_TEST_ENDING") != null) {
            command("adrifttest flotsam off");
            tick = 6250;
        }
        // ADRIFT_TEST_PUZZLES=1: the later lights' puzzles instead of the rest: each built on its island, checked (a wrong
        // answer first, then the right one: /adrifttest puzzle), and seen.
        if (tick == 40 && System.getenv("ADRIFT_TEST_PUZZLES") != null) {
            command("adrifttest flotsam off");
            command("gamemode spectator");
            puzzleN = 3;
            puzzleStage = 0;
        }
        if (puzzleN >= 0) {
            puzzleStep(mc, player);
            return;
        }
        // ADRIFT_TEST_NINTH=1: the Ninth Light built, her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_NINTH") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            ninthAt = tick;
        }
        if (ninthAt >= 0) {
            ninthLight(mc, player, ninthTicks++);
            return;
        }
        // ADRIFT_TEST_EIGHTH=1: the Eighth Light built, her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_EIGHTH") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            eighthAt = tick;
        }
        if (eighthAt >= 0) {
            eighthLight(mc, player, eighthTicks++);
            return;
        }
        // ADRIFT_TEST_SEVENTH=1: the Seventh Light built, her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_SEVENTH") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            seventhAt = tick;
        }
        if (seventhAt >= 0) {
            seventhLight(mc, player, seventhTicks++);
            return;
        }
        // ADRIFT_TEST_SIXTH=1: the Sixth Light built, her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_SIXTH") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            sixthAt = tick;
        }
        if (sixthAt >= 0) {
            sixthLight(mc, player, sixthTicks++);
            return;
        }
        // ADRIFT_TEST_FIFTH=1: the Fifth Light built, her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_FIFTH") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            fifthAt = tick;
        }
        if (fifthAt >= 0) {
            fifthLight(mc, player, fifthTicks++);
            return;
        }
        // ADRIFT_TEST_FOURTH=1: the Fourth Light built, her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_FOURTH") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            fourthAt = tick;
        }
        if (fourthAt >= 0) {
            fourthLight(mc, player, fourthTicks++);
            return;
        }
        // ADRIFT_TEST_THIRD=1: the Third Light built, her fog and her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_THIRD") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            thirdAt = tick;
        }
        if (thirdAt >= 0) {
            thirdLight(mc, player, thirdTicks++);
            return;
        }
        // ADRIFT_TEST_SECOND=1: the Second Light built, her chain played through, and her island photographed.
        if (tick == 40 && System.getenv("ADRIFT_TEST_SECOND") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            secondAt = tick;
        }
        if (secondAt >= 0) {
            // Its own count of ticks: it holds the test's clock while it goes.
            secondLight(mc, player, secondTicks++);
            return;
        }
        // ADRIFT_TEST_FIRSTLIGHT=1: the First Light built and photographed from about her island, for working on her looks.
        if (tick == 40 && System.getenv("ADRIFT_TEST_FIRSTLIGHT") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            command("gamemode spectator");
            firstAt = tick;
        }
        if (firstAt >= 0) {
            firstLightViews(mc, player, tick - firstAt);
            return;
        }
        // ADRIFT_TEST_JOURNEY=1 (in the ocean world): the journey commands, to each of several stages.
        if (tick == 40 && System.getenv("ADRIFT_TEST_JOURNEY") != null) {
            command("adrifttest flotsam off");
            command("adrifttest predator off");
            KeyMapping.releaseAll();
            journeyAt = tick;
        }
        if (journeyAt >= 0) {
            journeyStep(mc, player);
            return;
        }
        // ADRIFT_TEST_STORMS=1 (with --pack, for Storms): storms at sea instead of the rest.
        if (tick == 40 && System.getenv("ADRIFT_TEST_STORMS") != null) {
            command("adrifttest flotsam off");
            stormAt = tick;
        }
        if (stormAt >= 0) {
            stormStep(mc, player, tick - stormAt);
            return;
        }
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
                command("adrifttest predator off");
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
            case 13 -> {
                // A look at the predator's model, out of the water in front of the camera (on Easy: Peaceful sends it
                // away), with a salmon in the water beside it.
                command("difficulty easy");
                Vec3 at = player.getEyePosition().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(6));
                command(String.format(java.util.Locale.ROOT, "summon adrift:scarback %.2f %.2f %.2f", at.x, at.y + 0.6, at.z));
                command(String.format(java.util.Locale.ROOT, "summon minecraft:salmon %.2f %.2f %.2f", at.x, ship.getY() + 0.2, at.z));
                player.setXRot(0);
                mc.options.hideGui = true;
            }
            case 18 -> shot("0b_the_scarback_model");
            case 19 -> command("kill @e[type=adrift:scarback]");
            case 21 -> {
                // And in the water, two blocks under the surface, seen from the deck.
                Vec3 at = player.getEyePosition().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(6));
                command(String.format(java.util.Locale.ROOT, "summon adrift:scarback %.2f %.2f %.2f", at.x, ship.getY() - 2, at.z));
                player.setXRot(35);
            }
            case 26 -> shot("0c_the_scarback_in_the_water");
            case 27 -> {
                mc.options.hideGui = false;
                command("difficulty peaceful");
                command("kill @e[type=adrift:scarback]");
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
                mark = ship.position();
            }
            // With no sail, the helm does nothing: the raft only drifts (John's call). Then a sail, and it sails.
            case 220 -> {
                log(String.format("helm held forward 30 ticks with no sail: moved %.2f blocks (the current alone moves 0.90)", ship.position().distanceTo(mark)));
                BlockPos sail = ship.origin().offset(1, 1, -1);
                String[] parts = {"bottom", "middle", "top"};
                for (int up = 0; up < 3; up++) {
                    command("execute in adrift:hold run setblock " + sail.getX() + " " + (sail.getY() + up) + " " + sail.getZ() + " adrift:sail[facing=north,part="
                            + parts[up] + ",set=full]");
                }
            }
            case 230 -> mark = ship.position();
            case 266 -> log(String.format("with a sail set full (%d on the raft, no engine), held forward 36 ticks: moved %.2f blocks (sailing at the current's speed)",
                    ship.sails(), ship.position().distanceTo(mark)));
            case 270 -> {
                yawMark = ship.getYRot();
                hold(mc.options.keyRight, true);
            }
            case 309 -> log(String.format(java.util.Locale.ROOT, "steering right 39 ticks with the sail set: the raft turned %.1f degrees", ship.getYRot() - yawMark));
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
                // The sail down again, so the steps after see the deck they always have.
                BlockPos sail = ship.origin().offset(1, 1, -1);
                command("execute in adrift:hold run setblock " + sail.getX() + " " + sail.getY() + " " + sail.getZ() + " air");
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
            // Halfway, the cracks on it, as on a block in the world (John's report: no sign it was breaking).
            case 445 -> {
                log("breaking the chest: " + Math.round(RaftInput.breakingProgress() * 100) + "% through");
                shot("5b_cracks_on_the_chest");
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
            case 1430 -> {
                shot("13b_the_hook_out_first_person");
                // Where the line's hand end is (as the hook's renderer works it out), against the camera.
                var camera = mc.gameRenderer.getMainCamera();
                float fov = mc.options.fov().get().intValue();
                Vec3 hand = camera.getNearPlane(fov).getPointOnPlane(0.525F, -0.1F).scale(960.0 / fov);
                log(String.format(java.util.Locale.ROOT, "first person with the hook out: camera %s, eye %s, line's end %s from the eye; "
                                + "camera pitch %.1f yaw %.1f, player pitch %.1f yaw %.1f, fov %.0f, window %dx%d",
                        camera.position(), player.getEyePosition(1), hand, camera.xRot(), camera.yRot(), player.getXRot(), player.getYRot(), fov,
                        mc.getWindow().getWidth(), mc.getWindow().getHeight()));
            }
            case 1433 -> {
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
            // The predator: hunts a swimmer (never right away), leaves one who climbs out, eats one who stays in, is
            // driven off by a hit, and chews through an edge plank of the raft.
            case 1760 -> {
                // Off the helm, if a click on the grave beside it took the helm instead (it can, aiming past it).
                if (player.isPassenger()) command("ride @s dismount");
                command("difficulty easy");
                command("adrifttest predator on");
                command("adrifttest predator swim 80");
                command("effect give @s minecraft:instant_health 1 5");
            }
            case 1762 -> swimFrom(mc, player, ship, 1);
            case 1800 -> log("38 ticks into the swim: predators near " + scarbacks(mc, player).size());
            // An island dead ahead of the drifting raft, with the current sped up: the raft flows on round it, never
            // stopping, and the player stays aboard.
            case 5810 -> command("adrifttest current 10");
            case 5812 -> mark = ship.position();
            case 5832 -> {
                heading = ship.position().subtract(mark).normalize();
                // Far enough ahead that the raft reaches it after the stall its building can cause (a couple of
                // seconds, with the whole pack), so a stall isn't taken for the raft stopping.
                Vec3 center = ship.position().add(heading.scale(40));
                island = new BlockPos(Mth.floor(center.x), 0, Mth.floor(center.z));
                command("adrifttest island " + island.getX() + " " + island.getZ() + " 8");
                mark = ship.position();
                slowest = Double.MAX_VALUE;
                // A barrel afloat just upstream of the island, on its line (a barrel: the raft's net would catch anything
                // else as the raft passes it): it should flow on round the island, not stick.
                Vec3 upstream = center.subtract(heading.scale(13));
                summon("minecraft:barrel", new Vec3(upstream.x, ship.getY() + FlotsamEntity.AFLOAT, upstream.z));
            }
            case 5837 -> {
                Vec3 upstream = new Vec3(island.getX() + 0.5, ship.getY(), island.getZ() + 0.5).subtract(heading.scale(13));
                aroundIsland = mc.level.getEntitiesOfClass(FlotsamEntity.class, player.getBoundingBox().inflate(64), FlotsamEntity::isBarrel).stream()
                        .min(Comparator.comparingDouble(f -> f.position().distanceToSqr(upstream.x, f.getY(), upstream.z))).orElse(null);
            }
            case 5872 -> mark = ship.position();
            case 5996 -> {
                // What's on the island to find, while the raft's beside it (its far side leaves this game's loaded chunks later).
                int crates = 0, melons = 0, bushes = 0;
                java.util.List<String> ores = new java.util.ArrayList<>();
                int sea = Mth.floor(ship.getY()) + 2;
                while (sea > Mth.floor(ship.getY()) - 6 && !mc.level.getFluidState(BlockPos.containing(ship.getX(), sea, ship.getZ())).is(net.minecraft.tags.FluidTags.WATER)) sea--;
                for (BlockPos at : BlockPos.betweenClosed(island.offset(-24, Mth.floor(ship.getY()) - 30, -24), island.offset(24, Mth.floor(ship.getY()) - 3, 24))) {
                    if (!mc.level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.IRON_ORE)) continue;
                    boolean wet = false;
                    for (var side : net.minecraft.core.Direction.values()) wet |= mc.level.getFluidState(at.relative(side)).is(net.minecraft.tags.FluidTags.WATER);
                    ores.add((sea - at.getY()) + " down" + (wet ? "" : " (inside)"));
                }
                log("iron ore off the island's coast: " + ores.size() + " (" + String.join(", ", ores) + ")");
                for (BlockPos at : BlockPos.betweenClosed(island.offset(-16, Mth.floor(ship.getY()) - 2, -16), island.offset(16, Mth.floor(ship.getY()) + 8, 16))) {
                    var state = mc.level.getBlockState(at);
                    // A barrel, or (with the pack's Lootr, which gives each player their own loot) Lootr's barrel.
                    if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().contains("barrel")) crates++;
                    if (state.is(net.minecraft.world.level.block.Blocks.MELON)) melons++;
                    if (state.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)) bushes++;
                }
                log("on the island: crates " + crates + ", melons " + melons + ", sweet berry bushes " + bushes);
            }
            case 5980 -> {
                // A calm sea (John's call): nothing in the water but the eel, no hostile mob anywhere near.
                java.util.Map<String, Integer> mobs = new java.util.TreeMap<>();
                for (var mob : mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(96))) {
                    if (dev.adrift.world.Calm.refused(mob.getType())) {
                        mobs.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath(), 1, Integer::sum);
                    }
                }
                log("hostile or water mobs within 96 blocks, the eel aside: " + mobs.values().stream().mapToInt(Integer::intValue).sum() + " " + mobs);
            }
            case 5990 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                player.setXRot(40);
            }
            case 5992 -> shot("10_sliding_round_an_island");
            case 5994 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 6152 -> {
                Vec3 from = ship.position().subtract(island.getX() + 0.5, 0, island.getZ() + 0.5);
                double along = from.x * heading.x + from.z * heading.z;
                double across = -from.x * heading.z + from.z * heading.x;
                log(String.format("round the island: the raft is now %.1f blocks past its middle and %.1f to the side; slowest second %.2f blocks; aboard %s",
                        along, across, slowest, ship.isAboard(player.position(), ship.position(), ship.getYRot())));
                if (aroundIsland != null) {
                    // Round the island, or washed away from a notch of its shore: either, but not stuck on the beach.
                    Vec3 off = aroundIsland.position().subtract(island.getX() + 0.5, 0, island.getZ() + 0.5);
                    log(aroundIsland.isRemoved() ? "the barrel set afloat before the island: washed away"
                            : String.format("the barrel set afloat before the island: now %.1f blocks past its middle and %.1f to the side, moving %.3f a tick",
                            off.x * heading.x + off.z * heading.z, -off.x * heading.z + off.z * heading.x, aroundIsland.getDeltaMovement().length()));
                }

                command("adrifttest current 1");
            }
            // A real island of the world, if it has any (the flat test world has none).
            // (Only in the ocean world: in the flat one, a search that finds nothing stalls the server half a minute.)
            case 6160 -> {
                if ("normal".equals(System.getenv("ADRIFT_TEST_WORLD"))) command("locate structure adrift:island");
            }
            case 6180 -> {
                log("nearest island: " + (located == null ? "none" : located[0] + ", " + located[1]));
                if (located != null) {
                    command("gamemode spectator");
                    command("tp @s " + (located[0] - 24) + " 82 " + (located[1] - 24) + " -45 35");
                }
            }
            case 6240 -> {
                if (located != null) shot("11_an_island");
            }
            default -> {}
        }
        if (tick >= 6250) ending(mc, player);
        if (tick > 5872 && tick <= 6152 && tick % 20 == 12 && ship != null) {
            slowest = Math.min(slowest, ship.position().distanceTo(mark));
            mark = ship.position();
        }
        // The lighthouse's island is big and far enough off that the raft can be out of this game's sight from it: its
        // steps don't need the raft (and bring the player back aboard by a command).
        if (predPhase > 0 && (ship != null || predPhase == 12)) predatorStep(mc, player, ship);
        if (aroundIsland != null && island != null && tick > 5837 && tick <= 6152 && tick % 20 == 0) {
            Vec3 off = aroundIsland.position().subtract(island.getX() + 0.5, 0, island.getZ() + 0.5);
            log(String.format("the barrel by the island: %.1f past its middle, %.1f to the side, moving %.3f a tick, afloat %s", off.x * heading.x + off.z * heading.z,
                    -off.x * heading.z + off.z * heading.x, aroundIsland.getDeltaMovement().length(), !aroundIsland.isRemoved()));
        }
        if (passing != null && tick > 1135 && tick < 1340 && ship != null) {
            if (ship.isOver(new Vec3(passing.getX(), ship.getY() + 0.5, passing.getZ()), ship.position(), ship.getYRot())) insideTicks++;
            closest = Math.min(closest, Math.hypot(passing.getX() - player.getX(), passing.getZ() - player.getZ()));
        }
        if (tick > 0 && tick % 20 == 0 && tick < 6160 && ship != null) {
            Vec3 local = ship.worldToLocal(player.position());
            boolean aboard = ship.isAboard(player.position(), ship.position(), ship.getYRot());
            // In the sea on purpose: swimming, respawning after being eaten, or just out by the server's teleport.
            boolean swimming = predPhase == 1 || predPhase == 3 || predPhase == 5 || predPhase == 4 && tick - phaseStart < 80
                    || predPhase > 0 && tick - phaseStart < 6 || predPhase == 12
                    || predPhase == 13 && (tick - phaseStart > 396 && tick - phaseStart < 620 || tick - phaseStart >= 910);
            log(String.format("t=%d raft %.1f %.1f %.1f yaw %.1f, %d blocks | player on it at %.2f %.2f %.2f, aboard %s, onGround %s, inWater %s",
                    tick, ship.getX(), ship.getY(), ship.getZ(), ship.getYRot(), ship.grid().size(), local.x, local.y, local.z,
                    aboard || !swimming ? String.valueOf(aboard) : "no (swimming on purpose)", player.onGround(), player.isInWater()));
        }
    }

    private static RaftEntity raft(Minecraft mc, LocalPlayer player) {
        return mc.level.getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(96)).stream()
                .min(Comparator.comparingDouble(r -> r.distanceToSqr(player))).orElse(null);
    }

    /** The epilogue's camera, frame by frame: when (nanoseconds) and where, and how far from where its path says. */
    private static final java.util.List<double[]> cameraFrames = new java.util.ArrayList<>();
    private static double cameraOff, cameraOffAt;
    private static int framesOff;

    /** Each frame of the epilogue (the first showing): where the camera was drawn from, to see it glides. */
    @SubscribeEvent
    public static void onFrame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) {
        if (!ENABLED || replayAt >= 0) return;
        Minecraft mc = Minecraft.getInstance();
        double[] frame = EpilogueClient.lastFrame();
        if (frame == null || mc.level == null || mc.level.dimension() != dev.adrift.story.Epilogue.LEVEL || frame[4] < 30 || frame[4] > dev.adrift.story.Epilogue.END - 30) return;
        // Where the frame was drawn from, against where the path put the camera's eye.
        var drawn = mc.gameRenderer.getMainCamera().position();
        double off = Math.sqrt((drawn.x - frame[1]) * (drawn.x - frame[1]) + (drawn.y - frame[2]) * (drawn.y - frame[2]) + (drawn.z - frame[3]) * (drawn.z - frame[3]));
        if (off > 0.05) framesOff++;
        if (off > cameraOff) {
            cameraOff = off;
            cameraOffAt = frame[4];
        }
        if (cameraFrames.isEmpty() || cameraFrames.getLast()[0] != frame[0]) cameraFrames.add(frame);
    }

    /** How the epilogue's camera moved: frames, stalls (a frame where it didn't move though it was gliding), jumps (a
     * frame whose speed was more than twice or less than half the last's), and its fastest. */
    private static String cameraReport() {
        int stalls = 0, jumps = 0;
        double fastest = 0, last = -1;
        for (int i = 1; i < cameraFrames.size(); i++) {
            double[] a = cameraFrames.get(i - 1), b = cameraFrames.get(i);
            double seconds = (b[0] - a[0]) / 1e9, moved = Math.sqrt((b[1] - a[1]) * (b[1] - a[1]) + (b[2] - a[2]) * (b[2] - a[2]) + (b[3] - a[3]) * (b[3] - a[3]));
            if (seconds <= 0) continue;
            double speed = moved / seconds;
            fastest = Math.max(fastest, speed);
            if (last > 0.5 && speed < 0.01) stalls++;
            else if (last > 0.5 && (speed > last * 2 || speed < last / 2)) jumps++;
            last = speed;
        }
        return String.format("the epilogue's camera: %d frames, %d stalls, %d jumps in speed, fastest %.1f blocks a second, drawn at most %.3f blocks from its path (%.0f ticks in), %d frames more than 0.05 off it",
                cameraFrames.size(), stalls, jumps, fastest, cameraOff, cameraOffAt, framesOff);
    }

    private static int endingAt = -1, endedAt = -1;
    private static boolean wasRunning;
    private static java.util.Set<Integer> endingShots = new java.util.HashSet<>();

    /**
     * The ending (John's calls): the Rise built off the raft's course with the survivors' camp, Maren talked to, the Fault
     * Resonator set down there, tuned with the observatory's data, fed and fired; then the epilogue watched through, its
     * shots taken, and everyone back where they stood with the story's last advancement and its journal entry.
     */
    private static void ending(Minecraft mc, LocalPlayer player) {
        int t = tick - 6250;
        if (t == 0) {
            // (No /locate for the Rise: it lies past its reach, and a search that finds nothing across a world this
            // travelled stalls the server half a minute. The world's own Rise is flown to instead, below.)
            command("gamemode spectator");
            Vec3 at = mc.player.position();
            riseAt = new int[] {(int) at.x + 160, (int) at.z + 40};
            command("adrifttest rise " + riseAt[0] + " " + riseAt[1]);
        }
        if (riseSeenAt >= 0 && tick == riseSeenAt + 5) command("tp @s " + (riseAt[0] - 12) + " " + (riseWater + 16) + " " + (riseAt[1] + 26) + " 205 32");
        if (riseSeenAt >= 0 && tick == riseSeenAt + 60) {
            mc.gui.getChat().clearMessages(false);
            shot("30_the_rise");
        }
        // Once the Rise is built (a chunk a tick, its report coming when it's done).
        if (riseSeenAt >= 0 && tick == riseSeenAt + 62) {
            command("adrifttest rise talk maren");
            command("adrifttest rise talk teodor");
        }
        if (riseSeenAt >= 0 && tick == riseSeenAt + 64) command("adrifttest rise resonator");
        if (riseSeenAt >= 0 && tick == riseSeenAt + 66) command("adrifttest rise talk maren");
        // Fired only once the client sees it charged (the server, busy building the island, may run behind).
        if (resonatorAt != null && chargedAt < 0 && riseSeenAt >= 0 && tick > riseSeenAt + 66) {
            var state = mc.level.getBlockState(resonatorAt);
            if (state.getBlock() instanceof dev.adrift.story.FaultResonatorBlock && state.getValue(dev.adrift.story.FaultResonatorBlock.CHARGED)) {
                chargedAt = tick;
                log("the resonator charged, " + (tick - riseSeenAt - 64) + " ticks after it was fed");
                mc.gui.getChat().clearMessages(false);
                command("tp @s " + (resonatorAt.getX() + 3.5) + " " + (resonatorAt.getY() + 1.5) + " " + (resonatorAt.getZ() + 3.5) + " 135 25");
            }
        }
        if (chargedAt >= 0 && tick == chargedAt + 30) shot("31_the_resonator_charged");
        if (chargedAt >= 0 && tick == chargedAt + 32) command("adrifttest rise fire");
        if (chargedAt >= 0 && tick == chargedAt + 60) shot("32_the_quake");
        // The epilogue, watched from here: in its own dimension, its shots taken at times from the scene's start.
        boolean inEpilogue = mc.level.dimension() == dev.adrift.story.Epilogue.LEVEL;
        if (inEpilogue) {
            if (!wasRunning) {
                wasRunning = true;
                sceneSeenAt = tick;
                log("the epilogue's scene: the client moved into it, " + (tick - chargedAt - 32) + " ticks after the resonator was fired; the screen " + screenName(mc));
            }
            // Timed by the server's scene (this game's ticks fall behind when drawing the big scene is slow).
            if ((tick - sceneSeenAt) % 8 == 0) command("adrifttest epilogue");
            int s = serverScene;
            int[] shots = {40, 330, 630, 920, 1240, 1450};
            String[] names = {"33_on_the_rise", "34_the_sea_going_down", "35_the_land_back", "36_the_valley_greening", "37_villages_by_the_river", "38_the_title"};
            for (int i = 0; i < shots.length; i++) {
                if (s >= shots[i] && s < shots[i] + (i == 0 ? 280 : 120) && endingShots.add(i)) {
                    var camera = mc.gameRenderer.getMainCamera().position();
                    log("the epilogue, " + s + " ticks into the server's scene: the camera at " + String.format("%.1f %.1f %.1f", camera.x, camera.y, camera.z)
                            + ", looking through " + (mc.getCameraEntity() == null ? "nothing" : mc.getCameraEntity().getType().toShortString())
                            + ", the screen " + screenName(mc) + ", the HUD hidden " + mc.options.hideGui);
                    shot(names[i]);
                }
            }
        } else if (wasRunning && endedAt < 0 && replayAt < 0) {
            endedAt = tick;
            log(cameraReport());
            command("adrifttest ending");
            command("adrifttest journal");
        }
        if (endedAt >= 0 && tick == endedAt + 30) {
            log("after the epilogue: the screen " + screenName(mc) + ", the HUD hidden " + mc.options.hideGui + ", in " + mc.level.dimension().identifier());
            // The camp answering the road: its signal fires put out, all nine lit, and someone near (Maren: "We saw the
            // beams cross from here").
            command("adrifttest rise douse");
            command("adrifttest lights all");
        }
        if (endedAt >= 0 && tick == endedAt + 100) {
            command("adrifttest rise fires");
            command("adrifttest lights restore");
        }
        // One of the fleet's lost boats, built beside the Rise: her hull, her log (which says the way to the Rise).
        if (endedAt >= 0 && tick == endedAt + 110) command("adrifttest derelict 2 " + (riseAt[0] + 70) + " " + riseAt[1]);
        if (endedAt >= 0 && tick == endedAt + 116) command("tp @s " + (riseAt[0] + 58) + " " + (riseWater + 7) + " " + (riseAt[1] + 10) + " 230 30");
        if (endedAt >= 0 && tick == endedAt + 170) {
            mc.gui.getChat().clearMessages(false);
            shot("41_a_lost_boat");
        }
        // Then out to the world's own Rise, past the Ninth, to see it generated with its camp and survivors.
        if (endedAt >= 0 && tick == endedAt + 176) command("adrifttest rise real");
        if (realRise != null && realAt < 0) {
            realAt = tick;
            command("tp @s " + (realRise[0] - 14) + " 92 " + (realRise[1] + 30) + " 205 38");
        }
        if (realAt >= 0 && tick == realAt + 400) command("adrifttest rise look");
        if (realAt >= 0 && tick == realAt + 420) {
            mc.gui.getChat().clearMessages(false);
            shot("39_the_worlds_rise");
        }
        // And the world's own lost boat nearest the Rise (in the ocean world; the flat one has none).
        if (realAt >= 0 && tick == realAt + 430) command("adrifttest derelict where");
        if (realDerelict != null && derelictAt < 0) {
            derelictAt = tick;
            command("tp @s " + (realDerelict[0] - 12) + " 72 " + (realDerelict[1] + 12) + " 225 30");
        }
        if (derelictAt >= 0 && tick == derelictAt + 300) command("adrifttest derelict look 3");
        if (derelictAt >= 0 && tick == derelictAt + 320) {
            mc.gui.getChat().clearMessages(false);
            shot("42_the_worlds_lost_boat");
        }
        // And the world's own First Light, on its island as the world made it (trees and all): seen from off its shore.
        if (derelictAt >= 0 && tick == derelictAt + 330) {
            command("adrift lights");
            // The radar's islands checked against the world's own (only the ocean world has them); and three of the world's
            // own later lights' puzzles as its generation placed them (the strongbox on the seabed, the signs, the frames).
            if ("normal".equals(System.getenv("ADRIFT_TEST_WORLD"))) {
                command("adrifttest radar");
                for (int n : new int[] {4, 5}) command("adrifttest puzzle " + n);
            }
        }
        if (firstLight != null && islandSeenAt < 0 && derelictAt >= 0 && tick > derelictAt + 330) {
            islandSeenAt = tick;
            command("tp @s " + (firstLight[0] - 52) + " 118 " + (firstLight[1] + 52) + " 225 38");
        }
        if (islandSeenAt >= 0 && tick == islandSeenAt + 400) {
            mc.gui.getChat().clearMessages(false);
            shot("43_the_first_lights_island");
        }
        // And the world's own Eighth's tithe, its frames hung by the world's generation: seen from in its hut (a hut's
        // frames, entities, are found only once someone's near).
        if (islandSeenAt >= 0 && tick == islandSeenAt + 405 && "normal".equals(System.getenv("ADRIFT_TEST_WORLD"))) {
            puzzleView = null;
            command("adrifttest puzzle 7 view");
        }
        if (islandSeenAt >= 0 && tick == islandSeenAt + 425 && puzzleView != null) command("tp @s " + puzzleView);
        if (islandSeenAt >= 0 && tick == islandSeenAt + 545 && puzzleView != null) command("adrifttest puzzle 7");
        // And /adrift epilogue (operators): the cutscene shown again as a replay, wherever the player is.
        if (islandSeenAt >= 0 && tick == islandSeenAt + 570) {
            replayAt = tick;
            command("adrift epilogue");
        }
        if (replayAt >= 0 && replaySeen < 0 && inEpilogue) {
            replaySeen = tick;
            log("/adrift epilogue: in the epilogue's scene again, " + (tick - replayAt) + " ticks after the command; the screen " + screenName(mc));
        }
        if (replaySeen >= 0 && tick == replaySeen + 200) shot("40_the_epilogue_again");
        if (replaySeen >= 0 && replayBack < 0 && !inEpilogue) {
            replayBack = tick;
            command("adrifttest ending");
        }
        if (replayBack >= 0 && tick == replayBack + 30) {
            log("after /adrift epilogue: back in " + mc.level.dimension().identifier() + ", the screen " + screenName(mc) + ", the HUD hidden " + mc.options.hideGui);
            report(mc, player, "done");
            mc.stop();
        }
        if (replayAt >= 0 && tick > replayAt + 3600 && replayBack < 0) {
            log("/adrift epilogue: never came back (seen " + (replaySeen >= 0) + ")");
            report(mc, player, "done");
            mc.stop();
        }
        if (t > 3200 && endedAt < 0) {
            log("the epilogue never ended (seen " + wasRunning + ")");
            report(mc, player, "done");
            mc.stop();
        }
    }

    private static int[] riseAt;
    private static int riseWater = 62, chargedAt = -1, riseSeenAt = -1, sceneSeenAt = -1, serverScene = -1, realAt = -1;
    private static int[] realRise;
    private static int replayAt = -1, replaySeen = -1, replayBack = -1, derelictAt = -1, islandSeenAt = -1;
    private static int[] firstLight;
    private static int[] realDerelict;
    private static BlockPos resonatorAt;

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
        log("right-click at local " + local + " holding " + player.getMainHandItem() + ": aiming at " + (target == null ? "nothing on the raft"
                : (target.water() ? "water beside " : "block ") + target.local().toShortString() + " face " + target.face()));
        KeyMapping.click(mc.options.keyUse.getKey());
    }

    private static java.util.List<dev.adrift.predator.Scarback> scarbacks(Minecraft mc, LocalPlayer player) {
        return mc.level.getEntitiesOfClass(dev.adrift.predator.Scarback.class, player.getBoundingBox().inflate(48));
    }

    /**
     * Jumps into the sea 9 blocks behind the drifting raft (so it drifts away rather than picking the swimmer up: holding
     * jump beside its deck, at the waterline, climbs on), holding jump to stay at the surface, and starts a predator phase.
     */
    private static void swimFrom(Minecraft mc, LocalPlayer player, RaftEntity ship, int phase) {
        Vec3 drift = ship.position().subtract(ship.xo, ship.yo, ship.zo).multiply(1, 0, 1);
        Vec3 back = drift.lengthSqr() > 1.0E-8 ? drift.normalize().scale(-9) : new Vec3(9, 0, 0);
        Vec3 at = ship.position().add(back.x, 0.1, back.z);
        command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", at.x, at.y, at.z));
        hold(mc.options.keyJump, true);
        predPhase = phase;
        phaseStart = tick;
        firstSeen = firstBite = hitAt = stabAt = aimAt = -1;
        eaten = false;
        stabs = 0;
        lastHealth = healthMark = lowest = player.getHealth();
        shotTaken = false;
    }

    private static void climbOut(Minecraft mc, LocalPlayer player, RaftEntity ship, int phase) {
        hold(mc.options.keyJump, false);
        // By the server: a swimmer can have drifted further off than a client may move in one tick.
        Vec3 deck = ship.localToWorld(new Vec3(0, 1, 0));
        command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", deck.x, deck.y, deck.z));
        predPhase = phase;
        phaseStart = tick;
        healthMark = lowest = player.getHealth();
    }

    /** One tick of the predator test (see the steps at 1760). */
    private static void predatorStep(Minecraft mc, LocalPlayer player, RaftEntity ship) {
        var near = scarbacks(mc, player);
        dev.adrift.predator.Scarback scarback = near.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        int since = tick - phaseStart;
        float health = player.getHealth();
        boolean bitten = health < lastHealth - 0.01F;
        lowest = Math.min(lowest, health);
        lastHealth = health;
        if ((predPhase == 1 || predPhase == 3 || predPhase == 5) && since % 20 == 0) {
            log(String.format("swim, phase %d, %d ticks: health %.1f, in water %s, predator %s", predPhase, since, health, player.isInWater(),
                    scarback == null ? "none" : String.format("%.1f blocks off, %.1f below", scarback.distanceTo(player), player.getY() - scarback.getY())));
        }
        switch (predPhase) {
            case 1, 3 -> {
                if (scarback != null && firstSeen < 0) {
                    firstSeen = since;
                    seenFrom = scarback.distanceTo(player);
                }
                if (bitten && firstBite < 0) {
                    firstBite = since;
                    log(String.format("%s: the predator came %d ticks into the swim, %.1f blocks off; first bite %d ticks later, health %.1f -> %.1f",
                            predPhase == 1 ? "first swim" : "second swim", firstSeen, seenFrom, firstBite - firstSeen, healthMark, health));
                }
                if (predPhase == 1 && firstBite >= 0 && !shotTaken && scarback != null) {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, scarback.position());
                    shot("17_the_scarback_hunting");
                    shotTaken = true;
                }
                if (predPhase == 1 && (firstBite >= 0 && since >= firstBite + 6 || since > 500)) {
                    if (firstBite < 0) log("first swim: no bite in 500 ticks (predator seen " + firstSeen + ")");
                    climbOut(mc, player, ship, 2);
                }
                if (predPhase == 3 && (player.isDeadOrDying() || health <= 0 || eaten)) {
                    log("second swim: eaten " + since + " ticks into the swim (first bite at " + firstBite + ")");
                    hold(mc.options.keyJump, false);
                    predPhase = 4;
                    phaseStart = tick;
                } else if (predPhase == 3 && since > 700) {
                    log("second swim: not eaten in 700 ticks; health " + health + ", lowest " + lowest);
                    climbOut(mc, player, ship, 4);
                }
            }
            case 2 -> {
                if (since == 220) {
                    log(String.format("aboard again for 220 ticks: health %.1f at climbing out, lowest since %.1f; predators near now %d",
                            healthMark, lowest, near.size()));
                    command("adrifttest predator swim 40");
                    command("effect give @s minecraft:instant_health 1 5");
                }
                if (since == 224) swimFrom(mc, player, ship, 3);
            }
            case 4 -> {
                if (since == 80) {
                    log("after being eaten: aboard " + ship.isAboard(player.position(), ship.position(), ship.getYRot()) + ", health " + health);
                    command("item replace entity @s hotbar.6 with minecraft:copper_spear");
                    command("adrifttest predator swim 40");
                    command("effect give @s minecraft:instant_health 1 5");
                }
                if (since == 84) select(player, 6);
                if (since == 88) swimFrom(mc, player, ship, 5);
            }
            case 5 -> {
                // A spear stabs where the server knows the player looks (Minecraft 26.1's spears), so turn, let the turn
                // reach it, then stab, at full charge; aim where it's going. Again until one lands (its health drops).
                double off = scarback == null ? 99 : player.getEyePosition().distanceTo(scarback.position().add(0, 0.45, 0));
                if (hitAt < 0 && scarback != null && stabAt >= 0 && since > stabAt && since <= stabAt + 10 && scarback.getHealth() < stabbedHealth) {
                    hitAt = since;
                    hitFrom = off;
                    healthMark = lowest = health;
                    log(String.format("the stab landed (try %d) %.1f blocks off, holding %s", stabs, hitFrom, player.getMainHandItem()));
                } else if (hitAt < 0 && scarback != null && aimAt >= 0 && since >= aimAt + 2 && since <= aimAt + 3) {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, scarback.position().add(scarback.getDeltaMovement().scale(2)).add(0, 0.45, 0));
                    if (since == aimAt + 3) {
                        stabAt = since;
                        stabs++;
                        stabbedHealth = scarback.getHealth();
                        KeyMapping.click(mc.options.keyAttack.getKey());
                        log(String.format("stab %d at the predator %.1f blocks off (its health %.0f, charge %.2f)", stabs, off, stabbedHealth, player.getAttackStrengthScale(0)));
                        aimAt = -1;
                    }
                } else if (hitAt < 0 && scarback != null && aimAt < 0 && (stabAt < 0 || since > stabAt + 30) && off > 2.8 && off < 4.6) {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, scarback.position().add(scarback.getDeltaMovement().scale(3)).add(0, 0.45, 0));
                    aimAt = since;
                }
                // Driven back a while by the stab (it comes on again after: John's call, it can be killed), then killed.
                if (hitAt >= 0 && since == hitAt + 40) {
                    log(String.format("40 ticks after the hit: the predator is %s; health %.1f at the hit, lowest since %.1f",
                            scarback == null ? "gone" : String.format("%.1f blocks off, its health %.0f", scarback.distanceTo(player), scarback.getHealth()),
                            healthMark, lowest));
                    meatBefore = player.getInventory().countItem(dev.adrift.registry.ModRegistry.RAW_EEL.get());
                    command("damage @e[type=adrift:scarback,limit=1,sort=nearest] 100 minecraft:player_attack by @s");
                }
                if (hitAt >= 0 && since == hitAt + 60) {
                    int meat = player.getInventory().countItem(dev.adrift.registry.ModRegistry.RAW_EEL.get()) - meatBefore;
                    for (var item : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(32))) {
                        if (item.getItem().is(dev.adrift.registry.ModRegistry.RAW_EEL.get())) meat += item.getItem().getCount();
                    }
                    log("the predator killed: one still near " + (scarback != null && scarback.isAlive()) + ", raw eel it dropped " + meat);
                    climbOut(mc, player, ship, 6);
                } else if (hitAt < 0 && since > 600) {
                    log("spear swim: no stab landed in 600 ticks (" + stabs + " tries; predator seen " + (scarback != null) + ")");
                    climbOut(mc, player, ship, 6);
                }
            }
            case 6 -> {
                if (since == 20) {
                    blocksBefore = ship.grid().size();
                    log("a raft plank it can bite: " + dev.adrift.predator.Predator.class.getSimpleName() + " should pick -1, 0, 2 (" + ship.blockAt(new BlockPos(-1, 0, 2))
                            + ", above it " + ship.blockAt(new BlockPos(-1, 1, 2)) + ")");
                    command("adrifttest predator plank -1 2");
                    command("adrifttest predator visit 60");
                    predPhase = 7;
                    phaseStart = tick;
                }
            }
            case 7 -> {
                if (!shotTaken && scarback != null && scarback.position().distanceTo(ship.localToWorld(new Vec3(-1, 0, 2))) < 3) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    aimAt(player, ship, new Vec3(-1, 0, 3.5));
                    shotTaken = true;
                    phaseStart = tick - since;
                    hitAt = since;
                }
                if (shotTaken && hitAt >= 0 && since == hitAt + 3) shot("18_the_scarback_at_the_raft");
                if (shotTaken && hitAt >= 0 && since == hitAt + 5) {
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    stand(player, ship, -1, 1);
                }
                if (shotTaken && hitAt >= 0 && since == hitAt + 8 && scarback != null) {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, scarback.position());
                    log(String.format("the predator at the raft: at %s, yaw %.0f, pitch %.0f, %.1f blocks from the eye; renderer %s; invisible %s; biting %s",
                            scarback.position(), scarback.getYRot(), scarback.getXRot(), player.getEyePosition().distanceTo(scarback.position()),
                            mc.getEntityRenderDispatcher().getRenderer(scarback).getClass().getSimpleName(), scarback.isInvisible(), scarback.biting()));
                }
                if (shotTaken && hitAt >= 0 && since == hitAt + 10) shot("19_the_scarback_close");
                // The bites it leaves on the plank before the last breaks it off (John's call).
                ship.blockAt(new BlockPos(-1, 0, 2)).getOptionalValue(dev.adrift.raft.RaftPlankBlock.DAMAGE).ifPresent(bitesSeen::add);
                if (ship.grid().size() < blocksBefore || since > 700) {
                    long cores = ship.grid().values().stream().filter(state -> state.is(dev.adrift.registry.ModRegistry.RAFT_CORE.get())).count();
                    log("raft visit: the plank's bites seen " + bitesSeen);
                    log("raft visit: raft blocks " + blocksBefore + " -> " + ship.grid().size() + " after " + since + " ticks; -1, 0, 2 is now "
                            + ship.blockAt(new BlockPos(-1, 0, 2)) + "; core blocks " + cores + "; player aboard " + ship.isAboard(player.position(), ship.position(), ship.getYRot()));
                    stand(player, ship, 0, 0);
                    // Next: a carbon-infused plank (the infuser's) lashed where the eaten one was, which can't be bitten.
                    command("give @s adrift:reinforced_raft_plank 1");
                    command("give @s adrift:flotsam_net 1");
                    predPhase = 8;
                    phaseStart = tick;
                }
            }
            case 8 -> {
                // From the core's south edge, as the first lashing: aimed from the middle, the surface is crossed over the core.
                // The crafting table the picker test left beside the spot can catch the aim: clear it away first.
                if (since == 2) {
                    BlockPos table = ship.origin().offset(0, 1, 2);
                    command("execute in adrift:hold run setblock " + table.getX() + " " + table.getY() + " " + table.getZ() + " air");
                }
                if (since == 6) stand(player, ship, 0, 1);
                if (since == 10) holdItem(player, dev.adrift.registry.ModRegistry.REINFORCED_RAFT_PLANK_ITEM.get());
                if (since == 14) useAt(mc, player, ship, new Vec3(-1, 0, 2));
                if (since == 34) {
                    // The table back, so the reinforced plank is the only edge plank with nothing on it.
                    BlockPos table = ship.origin().offset(0, 1, 2);
                    command("execute in adrift:hold run setblock " + table.getX() + " " + table.getY() + " " + table.getZ() + " minecraft:crafting_table");
                }
                if (since == 40) {
                    log("a carbon-infused plank lashed where the eaten one was: " + ship.blockAt(new BlockPos(-1, 0, 2)));
                    blocksBefore = ship.grid().size();
                    command("adrifttest predator bites");
                    predPhase = 9;
                    phaseStart = tick;
                }
            }
            case 9 -> {
                // An edge plank with something on it is bitten as any is (John's call), and what's on it falls when it goes.
                if (since == 4) {
                    BlockPos barrel = ship.origin().offset(1, 1, 2);
                    command("execute in adrift:hold run setblock " + barrel.getX() + " " + barrel.getY() + " " + barrel.getZ() + " minecraft:barrel");
                }
                if (since == 8) command("adrifttest predator bitethrough 1 2");
                if (since == 14) {
                    BlockPos plank = ship.origin().offset(1, 0, 2);
                    command("execute in adrift:hold run setblock " + plank.getX() + " " + plank.getY() + " " + plank.getZ() + " adrift:raft_plank");
                }
                if (since == 500) {
                    log("after the bite checks: raft blocks " + blocksBefore + " -> " + ship.grid().size()
                            + ", -1, 0, 2 is " + ship.blockAt(new BlockPos(-1, 0, 2)) + ", predators near " + near.size());
                    command("adrifttest predator off");
                    command("difficulty peaceful");
                    // Set by command: placing blocks on the raft is tested already, and what's new here is the catching.
                    BlockPos net = ship.origin().offset(-1, 1, 2);
                    command("execute in adrift:hold run setblock " + net.getX() + " " + net.getY() + " " + net.getZ() + " adrift:flotsam_net");
                }
                if (since == 512) {
                    log("flotsam net placed: " + ship.blockAt(new BlockPos(-1, 1, 2)));
                    summon("adrift:plastic", ship.localToWorld(new Vec3(-1, FlotsamEntity.AFLOAT, 2.95)));
                }
                if (since == 516) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    aimAt(player, ship, new Vec3(-1, 0.5, 2.5));
                }
                if (since == 520) shot("20_reinforced_plank_and_net");
                if (since == 524) mc.options.setCameraType(CameraType.FIRST_PERSON);
                if (since == 530) {
                    log("the plastic beside the net, 18 ticks on: still afloat " + afloat(mc, player, "adrift:plastic"));
                    select(player, 8);
                    command("item replace entity @s hotbar.8 with minecraft:air");
                    // Right beside the net, so the crafting table next to it can't take the click.
                    stand(player, ship, -1, 1);
                }
                if (since == 534) useAt(mc, player, ship, new Vec3(-1, 1.5, 2));
                if (since == 544) {
                    StringBuilder held = new StringBuilder();
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                        for (int i = 0; i < 9; i++) {
                            var stack = screen.getMenu().getSlot(i).getItem();
                            if (!stack.isEmpty()) held.append(' ').append(stack);
                        }
                    }
                    log("the flotsam net opened: screen " + screenName(mc) + ", holding" + (held.length() == 0 ? " nothing" : held));
                }
                if (since == 550) {
                    if (mc.screen != null) player.closeContainer();
                    // What it's caught, as this client has it, to draw on top of it (John's call).
                    String shown = ship.blockEntities().get(new BlockPos(-1, 1, 2)) instanceof dev.adrift.flotsam.FlotsamNetBlockEntity net
                            ? net.shown().toString() : "(no net here)";
                    log("the net's catch shown on top of it: " + shown);
                    aimAt(player, ship, new Vec3(-1, 2, 2));
                }
                if (since == 554) shot("20b_the_net_with_its_catch");
                if (since == 556) {
                    stand(player, ship, 0, 0);
                    predPhase = 10;
                    phaseStart = tick;
                }
            }
            // The still: a campfire on the deck, the still on it, a bucket of seawater in; boiled, a bottle drawn off is fresh.
            case 10 -> {
                if (since == 2) {
                    report(mc, player, "the raft before the still");
                    command("adrifttest still 60");
                    command("give @s minecraft:campfire");
                    command("give @s minecraft:water_bucket");
                    command("give @s minecraft:glass_bottle 2");
                    // Off the east edge, clear of the deck's clutter: a plank, a lit campfire on it, the still on that.
                    BlockPos plank = ship.origin().offset(2, 0, 0);
                    command("execute in adrift:hold run setblock " + plank.getX() + " " + plank.getY() + " " + plank.getZ() + " adrift:raft_plank");
                    command("execute in adrift:hold run setblock " + plank.getX() + " " + (plank.getY() + 1) + " " + plank.getZ() + " minecraft:campfire[lit=true]");
                    command("execute in adrift:hold run setblock " + plank.getX() + " " + (plank.getY() + 2) + " " + plank.getZ() + " adrift:still");
                }
                // A campfire aimed at the helm's back, where the player stands: refused (it would drop them through the deck).
                if (since == 6) holdItem(player, net.minecraft.world.item.Items.CAMPFIRE);
                if (since == 10) useAt(mc, player, ship, new Vec3(0, 1.5, -0.5));
                if (since == 20) log("a campfire aimed where the player stands: " + ship.blockAt(new BlockPos(0, 1, 0)) + ", player aboard "
                        + ship.isAboard(player.position(), ship.position(), ship.getYRot()) + ", campfires in hand " + player.getInventory().countItem(net.minecraft.world.item.Items.CAMPFIRE));
                if (since == 30) {
                    log("campfire " + ship.blockAt(new BlockPos(2, 1, 0)) + ", still on it " + ship.blockAt(new BlockPos(2, 2, 0)));
                    holdItem(player, net.minecraft.world.item.Items.WATER_BUCKET);
                }
                if (since == 34) useAt(mc, player, ship, new Vec3(2, 2.6, 0));
                if (since == 44) {
                    log("still filled with a bucket of seawater: " + ship.blockAt(new BlockPos(2, 2, 0)) + ", in hand " + player.getMainHandItem());
                    holdItem(player, dev.adrift.registry.ModRegistry.DRIFTWOOD.get());
                }
                // Its fire fed a driftwood through its side (John's call), and lit.
                if (since == 46) useAt(mc, player, ship, new Vec3(2, 2.3, 0));
                if (since == 54) {
                    log("the still's fire fed a driftwood: " + ship.blockAt(new BlockPos(2, 2, 0)));
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    aimAt(player, ship, new Vec3(2, 2, 0));
                }
                if (since == 57) shot("21_the_still");
                if (since == 59) mc.options.setCameraType(CameraType.FIRST_PERSON);
                // Partway through its boil, looked at: its progress, as this client has it, shows under the crosshair.
                if (since == 76) aimAt(player, ship, new Vec3(2, 2.5, 0));
                if (since == 80) {
                    String progress = ship.blockEntities().get(new BlockPos(2, 2, 0)) instanceof dev.adrift.survival.StillBlockEntity still
                            ? Math.round(still.progress() * 100) + "%, " + still.secondsLeft() + " s left" : "(no still here)";
                    log("the still partway through its boil, as this client has it: " + progress);
                }
                if (since == 82) shot("21b_the_still_boiling");
                if (since == 130) {
                    log("the still after 76 ticks with its fire fed: " + ship.blockAt(new BlockPos(2, 2, 0)));
                    holdItem(player, net.minecraft.world.item.Items.GLASS_BOTTLE);
                }
                if (since == 134) useAt(mc, player, ship, new Vec3(2, 2.6, 0));
                if (since == 144) {
                    log("a bottle drawn off the still: fresh water bottles " + player.getInventory().countItem(net.minecraft.world.item.Items.POTION)
                            + ", the still now " + ship.blockAt(new BlockPos(2, 2, 0)));
                    stand(player, ship, 0, 0);
                    predPhase = 11;
                    phaseStart = tick;
                }
            }
            // The hammock: at night, hurt, right-click it: asleep; the night passes, and the player wakes healed, on the raft.
            case 11 -> {
                if (since == 2) {
                    // Two blocks long, as a bed: its foot at (0, 1, 1), its head east of it at (1, 1, 1).
                    BlockPos foot = ship.origin().offset(0, 1, 1), head = ship.origin().offset(1, 1, 1);
                    command("execute in adrift:hold run setblock " + head.getX() + " " + head.getY() + " " + head.getZ() + " adrift:hammock[facing=east,part=head]");
                    command("execute in adrift:hold run setblock " + foot.getX() + " " + foot.getY() + " " + foot.getZ() + " adrift:hammock[facing=east,part=foot]");
                    command("time set 18000");
                    command("effect give @s minecraft:night_vision 30 0 true");
                    command("damage @s 6 minecraft:generic");
                    command("item replace entity @s hotbar.8 with minecraft:air");
                }
                if (since == 8) {
                    select(player, 8);
                    // Beside its foot, west of it.
                    stand(player, ship, -1, 1);
                }
                if (since == 12) {
                    health = player.getHealth();
                    useAt(mc, player, ship, new Vec3(0, 1.3, 1));
                }
                if (since == 24) log(String.format("in the hammock at night: asleep %s, time %d, health %.1f", player.isSleeping(), mc.level.getOverworldClockTime() % 24000, player.getHealth()));
                // Lying still in it while the raft drifts (John's report: it bobbed).
                if (since >= 24 && since <= 90 && player.isSleeping()) {
                    Vec3 local = ship.worldToLocal(player.position());
                    if (sleepLast != null) sleepJump = Math.max(sleepJump, local.distanceTo(sleepLast));
                    sleepLast = local;
                }
                if (since == 90) log(String.format(java.util.Locale.ROOT, "asleep for 66 ticks: moved on the raft at most %.3f blocks a tick, at local %s",
                        sleepJump, sleepLast));
                if (since == 26) shot("22_asleep_in_the_hammock");
                if (since == 28) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    mc.gui.getChat().clearMessages(false);
                    mc.options.hideGui = true;
                }
                if (since == 32) {
                    log(String.format(java.util.Locale.ROOT, "asleep in the hammock at local %s, body turned %.0f (the raft %.0f)", ship.worldToLocal(player.position()),
                            player.yBodyRot, ship.getYRot()));
                    shot("22b_asleep_in_the_hammock_from_behind");
                }
                if (since == 34) {
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    mc.options.hideGui = false;
                }
                if (since == 180) {
                    log(String.format("after the night in the hammock: asleep %s, time %d, health %.1f (%.1f before), aboard %s, at local %s",
                            player.isSleeping(), mc.level.getOverworldClockTime() % 24000, player.getHealth(), health,
                            ship.isAboard(player.position(), ship.position(), ship.getYRot()), ship.worldToLocal(player.position())));
                    command("time set noon");
                    stand(player, ship, -1, 1);
                }
                if (since == 184) player.lookAt(EntityAnchorArgument.Anchor.EYES, ship.localToWorld(new Vec3(0.8, 1.2, 1)));
                if (since == 188) shot("22c_the_hammock");
                if (since == 190) {
                    // Out of the way of what's next.
                    BlockPos foot = ship.origin().offset(0, 1, 1), head = ship.origin().offset(1, 1, 1);
                    command("execute in adrift:hold run setblock " + head.getX() + " " + head.getY() + " " + head.getZ() + " air");
                    command("execute in adrift:hold run setblock " + foot.getX() + " " + foot.getY() + " " + foot.getZ() + " air");
                    stand(player, ship, 0, 0);
                    predPhase = 12;
                    phaseStart = tick;
                }
            }
            // A lighthouse, built 50 blocks off: its chest (logbook, lens), its lamp relit, its puzzle wrong then right,
            // its vault opened (the next lens, the chart). Then back to the raft.
            case 12 -> lighthouseStep(mc, player, ship, since);
            case 13 -> hammerStep(mc, player, ship, since);
            default -> {}
        }
    }

    /** Where a block of the light is: an offset from its middle, at a height (the light's water level plus some). */
    private static Vec3 lightAt(double dx, double up, double dz) {
        return new Vec3(lighthouse[0] + dx, lighthouse[2] + up, lighthouse[1] + dz);
    }

    private static void tp(Vec3 at) {
        command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", at.x, at.y, at.z));
    }

    /** The height of a block of a kind in a column of the light (a puzzle piece stands on the island, whose height varies). */
    private static BlockPos findIn(Minecraft mc, int dx, int dz, net.minecraft.world.level.block.Block block) {
        for (int y = lighthouse[2] - 2; y < lighthouse[2] + 40; y++) {
            BlockPos at = new BlockPos(lighthouse[0] + dx, y, lighthouse[1] + dz);
            if (mc.level.getBlockState(at).is(block)) return at;
        }
        return null;
    }

    /** Lights a brazier as a player would: stands two blocks off it, looks at it, right-clicks (over 8 ticks from `at`). */
    private static void lightBrazier(Minecraft mc, LocalPlayer player, int[] offset, int since, int at) {
        BlockPos brazier = lighthouse == null ? null : findIn(mc, offset[0], offset[1], dev.adrift.registry.ModRegistry.BRAZIER.get());
        if (brazier == null) {
            if (since == at) log("no brazier at " + offset[0] + ", " + offset[1]);
            return;
        }
        if (since == at) tp(Vec3.atBottomCenterOf(brazier).add(0, 1, 2));
        if (since == at + 4) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(brazier));
        if (since == at + 6) KeyMapping.click(mc.options.keyUse.getKey());
    }

    private static int chainTick;
    private static boolean chainDone;
    /** The Second Light's mode (see ADRIFT_TEST_SECOND): when it began, her quay's end, her bells and tune, and its step. */
    private static int secondAt = -1, secondQuay = Integer.MIN_VALUE, secondStep, secondStepAt, secondTicks;
    private static final java.util.List<int[]> secondBells = new java.util.ArrayList<>();
    private static final java.util.List<Integer> secondTune = new java.util.ArrayList<>();
    private static java.util.List<int[]> secondRings;

    /** The Third Light's mode (see ADRIFT_TEST_THIRD): when it began, its own ticks and step, and where her things are. */
    private static int thirdAt = -1, thirdTicks, thirdStep, thirdStepAt, bellSeen = -1;
    /** Her landing's shore, the buoy (x, z), the Tern (x, z) and the rift's sides, as /adrifttest thirdlight says. */
    private static int[] thirdPlaces;
    private static final java.util.List<int[]> thirdCasks = new java.util.ArrayList<>();
    private static final java.util.List<Integer> thirdLevers = new java.util.ArrayList<>();
    private static java.util.List<Integer> leverFlips;

    /** A block of a kind in a column of the light, searching from high above the water to well under it. */
    private static BlockPos findDeep(Minecraft mc, int dx, int dz, net.minecraft.world.level.block.Block block) {
        for (int y = lighthouse[2] + 40; y > lighthouse[2] - 40; y--) {
            BlockPos pos = new BlockPos(lighthouse[0] + dx, y, lighthouse[1] + dz);
            if (mc.level.getBlockState(pos).is(block)) return pos;
        }
        return null;
    }

    /** What a container screen holds, and everything in it shift-clicked out. */
    private static String loot(Minecraft mc, LocalPlayer player) {
        StringBuilder held = new StringBuilder();
        if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
            var menu = screen.getMenu();
            int size = menu.slots.size() - 36;
            for (int i = 0; i < size; i++) {
                var stack = menu.getSlot(i).getItem();
                if (stack.isEmpty()) continue;
                var book = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem()).append(book == null ? "" : " \"" + book.title().raw() + "\"");
                mc.gameMode.handleContainerInput(menu.containerId, i, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
            }
        }
        return "screen " + screenName(mc) + ", holding" + (held.isEmpty() ? " nothing" : held);
    }

    private static void thirdLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 2 0 300");
            command("adrifttest thirdlight");
        }
        if (lighthouse == null || thirdPlaces == null) {
            if (since > 2 && waited++ < 1500) clockHeld = true;
            if (waited == 1500) log("the Third Light wasn't built");
            thirdStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - thirdStepAt;
        int base = dev.adrift.world.Lighthouses.towerFloor(0);
        int shore = thirdPlaces[0], zn = thirdPlaces[5], zs = thirdPlaces[6];
        Vec3 sea = lightAt(0.5, 3, shore + 34);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5);
        Vec3 bellAt = lightAt(thirdPlaces[1] + 0.5, 1.5, thirdPlaces[2] + 0.5);
        int tx = thirdPlaces[3], tz = thirdPlaces[4], keel = -dev.adrift.world.ThirdLight.TERN_KEEL;
        String seaView = String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", sea.x, sea.y - 1.62, sea.z,
                lighthouse[0] + 0.5, lighthouse[2] + 10.0, lighthouse[1] + 10.5);
        switch (thirdStep) {
            case 0 -> {
                // Off her landing, in her fog: how thick, and her fog bell heard ringing (its swing, seen).
                if (t == 1) {
                    command("gamemode spectator");
                    command(seaView);
                }
                if (t > 20 && bellSeen < 0 && mc.level.getBlockEntity(BlockPos.containing(bellAt)) instanceof net.minecraft.world.level.block.entity.BellBlockEntity bell
                        && bell.shaking) {
                    bellSeen = t;
                }
                if (t == 60) mc.options.hideGui = true;
                if (t == 120) shot("54_third_light_in_the_fog");
                if (t == 260) {
                    mc.options.hideGui = false;
                    log("the Third: off her landing in her fog: thickness " + String.format(java.util.Locale.ROOT, "%.2f", dev.adrift.client.ThirdFog.thickness())
                            + ", the fog bell " + at(mc, bellAt) + (bellSeen >= 0 ? " seen swinging after " + bellSeen + " ticks" : " never seen swinging"));
                    command("gamemode survival");
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 1 -> {
                // Oren's note, on the lectern in his boat shed.
                BlockPos lectern = findDeep(mc, -7, shore - 9, net.minecraft.world.level.block.Blocks.LECTERN);
                if (lectern == null) {
                    log("the Third: no lectern in the boat shed");
                    thirdStep++;
                    thirdStepAt = since;
                    return;
                }
                if (t == 1) tp(Vec3.atBottomCenterOf(lectern).add(1, 0, 0));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lectern));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String note = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen screen) {
                        var book = screen.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        note = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Third: the note in the boat shed: screen " + screenName(mc) + ", " + note);
                    player.closeContainer();
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 2 -> {
                // The lens tried in the dry lamp.
                if (t == 1) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                }
                if (t == 6) {
                    select(player, 0);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    log("the Third: the lamp, the lens tried while it's dry: " + at(mc, lamp));
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 3 -> {
                // Down to the Tern on the reef: her captain's chest, under her after deck.
                Vec3 chest = lightAt(tx + 0.5, keel + 1.5, tz - 3 + 0.5);
                if (t == 1) tp(chest.add(1, -0.5, 0));
                if (t == 8) player.lookAt(EntityAnchorArgument.Anchor.EYES, chest);
                if (t == 10) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 20) {
                    log("the Third: the Tern's captain's chest, " + -(keel + 1) + " under the water: " + at(mc, chest) + ", " + loot(mc, player));
                    player.closeContainer();
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 4 -> {
                // Her casks on the seabed round her, each opened in turn.
                int cask = t / 24, within = t % 24;
                if (cask >= thirdCasks.size()) {
                    log("the Third: lamp oil carried after the casks: " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.LAMP_OIL.get()));
                    thirdStep++;
                    thirdStepAt = since;
                    return;
                }
                BlockPos barrel = findDeep(mc, thirdCasks.get(cask)[0], thirdCasks.get(cask)[1], net.minecraft.world.level.block.Blocks.BARREL);
                if (barrel == null) {
                    if (within == 0) log("the Third: no cask at " + thirdCasks.get(cask)[0] + ", " + thirdCasks.get(cask)[1]);
                    return;
                }
                if (within == 1) tp(Vec3.atBottomCenterOf(barrel).add(0, 0, 1));
                if (within == 8) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(barrel));
                if (within == 10) KeyMapping.click(mc.options.keyUse.getKey());
                if (within == 20) {
                    log("the Third: cask " + cask + ", " + (lighthouse[2] - barrel.getY()) + " under the water: " + loot(mc, player));
                    player.closeContainer();
                }
            }
            case 5 -> {
                // The rift at the bridge: its two broken ends, the span fallen under the water, the rungs up each side.
                if (t == 2) {
                    int span = 0, rows = 0;
                    for (int dz = zn + 1; dz < zs; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            rows++;
                            var state = at(mc, lightAt(dx + 0.5, -0.5, dz + 0.5));
                            if (!state.isAir() && !state.is(net.minecraft.world.level.block.Blocks.WATER)) span++;
                        }
                    }
                    int northRungs = 0, southRungs = 0, northEnd = Integer.MIN_VALUE, southEnd = Integer.MIN_VALUE;
                    for (int up = -1; up < 30; up++) {
                        if (at(mc, lightAt(2.5, up + 0.5, zn + 1.5)).is(net.minecraft.world.level.block.Blocks.LADDER)) northRungs++;
                        if (at(mc, lightAt(2.5, up + 0.5, zs - 0.5)).is(net.minecraft.world.level.block.Blocks.LADDER)) southRungs++;
                        if (up > 0 && at(mc, lightAt(0.5, up + 0.5, zn + 1.5)).is(net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS)) northEnd = up;
                        if (up > 0 && at(mc, lightAt(0.5, up + 0.5, zs - 0.5)).is(net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS)) southEnd = up;
                    }
                    log("the Third: the rift at the bridge, " + (zs - zn - 1) + " wide: the north end at " + northEnd + " up, the south end at " + southEnd
                            + " up; the fallen span under the water " + span + " of " + rows + "; rungs up the north side " + northRungs + ", the south side " + southRungs);
                }
                if (t == 4) {
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 6 -> {
                // The oil in, then the lens: she burns.
                if (t == 1) tp(lightAt(0.5, base + 17, -0.5));
                if (t == 6) {
                    holding(player, dev.adrift.registry.ModRegistry.LAMP_OIL.get());
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 14) log("the Third: the lamp, a cask of oil poured in: " + at(mc, lamp));
                // Back up into the lamp room (standing in the ladder's hole, a player slides down it).
                if (t == 16) tp(lightAt(0.5, base + 17, -0.5));
                if (t == 20) {
                    holding(player, dev.adrift.registry.ModRegistry.LAMP_LENS.get());
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 22) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 32) {
                    log("the Third: the lamp, the lens set: " + at(mc, lamp));
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 7 -> {
                // Off her landing again: the fog lifted.
                if (t == 1) {
                    command("gamemode spectator");
                    command(seaView);
                }
                if (t == 40) mc.options.hideGui = true;
                if (t == 80) shot("54_third_light_the_fog_lifted");
                if (t == 82) {
                    mc.options.hideGui = false;
                    log("the Third: off her landing, she burning: the fog's thickness " + String.format(java.util.Locale.ROOT, "%.2f", dev.adrift.client.ThirdFog.thickness()));
                    command("gamemode survival");
                    // The levers: one that stays down thrown and back (wrong, then as it was), then each that goes up.
                    leverFlips = new java.util.ArrayList<>();
                    int down = thirdLevers.indexOf(0);
                    leverFlips.add(down);
                    leverFlips.add(down);
                    for (int i = 0; i < thirdLevers.size(); i++) if (thirdLevers.get(i) == 1) leverFlips.add(i);
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 8 -> {
                int flip = t / 16, within = t % 16;
                BlockPos vault = findIn(mc, dev.adrift.world.Lighthouses.VAULT.getX(), dev.adrift.world.Lighthouses.VAULT.getZ(), dev.adrift.registry.ModRegistry.KEEPER_VAULT.get());
                if (flip < leverFlips.size()) {
                    int i = leverFlips.get(flip);
                    BlockPos lever = findIn(mc, -1 + i, 4, dev.adrift.registry.ModRegistry.KEEPER_LEVER.get());
                    if (lever == null) {
                        if (within == 0) log("the Third: no lever " + i);
                        return;
                    }
                    if (within == 1) {
                        tp(Vec3.atBottomCenterOf(lever).add(0, 0, 1.2));
                        command("item replace entity @s hotbar.5 with air");
                        select(player, 5);
                    }
                    if (within == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lever));
                    if (within == 8) KeyMapping.click(mc.options.keyUse.getKey());
                    if (within == 14 && flip == 0) {
                        log("the Third: lever " + i + " thrown up (it stays down in his log): the vault " + (vault == null ? "missing" : mc.level.getBlockState(vault)));
                    }
                } else if (within == 4) {
                    log("the Third: the levers set as his log says " + thirdLevers + ": the vault " + (vault == null ? "missing" : mc.level.getBlockState(vault)));
                    command("gamemode spectator");
                    thirdStep++;
                    thirdStepAt = since;
                }
            }
            case 9 -> {
                java.util.List<View> views = java.util.List.of(
                        new View("overview", -70, 50, 80, 0, 6, 12),
                        new View("the_rift", 14, 14, zs + 8, 0, 4, zn),
                        new View("the_bridge", -9, 12, zn - 4, 0, 2, zs),
                        new View("the_landing", 10, 6, shore + 10, -3, 3, shore - 6),
                        new View("the_tern", tx - 10, keel + 6, tz + 8, tx, keel + 1, tz),
                        new View("orens_house", -8, base + 4, 10, 6, base + 2, 0),
                        new View("the_levers", 0.5, base + 2, 9, 0.5, base, 3),
                        new View("inside_orens_house", 5.5, base + 0.8, 1.6, 7, base + 0.6, -2));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("54_third_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    /** The Fourth Light's mode (see ADRIFT_TEST_FOURTH): when it began, its ticks and step, and where her things are. */
    private static int fourthAt = -1, fourthTicks, fourthStep, fourthStepAt;
    private static int[] fourthHub, fourthSignal;
    private static final java.util.List<int[]> fourthBlades = new java.util.ArrayList<>();
    private static final java.util.List<Integer> fourthGoodnight = new java.util.ArrayList<>();
    private static java.util.List<Integer> flashes;

    private static int bulbsLit(Minecraft mc) {
        int lit = 0;
        BlockPos hub = BlockPos.containing(lightAt(fourthHub[0], fourthHub[1], fourthHub[2]));
        for (BlockPos at : BlockPos.betweenClosed(hub.offset(-6, -16, -6), hub.offset(6, 0, 6))) {
            var state = mc.level.getBlockState(at);
            if (state.is(net.minecraft.world.level.block.Blocks.WAXED_COPPER_BULB) && state.getValue(net.minecraft.world.level.block.CopperBulbBlock.LIT)) lit++;
        }
        return lit;
    }

    private static void fourthLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 3 0 300");
            command("adrifttest fourthlight");
        }
        if (lighthouse == null || fourthHub == null) {
            if (since > 2 && waited++ < 1500) clockHeld = true;
            if (waited == 1500) log("the Fourth Light wasn't built");
            fourthStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - fourthStepAt;
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5);
        Vec3 hub = lightAt(fourthHub[0] + 0.5, fourthHub[1] + 0.5, fourthHub[2] + 0.5);
        Vec3 hubStand = lightAt(fourthHub[0] + 0.5, fourthHub[1] - 1, fourthHub[2] + 1.5);
        switch (fourthStep) {
            case 0 -> {
                // Bea's note, on the lectern in her cottage.
                if (t == 1) tp(lightAt(6.5, floor, 2.5));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(5.5, floor + 0.7, 2.5));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String note = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen screen) {
                        var book = screen.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        note = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Fourth: the note on Bea's lectern: screen " + screenName(mc) + ", " + note);
                    player.closeContainer();
                    fourthStep++;
                    fourthStepAt = since;
                }
            }
            case 1 -> {
                // The lens tried while the batteries are flat, then the bare hub by hand.
                if (t == 1) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                }
                if (t == 4) {
                    select(player, 0);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 6) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 14) {
                    log("the Fourth: the lamp, the lens tried with the batteries flat: " + at(mc, lamp));
                    tp(hubStand);
                    command("item replace entity @s hotbar.4 with air");
                    select(player, 4);
                }
                if (t == 17) player.lookAt(EntityAnchorArgument.Anchor.EYES, hub);
                if (t == 19) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 26) {
                    log("the Fourth: the charger's hub, tried by hand: " + at(mc, hub));
                    fourthStep++;
                    fourthStepAt = since;
                }
            }
            case 2 -> {
                // The blades, where they fell, each taken up.
                int blade = t / 24, within = t % 24;
                if (blade >= fourthBlades.size()) {
                    log("the Fourth: charger blades carried: " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.CHARGER_BLADE.get()));
                    fourthStep++;
                    fourthStepAt = since;
                    return;
                }
                int[] spot = fourthBlades.get(blade);
                BlockPos found = findDeep(mc, spot[0], spot[1], dev.adrift.registry.ModRegistry.FALLEN_BLADE.get());
                if (found == null) {
                    if (within == 1) log("the Fourth: no blade at " + spot[0] + ", " + spot[1]);
                    return;
                }
                if (within == 1) {
                    log("the Fourth: blade " + blade + " lying " + (found.getY() <= lighthouse[2] ? (lighthouse[2] - found.getY()) + " under the water" : (found.getY() - lighthouse[2]) + " up")
                            + ": " + mc.level.getBlockState(found));
                    tp(Vec3.atBottomCenterOf(found).add(0, 0, blade == 2 ? 0 : 1));
                    if (blade == 2) {
                        // The store: its door, boarded up.
                        BlockPos door = null;
                        for (BlockPos near : BlockPos.betweenClosed(found.offset(-3, 0, -3), found.offset(3, 1, 3))) {
                            if (mc.level.getBlockState(near).is(net.minecraft.world.level.block.Blocks.OAK_PLANKS)) door = near.immutable();
                        }
                        log("the Fourth: the old store's doorway " + (door == null ? "open" : "boarded with oak planks"));
                    }
                }
                if (within == 8) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(found).add(0, -0.4, 0));
                if (within == 10) KeyMapping.click(mc.options.keyUse.getKey());
            }
            case 3 -> {
                // Up the mast's ladder, and the three blades fitted to the hub.
                int fit = t / 12, within = t % 12;
                if (fit < 3) {
                    if (within == 1) tp(hubStand);
                    if (within == 4) {
                        holding(player, dev.adrift.registry.ModRegistry.CHARGER_BLADE.get());
                        player.lookAt(EntityAnchorArgument.Anchor.EYES, hub);
                    }
                    if (within == 6) KeyMapping.click(mc.options.keyUse.getKey());
                    if (within == 11) log("the Fourth: the hub, a blade fitted: " + at(mc, hub));
                } else if (within == 6) {
                    log("the Fourth: the battery house's bulbs lit: " + bulbsLit(mc) + " of 3");
                    fourthStep++;
                    fourthStepAt = since;
                }
            }
            case 4 -> {
                // Now the lens lights the lamp.
                if (t == 1) tp(lightAt(0.5, base + 17, -0.5));
                if (t == 4) {
                    holding(player, dev.adrift.registry.ModRegistry.LAMP_LENS.get());
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 6) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 14) {
                    log("the Fourth: the lamp, the lens set with the charger turning: " + at(mc, lamp));
                    flashes = new java.util.ArrayList<>();
                    flashes.add(1 - fourthGoodnight.getFirst());
                    flashes.addAll(fourthGoodnight);
                    fourthStep++;
                    fourthStepAt = since;
                }
            }
            case 5 -> {
                // Her goodnight on the signal lamp: a wrong flash first, then hers (crouching for a long one).
                BlockPos signal = findIn(mc, fourthSignal[0], fourthSignal[1], dev.adrift.registry.ModRegistry.SIGNAL_LAMP.get());
                BlockPos vault = findIn(mc, dev.adrift.world.Lighthouses.VAULT.getX(), dev.adrift.world.Lighthouses.VAULT.getZ(), dev.adrift.registry.ModRegistry.KEEPER_VAULT.get());
                if (signal == null) {
                    log("the Fourth: no signal lamp at " + fourthSignal[0] + ", " + fourthSignal[1]);
                    fourthStep++;
                    fourthStepAt = since;
                    return;
                }
                int flash = t / 14, within = t % 14;
                if (flash < flashes.size()) {
                    if (within == 1) {
                        tp(Vec3.atBottomCenterOf(signal).add(0, -2, 1.3));
                        command("item replace entity @s hotbar.4 with air");
                        select(player, 4);
                    }
                    // Crouched first for a long flash, then aimed once the eye has come down.
                    if (within == 2) mc.options.keyShift.setDown(flashes.get(flash) == 1);
                    if (within == 7) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(signal));
                    if (within == 9) KeyMapping.click(mc.options.keyUse.getKey());
                    if (within == 11) mc.options.keyShift.setDown(false);
                    if (within == 13 && flash == 0) log("the Fourth: a wrong first flash (" + (flashes.getFirst() == 1 ? "long" : "short") + "): the vault "
                            + (vault == null ? "missing" : mc.level.getBlockState(vault)));
                } else if (within == 4) {
                    log("the Fourth: her goodnight sent " + fourthGoodnight + " (1 long, 0 short), the post " + (signal.getY() - lighthouse[2]) + " up: the vault "
                            + (vault == null ? "missing" : mc.level.getBlockState(vault)));
                    command("gamemode spectator");
                    fourthStep++;
                    fourthStepAt = since;
                }
            }
            case 6 -> {
                int hx = fourthHub[0], hy = fourthHub[1], hz = fourthHub[2];
                double length = Math.max(1, Math.sqrt(hx * hx + hz * hz));
                BlockPos post = findIn(mc, fourthSignal[0], fourthSignal[1], dev.adrift.registry.ModRegistry.SIGNAL_LAMP.get());
                int postUp = post == null ? 10 : post.getY() - lighthouse[2];
                java.util.List<View> views = java.util.List.of(
                        new View("overview", -60, 55, 75, 0, 8, 0),
                        new View("the_charger", hx - 7, hy - 1, hz + 9, hx, hy, hz),
                        new View("the_battery_house", hx + 3.5, hy - 9.4, hz - 0.5, hx + 5.5, hy - 9.4, hz - 0.5),
                        new View("the_signal_lamp", fourthSignal[0] + 4, postUp + 1, fourthSignal[1] + 5, fourthSignal[0] + 0.5, postUp - 1, fourthSignal[1] + 0.5),
                        new View("the_crest", hx / length * 2.4 + 0.5, base + 18.6, hz / length * 2.4 + 0.5, hx, hy - 4, hz),
                        new View("beas_cottage", -6, base + 4, -10, 6, base + 2, 0),
                        new View("inside_beas_cottage", 6.5, base + 0.8, 1.6, 7, base + 0.6, -2));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("55_fourth_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    /** The Fifth Light's mode (see ADRIFT_TEST_FIFTH): when it began, its ticks and step, and where her things are. */
    private static int fifthAt = -1, fifthTicks, fifthStep, fifthStepAt;
    /** Her quarry's middle (x, z), the powder store's barrel (x, up, z), the rubble's blocks, and the strongbox's spot (x, z). */
    private static int[] fifthPlaces;

    private static int rubbleLeft(Minecraft mc) {
        int base = dev.adrift.world.Lighthouses.towerFloor(0), left = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 3; dz <= 5; dz++) {
                for (int up = 0; up < 3; up++) if (at(mc, lightAt(dx + 0.5, base + up + 0.5, dz + 0.5)).is(dev.adrift.registry.ModRegistry.RUBBLE.get())) left++;
            }
        }
        return left;
    }

    private static void fifthLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 4 0 300");
            command("adrifttest fifthlight");
        }
        if (lighthouse == null || fifthPlaces == null) {
            if (since > 2 && waited++ < 1500) clockHeld = true;
            if (waited == 1500) log("the Fifth Light wasn't built");
            fifthStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - fifthStepAt;
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5);
        Vec3 charge = lightAt(0.5, base + 0.3, 6.5);
        Vec3 vault = lightAt(7.5, floor + 0.5, 1.5);
        switch (fifthStep) {
            case 0 -> {
                // Kasimir's note, on the lectern in his house; and the tower door, buried.
                if (t == 1) tp(lightAt(6.5, floor, 2.5));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(5.5, floor + 0.7, 2.5));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String note = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen screen) {
                        var book = screen.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        note = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Fifth: the note on Kasimir's lectern: screen " + screenName(mc) + ", " + note);
                    player.closeContainer();
                    log("the Fifth: the tower door under rubble: " + rubbleLeft(mc) + " of " + fifthPlaces[5] + " blocks of it, the door " + at(mc, lightAt(0.5, base + 0.5, 2.5)));
                    fifthStep++;
                    fifthStepAt = since;
                }
            }
            case 1 -> {
                // Down in the quarry, the powder store's barrel.
                Vec3 barrel = lightAt(fifthPlaces[2] + 0.5, fifthPlaces[3] + 0.5, fifthPlaces[4] + 0.5);
                if (t == 1) tp(barrel.add(1, -0.5, 0));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, barrel);
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    log("the Fifth: the powder store's barrel, " + fifthPlaces[3] + " up on the quarry floor: " + loot(mc, player));
                    player.closeContainer();
                    fifthStep++;
                    fifthStepAt = since;
                }
            }
            case 2 -> {
                // A charge set down by the heap, lit, and everyone well back.
                if (t == 1) tp(lightAt(0.5, base, 8.5));
                if (t == 5) {
                    holding(player, dev.adrift.registry.ModRegistry.QUARRY_CHARGE_ITEM.get());
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(0.5, base + 0.01, 6.5));
                }
                if (t == 7) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 12) log("the Fifth: a charge set down by the heap: " + at(mc, charge));
                if (t == 14) {
                    holding(player, net.minecraft.world.item.Items.TORCH);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, charge);
                }
                if (t == 16) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 20) {
                    log("the Fifth: the charge, a torch put to its fuse: " + at(mc, charge));
                    tp(lightAt(0.5, base, 17.5));
                }
                if (t == 100) {
                    log("the Fifth: after the blast: the rubble left " + rubbleLeft(mc) + ", the charge's spot " + at(mc, charge) + ", the tower door "
                            + at(mc, lightAt(0.5, base + 0.5, 2.5)) + ", the player's health " + player.getHealth());
                    fifthStep++;
                    fifthStepAt = since;
                }
            }
            case 3 -> {
                // Into the tower and up: the lens.
                if (t == 1) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                }
                if (t == 4) {
                    select(player, 0);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 6) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 14) {
                    log("the Fifth: the lamp, the lens set: " + at(mc, lamp));
                    fifthStep++;
                    fifthStepAt = since;
                }
            }
            case 4 -> {
                // Down to the strongbox under the buoy for the key, and the key to the vault.
                BlockPos box = findDeep(mc, fifthPlaces[6], fifthPlaces[7], net.minecraft.world.level.block.Blocks.CHEST);
                if (box == null) {
                    log("the Fifth: no strongbox at " + fifthPlaces[6] + ", " + fifthPlaces[7]);
                    fifthStep++;
                    fifthStepAt = since;
                    return;
                }
                if (t == 1) tp(Vec3.atBottomCenterOf(box).add(0, 0, 1));
                if (t == 8) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(box));
                if (t == 10) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 18) {
                    log("the Fifth: the strongbox, " + (lighthouse[2] - box.getY()) + " under the buoy: " + loot(mc, player));
                    player.closeContainer();
                    log("the Fifth: the vault before the key: " + at(mc, vault));
                }
                if (t == 20) tp(lightAt(6.5, floor, 2.5));
                if (t == 24) {
                    holding(player, dev.adrift.registry.ModRegistry.VAULT_KEY.get());
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, vault);
                }
                if (t == 26) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 34) {
                    log("the Fifth: the vault, the key turned in it: " + at(mc, vault));
                    command("gamemode spectator");
                    fifthStep++;
                    fifthStepAt = since;
                }
            }
            case 5 -> {
                int qx = fifthPlaces[0], qz = fifthPlaces[1];
                java.util.List<View> views = java.util.List.of(
                        new View("overview", 80, 55, -60, qx * 0.5, 6, qz * 0.5),
                        new View("the_quarry", qx - 14, 22, qz - 14, qx, 2, qz),
                        new View("the_haul_ramp", qx + 3, 5, qz + 1, qx - 14, 14, qz),
                        new View("the_powder_store", qx - 1, 6, qz - 2, qx - 1, 3, qz + 4),
                        new View("the_derrick", qx + 9, 20, qz + 4, qx, 16, qz - 10),
                        new View("the_cleared_door", 0.5, base + 2, 9, 0.5, base + 1, 2),
                        new View("kasimirs_house", -8, base + 4, -10, 6, base + 2, 0),
                        new View("inside_kasimirs_house", 5.5, base + 0.8, 1.6, 7, base + 0.6, -2));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("56_fifth_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    /** The Sixth Light's mode (see ADRIFT_TEST_SIXTH): when it began, its ticks and step, and where her things are. */
    private static int sixthAt = -1, sixthTicks, sixthStep, sixthStepAt;
    /** Her signs (three x, z), the grotto's mouth (x, z), the buried cottage (x, z), the boats (x, z); and her number. */
    private static int[] sixthPlaces;
    private static String sixthCode, sixthRead = "";
    private static BlockPos digging;

    private static boolean debris(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(net.minecraft.world.level.block.Blocks.DIRT) || state.is(net.minecraft.world.level.block.Blocks.COARSE_DIRT)
                || state.is(net.minecraft.world.level.block.Blocks.ROOTED_DIRT) || state.is(net.minecraft.world.level.block.Blocks.COBBLESTONE);
    }

    /** The highest block of the slipped earth in a column of the light, or null. */
    private static BlockPos slipTop(Minecraft mc, int dx, int dz) {
        for (int y = lighthouse[2] + 40; y > lighthouse[2]; y--) {
            BlockPos pos = new BlockPos(lighthouse[0] + dx, y, lighthouse[1] + dz);
            if (debris(mc.level.getBlockState(pos))) return pos;
        }
        return null;
    }

    private static void sixthLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 5 0 300");
            command("adrifttest sixthlight");
        }
        if (lighthouse == null || sixthPlaces == null) {
            if (since > 2 && waited++ < 1500) clockHeld = true;
            if (waited == 1500) log("the Sixth Light wasn't built");
            sixthStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - sixthStepAt;
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5);
        Vec3 vault = lightAt(7.5, floor + 0.5, 1.5);
        Vec3 lock = lightAt(7.5, floor + 1.5, 1.5);
        switch (sixthStep) {
            case 0 -> {
                // Nell's note, on the lectern in her cottage.
                if (t == 1) tp(lightAt(6.5, floor, 2.5));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(5.5, floor + 0.7, 2.5));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String note = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen screen) {
                        var book = screen.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        note = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Sixth: the note on Nell's lectern: screen " + screenName(mc) + ", " + note);
                    player.closeContainer();
                    sixthStep++;
                    sixthStepAt = since;
                }
            }
            case 1 -> {
                // Her spade, in the shed by the glasshouse.
                Vec3 chest = lightAt(-9 + 0.5, dev.adrift.world.StoryIsland.SUMMIT + 1.5, -5 + 0.5);
                if (t == 1) tp(chest.add(1, -0.5, 0));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, chest);
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    log("the Sixth: the shed's chest: " + loot(mc, player));
                    player.closeContainer();
                    sixthStep++;
                    sixthStepAt = since;
                }
            }
            case 2 -> {
                // The slips: the grotto's mouth and the old cottage under earth, and a spadeful dug from each.
                int[][] spots = {{sixthPlaces[6], sixthPlaces[7]}, {sixthPlaces[8], sixthPlaces[9]}};
                int spot = t / 50, within = t % 50;
                if (spot >= spots.length) {
                    sixthStep++;
                    sixthStepAt = since;
                    return;
                }
                BlockPos top = slipTop(mc, spots[spot][0], spots[spot][1]);
                if (within == 1) {
                    int earth = 0;
                    for (BlockPos near : BlockPos.betweenClosed(BlockPos.containing(lightAt(spots[spot][0] - 2, 0, spots[spot][1] - 2)),
                            BlockPos.containing(lightAt(spots[spot][0] + 2, 40, spots[spot][1] + 2)))) {
                        if (debris(mc.level.getBlockState(near))) earth++;
                    }
                    log("the Sixth: " + (spot == 0 ? "the grotto's mouth" : "the old cottage") + ": slipped earth round it " + earth + " blocks");
                    if (top == null) return;
                    tp(Vec3.atBottomCenterOf(top).add(0, 1, 2));
                    // The spade into the hotbar from wherever the chest's shift-click put it.
                    int slot = player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SHOVEL));
                    if (slot >= 9) click(mc, player, slot, 6, net.minecraft.world.inventory.ContainerInput.SWAP);
                }
                if (within == 3) holding(player, net.minecraft.world.item.Items.IRON_SHOVEL);
                if (top != null && within == 5) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(top));
                if (within == 6) {
                    digging = mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit ? hit.getBlockPos() : null;
                    log("the Sixth: digging at " + (digging == null ? String.valueOf(mc.hitResult) : mc.level.getBlockState(digging) + " "
                            + (digging.getY() - lighthouse[2]) + " up") + " with " + player.getMainHandItem());
                    KeyMapping.click(mc.options.keyAttack.getKey());
                    mc.options.keyAttack.setDown(true);
                }
                if (within == 40) {
                    mc.options.keyAttack.setDown(false);
                    log("the Sixth: dug with the spade: the block dug at is now " + (digging == null ? "none" : mc.level.getBlockState(digging)));
                }
            }
            case 3 -> {
                // Her three figures, read off the signs where she scratched them.
                if (t == 2) {
                    StringBuilder read = new StringBuilder();
                    for (int i = 0; i < 3; i++) {
                        BlockPos sign = findDeep(mc, sixthPlaces[i * 2], sixthPlaces[i * 2 + 1], net.minecraft.world.level.block.Blocks.SPRUCE_SIGN);
                        read.append(sign != null && mc.level.getBlockEntity(sign) instanceof net.minecraft.world.level.block.entity.SignBlockEntity entity
                                ? entity.getFrontText().getMessage(1, false).getString() : "?");
                    }
                    sixthRead = read.toString();
                    log("the Sixth: the figures read " + sixthRead + " (her number " + sixthCode + ")");
                }
                if (t == 4) {
                    sixthStep++;
                    sixthStepAt = since;
                }
            }
            case 4 -> {
                // The lens.
                if (t == 1) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                }
                if (t == 4) {
                    select(player, 0);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 6) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 14) {
                    log("the Sixth: the lamp, the lens set: " + at(mc, lamp));
                    sixthStep++;
                    sixthStepAt = since;
                }
            }
            case 5 -> {
                // The lock over her vault: the handle tried at nought, then the figures set and the handle pulled.
                if (t == 1) {
                    tp(lightAt(6.5, floor, 2.5));
                    command("item replace entity @s hotbar.5 with air");
                    select(player, 5);
                }
                if (t == 5) player.lookAt(EntityAnchorArgument.Anchor.EYES, lock);
                if (t == 7) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 14) {
                    if (!sixthCode.equals("000")) mc.gameMode.handleInventoryButtonClick(player.containerMenu.containerId, dev.adrift.story.CombinationLockMenu.HANDLE);
                }
                if (t == 22) {
                    log("the Sixth: the lock's handle pulled at 000: the vault " + at(mc, vault) + "; screen " + screenName(mc));
                    if (!(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)) {
                        player.lookAt(EntityAnchorArgument.Anchor.EYES, lock);
                        KeyMapping.click(mc.options.keyUse.getKey());
                    }
                }
                if (t == 30) {
                    String code = sixthRead.matches("\\d{3}") ? sixthRead : sixthCode;
                    for (int dial = 0; dial < 3; dial++) {
                        for (int k = 0; k < code.charAt(dial) - '0'; k++) mc.gameMode.handleInventoryButtonClick(player.containerMenu.containerId, dial);
                    }
                }
                if (t == 36) mc.gameMode.handleInventoryButtonClick(player.containerMenu.containerId, dev.adrift.story.CombinationLockMenu.HANDLE);
                if (t == 44) {
                    log("the Sixth: the figures set on the lock and the handle pulled: the vault " + at(mc, vault));
                    player.closeContainer();
                    command("gamemode spectator");
                    sixthStep++;
                    sixthStepAt = since;
                }
            }
            case 6 -> {
                java.util.List<View> views = java.util.List.of(
                        new View("overview", -70, 50, -70, 0, 6, 0),
                        new View("the_glasshouse", -2, base + 3, 6, -8, base, -1),
                        new View("the_garden", sixthPlaces[12] * 1.7, 22, sixthPlaces[13] * 1.7, sixthPlaces[12], 10, sixthPlaces[13]),
                        new View("the_grotto_slip", sixthPlaces[6] * 1.6, 14, sixthPlaces[7] * 1.6, sixthPlaces[6], 8, sixthPlaces[7]),
                        new View("the_buried_cottage", sixthPlaces[8] + 8, 16, sixthPlaces[9] + 8, sixthPlaces[8], 8, sixthPlaces[9]),
                        new View("the_boats", sixthPlaces[10] + 7, 5, sixthPlaces[11] + 7, sixthPlaces[10], 1, sixthPlaces[11]),
                        new View("nells_cottage", -6, base + 4, -12, 6, base + 2, 0),
                        new View("inside_nells_cottage", 5.5, base + 0.8, 1.6, 7, base + 0.9, 0));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("57_sixth_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    /** The Ninth Light's mode (see ADRIFT_TEST_NINTH): when it began, its ticks and step, and where her things are. */
    private static int ninthAt = -1, ninthTicks, ninthStep, ninthStepAt;
    private static boolean ninthArrived;
    private static final java.util.Map<String, int[]> ninthPlaces = new java.util.HashMap<>();
    private static final java.util.List<int[]> ninthWay = new java.util.ArrayList<>();

    private static void ninthLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 8 0 300");
            command("adrifttest ninthlight");
        }
        if (lighthouse == null || ninthWay.isEmpty()) {
            if (since > 2 && waited++ < 1500) clockHeld = true;
            if (waited == 1500) log("the Ninth Light wasn't built");
            ninthStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - ninthStepAt;
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5), vault = lightAt(7.5, floor + 0.5, 1.5);
        if (!ninthArrived) {
            // Onto the hill's top first, and a while for the island's chunks to reach the game (it was built out of sight).
            if (t == 1) tp(lightAt(2.5, dev.adrift.world.StoryIsland.SUMMIT + 1, 6.5));
            if (t == 100) {
                ninthArrived = true;
                ninthStepAt = since;
            }
            return;
        }
        switch (ninthStep) {
            case 0 -> {
                // Her note on its lectern at the boatyard shed's open front.
                int[] note = ninthPlaces.get("note");
                BlockPos lectern = findIn(mc, note[0], note[1], net.minecraft.world.level.block.Blocks.LECTERN);
                if (lectern == null) {
                    log("the Ninth: no lectern at the boatyard at " + note[0] + "," + note[1]);
                    ninthStep++;
                    ninthStepAt = since;
                    return;
                }
                var facing = mc.level.getBlockState(lectern).getValue(net.minecraft.world.level.block.LecternBlock.FACING);
                if (t == 1) tp(Vec3.atBottomCenterOf(lectern).add(facing.getStepX() * 1.3, 0, facing.getStepZ() * 1.3));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lectern).add(0, 0.3, 0));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String text = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen screen) {
                        var book = screen.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        text = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Ninth: her note at the boatyard: screen " + screenName(mc) + ", " + text);
                    player.closeContainer();
                    ninthStep++;
                    ninthStepAt = since;
                }
            }
            case 1 -> {
                // Her chest at the head of the long hall: the logbook (from down the hall, between the barrel and the table
                // that flank it).
                int[] chest = ninthPlaces.get("chest"), hall = ninthPlaces.get("hall");
                double toward = Math.hypot(chest[0] - hall[0], chest[1] - hall[1]);
                String took = openAndTake(mc, player, chest, net.minecraft.world.level.block.Blocks.CHEST,
                        lightAt(chest[0] + 0.5 - (chest[0] - hall[0]) / toward * 1.3, 0, chest[1] + 0.5 - (chest[1] - hall[1]) / toward * 1.3), t);
                if (took != null) {
                    log("the Ninth: her chest in the long hall: " + took);
                    ninthStep++;
                    ninthStepAt = since;
                }
            }
            case 2 -> {
                // Across her pond: first a stone off her way (it sinks, and the player's washed back to the south bank), then
                // her way stone by stone, and onto the far bank's.
                int[] first = ninthWay.get(0);
                int wrongX = dev.adrift.world.Lighthouses.POND_X0;
                for (int column = dev.adrift.world.Lighthouses.POND_X0; column <= dev.adrift.world.Lighthouses.POND_X1; column++) {
                    int c = column;
                    if (ninthWay.stream().noneMatch(stone -> stone[0] == c && stone[1] == first[1])) {
                        wrongX = column;
                        break;
                    }
                }
                BlockPos wrong = findIn(mc, wrongX, first[1], dev.adrift.registry.ModRegistry.STEPPING_STONE.get());
                if (t == 1) tp(lightAt(wrongX + 0.5, floor + 0.6, first[1] + 0.5));
                if (t == 12) log("the Ninth: a stone off her way stepped on: " + (wrong == null ? "none" : mc.level.getBlockState(wrong)));
                if (t == 50) log("the Ninth: washed back to " + String.format(java.util.Locale.ROOT, "%.1f, %.1f up, %.1f", player.getX() - lighthouse[0],
                        player.getY() - lighthouse[2], player.getZ() - lighthouse[1]) + "; the vault " + at(mc, vault));
                int step = (t - 60) / 12;
                if (t >= 60 && (t - 60) % 12 == 0 && step < ninthWay.size()) {
                    int[] stone = ninthWay.get(step);
                    tp(lightAt(stone[0] + 0.5, floor + 0.6, stone[1] + 0.5));
                }
                if (t == 60 + ninthWay.size() * 12 + 20) {
                    int held = 0;
                    for (int[] stone : ninthWay) {
                        BlockPos at = findIn(mc, stone[0], stone[1], dev.adrift.registry.ModRegistry.STEPPING_STONE.get());
                        if (at != null && !mc.level.getBlockState(at).getValue(dev.adrift.story.SteppingStoneBlock.SUNK)) held++;
                    }
                    log("the Ninth: across by her way, " + held + " of " + ninthWay.size() + " stones held, standing " + String.format(java.util.Locale.ROOT, "%.1f, %.1f up, %.1f",
                            player.getX() - lighthouse[0], player.getY() - lighthouse[2], player.getZ() - lighthouse[1]) + ": the vault " + at(mc, vault));
                    ninthStep++;
                    ninthStepAt = since;
                }
            }
            case 3 -> {
                // The last lens, in the last lamp.
                if (t == 1) {
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                    tp(lightAt(0.5, base + 17, -0.5));
                }
                if (t == 4) select(player, 0);
                if (t == 6) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    log("the Ninth: the lamp, the lens set: " + at(mc, lamp));
                    command("gamemode spectator");
                    ninthStep++;
                    ninthStepAt = since;
                }
            }
            case 4 -> {
                int[] shore = ninthPlaces.get("shore"), chest = ninthPlaces.get("chest"), note = ninthPlaces.get("note");
                double tents = Math.atan2(shore[1], shore[0]) + Math.PI + 1.4;
                java.util.List<View> views = java.util.List.of(
                        new View("overview", 75, 45, 75, 0, 4, 0),
                        new View("the_boatyard", shore[0] * 1.5 + 6, 8, shore[1] * 1.5 + 6, shore[0], 2, shore[1]),
                        new View("the_shed", (note[0] + shore[0]) * 0.5 + 2, 8, (note[1] + shore[1]) * 0.5 + 2, note[0], 5, note[1]),
                        new View("the_camp", Math.cos(tents) * 47, 12, Math.sin(tents) * 47, Math.cos(tents) * 28, 6, Math.sin(tents) * 28),
                        new View("the_long_hall", chest[0] * 1.55, 11, chest[1] * 1.55, chest[0] * 0.8, 6, chest[1] * 0.8),
                        new View("the_pond", -8, floor + 6, 9, -8, floor - 1, 0));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("60_ninth_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    /** The Eighth Light's mode (see ADRIFT_TEST_EIGHTH): when it began, its ticks and step, and where her things are. */
    private static int eighthAt = -1, eighthTicks, eighthStep, eighthStepAt, eighthTries;
    private static final java.util.Map<String, int[]> eighthPlaces = new java.util.HashMap<>();
    private static final java.util.List<Integer> eighthAsked = new java.util.ArrayList<>();
    private static net.minecraft.core.Direction eighthOut;
    private static Vec3 eighthLast;
    private static net.minecraft.world.entity.Entity eighthTarget;
    private static int eighthFelledAt;
    private static boolean eighthArrived;
    private static final net.minecraft.world.item.Item[] TITHE_ITEMS = {net.minecraft.world.item.Items.WHITE_WOOL, net.minecraft.world.item.Items.FEATHER,
            net.minecraft.world.item.Items.EGG, net.minecraft.world.item.Items.PORKCHOP, net.minecraft.world.item.Items.COD, net.minecraft.world.item.Items.KELP};

    /** How many of an item the player carries. */
    private static int carried(LocalPlayer player, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            var stack = player.getInventory().getItem(slot);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    /** Puts an item the player carries into a hotbar slot and selects it (false if they carry none). */
    private static boolean inHand(Minecraft mc, LocalPlayer player, net.minecraft.world.item.Item item, int hotbar) {
        if (holding(player, item)) return true;
        int slot = menuSlot(player, stack -> stack.is(item));
        if (slot < 0) return false;
        click(mc, player, slot, hotbar, net.minecraft.world.inventory.ContainerInput.SWAP);
        select(player, hotbar);
        return true;
    }

    /** The nearest living animal of a kind to an offset from the light, within 16 blocks. */
    private static net.minecraft.world.entity.Entity nearestAnimal(Minecraft mc, Class<? extends net.minecraft.world.entity.Entity> kind, int[] at) {
        Vec3 from = lightAt(at[0] + 0.5, 6, at[1] + 0.5);
        net.minecraft.world.entity.Entity best = null;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!kind.isInstance(entity) || !entity.isAlive()) continue;
            if (Math.abs(entity.getX() - from.x) > 16 || Math.abs(entity.getZ() - from.z) > 16) continue;
            if (best == null || entity.distanceToSqr(from) < best.distanceToSqr(from)) best = entity;
        }
        return best;
    }

    /** Goes to the nearest dropped item of a kind within 8 blocks of a place, to pick it up (false if there's none). */
    private static boolean toDropped(Minecraft mc, Vec3 near, net.minecraft.world.item.Item item) {
        net.minecraft.world.entity.item.ItemEntity best = null;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity drop && drop.getItem().is(item) && drop.distanceToSqr(near) < 64
                    && (best == null || drop.distanceToSqr(near) < best.distanceToSqr(near))) best = drop;
        }
        if (best == null) return false;
        tp(best.position());
        return true;
    }

    /** Opens a container block in a column of the light from beside it, and takes what's in it (over 16 ticks). */
    private static String openAndTake(Minecraft mc, LocalPlayer player, int[] column, net.minecraft.world.level.block.Block block, Vec3 stand, int t) {
        BlockPos at = findIn(mc, column[0], column[1], block);
        if (at == null) return t == 16 ? "no " + block + " at " + column[0] + "," + column[1] : null;
        if (t == 1) tp(stand == null ? Vec3.atBottomCenterOf(at).add(1.2, 0, 0) : stand.add(0, at.getY() - stand.y, 0));
        if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(at));
        if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
        if (t == 16) {
            String took = loot(mc, player);
            player.closeContainer();
            return took;
        }
        return null;
    }

    private static void eighthLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 7 0 300");
            command("adrifttest eighthlight");
        }
        if (lighthouse == null || eighthOut == null) {
            if (since > 2 && waited++ < 1500) clockHeld = true;
            if (waited == 1500) log("the Eighth Light wasn't built");
            eighthStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - eighthStepAt;
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5), vault = lightAt(7.5, floor + 0.5, 1.5);
        if (!eighthArrived) {
            // Onto the tor's top first, and a while for the island's chunks to reach the game (it was built out of sight).
            if (t == 1) tp(lightAt(-5.5, dev.adrift.world.StoryIsland.SUMMIT + 1, 5.5));
            if (t == 100) {
                eighthArrived = true;
                eighthStepAt = since;
            }
            return;
        }
        switch (eighthStep) {
            case 0 -> {
                // Her note on its lectern inside the barn's door.
                int[] note = eighthPlaces.get("note");
                BlockPos lectern = findIn(mc, note[0], note[1], net.minecraft.world.level.block.Blocks.LECTERN);
                if (lectern == null) {
                    log("the Eighth: no lectern in the barn at " + note[0] + "," + note[1]);
                    eighthStep++;
                    eighthStepAt = since;
                    return;
                }
                var facing = mc.level.getBlockState(lectern).getValue(net.minecraft.world.level.block.LecternBlock.FACING);
                if (t == 1) tp(Vec3.atBottomCenterOf(lectern).add(facing.getStepX() * 1.3, 0, facing.getStepZ() * 1.3));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(lectern).add(0, 0.3, 0));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String text = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen screen) {
                        var book = screen.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        text = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Eighth: her note in the barn: screen " + screenName(mc) + ", " + text);
                    player.closeContainer();
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 1, 2, 3 -> {
                // The barn's tools barrel, the hen house's nest box, the net shed's barrel.
                String[] what = {"the barn's tools barrel", "the hen house's nest box", "the net shed's barrel"};
                int[] column = eighthPlaces.get(eighthStep == 1 ? "tools" : eighthStep == 2 ? "nest" : "barrel");
                int[] middle = eighthStep == 2 ? eighthPlaces.get("coop") : null;
                Vec3 stand = null;
                if (eighthStep == 1) {
                    net.minecraft.core.Direction in = dev.adrift.world.EighthLight.toward(Math.atan2(-column[1], -column[0]));
                    stand = lightAt(column[0] + 0.5 + in.getStepX() * 1.5, 0, column[1] + 0.5 + in.getStepZ() * 1.5);
                } else if (eighthStep == 2) {
                    stand = lightAt(middle[0] + 0.5, 0, middle[1] + 0.5);
                } else {
                    stand = lightAt(column[0] + 0.5 + eighthOut.getStepX() * 1.2, 0, column[1] + 0.5 + eighthOut.getStepZ() * 1.2);
                }
                String took = openAndTake(mc, player, column, net.minecraft.world.level.block.Blocks.BARREL, stand, t);
                if (took != null) {
                    log("the Eighth: " + what[eighthStep - 1] + ": " + took);
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 4 -> {
                // A sheep shorn in the pasture with her shears, and its wool picked up.
                if (t == 1) eighthTarget = nearestAnimal(mc, net.minecraft.world.entity.animal.sheep.Sheep.class, eighthPlaces.get("pasture"));
                var sheep = eighthTarget;
                if (t == 1) log("the Eighth: the pasture's sheep: " + (sheep == null ? "none" : "one at " + sheep.blockPosition()));
                if (sheep == null) {
                    eighthStep++;
                    eighthStepAt = since;
                    return;
                }
                if (t == 2) {
                    inHand(mc, player, net.minecraft.world.item.Items.SHEARS, 1);
                    tp(sheep.position().add(1.3, 0, 0.3));
                }
                if (t >= 6 && t <= 10) player.lookAt(EntityAnchorArgument.Anchor.EYES, sheep.getBoundingBox().getCenter());
                if (t == 10) {
                    log("the Eighth: shearing " + (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit ? hit.getEntity().getType().toShortString() : String.valueOf(mc.hitResult))
                            + " with " + player.getMainHandItem());
                    KeyMapping.click(mc.options.keyUse.getKey());
                    eighthLast = sheep.position();
                }
                if (t == 30) toDropped(mc, eighthLast, net.minecraft.world.item.Items.WHITE_WOOL);
                if (t == 50) {
                    log("the Eighth: shorn: the sheep sheared " + (sheep instanceof net.minecraft.world.entity.animal.sheep.Sheep s && s.isSheared()) + ", white wool carried "
                            + carried(player, net.minecraft.world.item.Items.WHITE_WOOL));
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 5 -> {
                // A pig in the pen, felled with her axe, its porkchop picked up.
                if (t == 1) {
                    eighthTries = 0;
                    eighthFelledAt = -1;
                    eighthTarget = nearestAnimal(mc, net.minecraft.world.entity.animal.pig.Pig.class, eighthPlaces.get("pen"));
                    inHand(mc, player, net.minecraft.world.item.Items.IRON_AXE, 2);
                    log("the Eighth: the pen's pigs: " + (eighthTarget == null ? "none" : "one at " + eighthTarget.blockPosition()));
                }
                var pig = eighthTarget;
                if (pig == null) {
                    eighthStep++;
                    eighthStepAt = since;
                    return;
                }
                boolean dead = !pig.isAlive() || pig.isRemoved();
                if (!dead && t < 200) {
                    eighthLast = pig.position();
                    if (t % 20 == 2) tp(pig.position().add(1.3, 0, 0.3));
                    if (t % 20 >= 6 && t % 20 <= 10) player.lookAt(EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
                    if (t % 20 == 10) {
                        KeyMapping.click(mc.options.keyAttack.getKey());
                        eighthTries++;
                    }
                    return;
                }
                if (eighthFelledAt < 0) {
                    eighthFelledAt = t;
                    log("the Eighth: the pig " + (dead ? "felled" : "still standing") + " after " + eighthTries + " blows with " + player.getMainHandItem());
                }
                if (t == eighthFelledAt + 15) toDropped(mc, eighthLast, net.minecraft.world.item.Items.PORKCHOP);
                if (t == eighthFelledAt + 40) {
                    log("the Eighth: porkchop carried " + carried(player, net.minecraft.world.item.Items.PORKCHOP));
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 6 -> {
                // Kelp cut in the cove off the jetty and picked up.
                int[] jetty = eighthPlaces.get("jetty");
                if (t == 1) {
                    eighthLast = null;
                    net.minecraft.core.Direction side = eighthOut.getClockWise();
                    for (int k = 3; k <= 16 && eighthLast == null; k++) {
                        for (int w = -8; w <= 8 && eighthLast == null; w++) {
                            int px = jetty[0] + eighthOut.getStepX() * k + side.getStepX() * w, pz = jetty[1] + eighthOut.getStepZ() * k + side.getStepZ() * w;
                            BlockPos kelp = findIn(mc, px, pz, net.minecraft.world.level.block.Blocks.KELP);
                            if (kelp != null) eighthLast = Vec3.atCenterOf(kelp);
                        }
                    }
                    log("the Eighth: kelp in the cove: " + (eighthLast == null ? "none" : "a plant's top " + (int) Math.floor(eighthLast.y - lighthouse[2]) + " up"));
                    if (eighthLast != null) tp(eighthLast.add(1.2, -0.8, 0));
                }
                if (eighthLast == null) {
                    eighthStep++;
                    eighthStepAt = since;
                    return;
                }
                if (t == 6) {
                    select(player, 3);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, eighthLast);
                }
                if (t == 8) KeyMapping.click(mc.options.keyAttack.getKey());
                if (t == 30) toDropped(mc, eighthLast, net.minecraft.world.item.Items.KELP);
                if (t == 50) {
                    log("the Eighth: kelp carried " + carried(player, net.minecraft.world.item.Items.KELP));
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 7 -> {
                // Up the stair from the fields onto the tor's top.
                if (t == 1) {
                    Vec3 foot = lightAt(eighthOut.getStepX() * 31 + 0.5, 0, eighthOut.getStepZ() * 31 + 0.5);
                    int y = lighthouse[2];
                    while (y < lighthouse[2] + 30 && !mc.level.getBlockState(BlockPos.containing(foot.x, y, foot.z)).isAir()) y++;
                    tp(new Vec3(foot.x, y, foot.z));
                }
                if (t == 6) {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(0.5, player.getY() - lighthouse[2] + 1.6, 0.5));
                    mc.options.keyUp.setDown(true);
                }
                if (t > 6) player.setYRot(eighthOut.getOpposite().toYRot());
                if (t > 6 && (player.getY() - lighthouse[2] >= dev.adrift.world.StoryIsland.SUMMIT + 0.9 && player.onGround() || t > 400)) {
                    mc.options.keyUp.setDown(false);
                    log("the Eighth: up the stair from the fields: " + String.format(java.util.Locale.ROOT, "%.1f", player.getY() - lighthouse[2]) + " up after " + (t - 6) + " ticks");
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 8 -> {
                // Her chest in the farmhouse, the logbook.
                String took = openAndTake(mc, player, new int[] {7, -1}, net.minecraft.world.level.block.Blocks.CHEST, lightAt(6.5, floor, -0.5), t);
                if (took != null) {
                    log("the Eighth: her chest: " + took);
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 9 -> {
                // The tithe hung: two of what Maren asked and one she didn't (the vault stays locked), then the wrong one
                // knocked out and the last she asked for hung in its place (it opens).
                java.util.List<net.minecraft.world.entity.decoration.ItemFrame> frames = new java.util.ArrayList<>();
                for (int[] spot : dev.adrift.world.Lighthouses.FRAMES) {
                    for (var entity : mc.level.entitiesForRendering()) {
                        if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame && frame.blockPosition().equals(BlockPos.containing(lightAt(spot[0] + 0.5, floor + 1.5, spot[1] + 0.5)))) frames.add(frame);
                    }
                }
                if (t == 1) {
                    StringBuilder held = new StringBuilder();
                    for (var item : TITHE_ITEMS) held.append(' ').append(carried(player, item));
                    log("the Eighth: frames in the farmhouse " + frames.size() + "; asked " + eighthAsked + "; carrying of the six kinds" + held);
                }
                if (frames.size() < 3 || eighthAsked.size() < 3) {
                    eighthStep++;
                    eighthStepAt = since;
                    return;
                }
                int wrong = -1;
                for (int kind = 0; kind < TITHE_ITEMS.length; kind++) {
                    if (eighthAsked.contains(kind)) continue;
                    if (wrong < 0 || carried(player, TITHE_ITEMS[kind]) > 0 && carried(player, TITHE_ITEMS[wrong]) == 0) wrong = kind;
                }
                int[] hang = {eighthAsked.get(0), eighthAsked.get(1), wrong};
                Vec3 stand = lightAt(5.5, floor, 0.5);
                for (int i = 0; i < 3; i++) {
                    int at = 2 + i * 12;
                    if (t == at) {
                        tp(stand);
                        inHand(mc, player, TITHE_ITEMS[hang[i]], 4);
                    }
                    if (t == at + 5) player.lookAt(EntityAnchorArgument.Anchor.EYES, frames.get(i).position());
                    if (t == at + 7) KeyMapping.click(mc.options.keyUse.getKey());
                }
                if (t == 60) log("the Eighth: hung " + frames.get(0).getItem().getItem() + ", " + frames.get(1).getItem().getItem() + " and (wrong) "
                        + frames.get(2).getItem().getItem() + ": the vault " + at(mc, vault));
                if (t == 62) player.lookAt(EntityAnchorArgument.Anchor.EYES, frames.get(2).position());
                if (t == 64) KeyMapping.click(mc.options.keyAttack.getKey());
                if (t == 76) {
                    log("the Eighth: the wrong one knocked out of its frame: " + frames.get(2).getItem());
                    inHand(mc, player, TITHE_ITEMS[eighthAsked.get(2)], 4);
                }
                if (t == 80) player.lookAt(EntityAnchorArgument.Anchor.EYES, frames.get(2).position());
                if (t == 82) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 110) {
                    log("the Eighth: the last she asked for hung, " + frames.get(2).getItem().getItem() + ": the vault " + at(mc, vault));
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 10 -> {
                // The lens, from the top of the ladder (put back there just before, as a player on it slides down).
                if (t == 1) {
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                    tp(lightAt(0.5, base + 17, -0.5));
                }
                if (t == 4) select(player, 0);
                if (t == 6) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 8) {
                    log("the Eighth: setting the lens with " + player.getMainHandItem() + " at "
                            + (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit ? mc.level.getBlockState(hit.getBlockPos()).getBlock().toString() : String.valueOf(mc.hitResult)));
                    KeyMapping.click(mc.options.keyUse.getKey());
                }
                if (t == 16) {
                    log("the Eighth: the lamp, the lens set: " + at(mc, lamp));
                    command("gamemode spectator");
                    eighthStep++;
                    eighthStepAt = since;
                }
            }
            case 11 -> {
                int[] jetty = eighthPlaces.get("jetty"), pasture = eighthPlaces.get("pasture"), pen = eighthPlaces.get("pen"), coop = eighthPlaces.get("coop");
                int[] note = eighthPlaces.get("note");
                java.util.List<View> views = java.util.List.of(
                        new View("overview", 75, 45, 75, 0, 4, 0),
                        new View("the_landing", jetty[0] * 1.6 + 4, 5, jetty[1] * 1.6 + 4, 0, 12, 0),
                        new View("the_barn", note[0] * 0.72, 19, note[1] * 0.72, note[0] * 1.1, 7, note[1] * 1.1),
                        new View("the_pasture", pasture[0] * 0.6, 14, pasture[1] * 0.6, pasture[0], 5, pasture[1]),
                        new View("the_pen", pen[0] * 1.5, 13, pen[1] * 1.5, pen[0], 6, pen[1]),
                        new View("the_hen_house", coop[0] * 1.45, 12, coop[1] * 1.45, coop[0] * 0.9, 6, coop[1] * 0.9),
                        new View("the_stair", eighthOut.getStepX() * 34 + 4, 10, eighthOut.getStepZ() * 34 + 4, 0, 18, 0),
                        new View("the_tithe", 5.5, floor + 1.6, 1.3, 5.8, floor + 1.3, -1.5));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("59_eighth_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    /** The Seventh Light's mode (see ADRIFT_TEST_SEVENTH): when it began, its ticks and step, and where her things are. */
    private static int seventhAt = -1, seventhTicks, seventhStep, seventhStepAt, climbStart;
    /** The ladder (x, z), the lower room's locker (x, up, z) and middle (x, z); the way out from the cliff; her vanes (x, z, light, bearing). */
    private static int[] seventhPlaces;
    private static net.minecraft.core.Direction seventhOut;
    private static final java.util.List<int[]> seventhVanes = new java.util.ArrayList<>();
    private static final java.util.Map<String, Integer> sighted = new java.util.HashMap<>();
    private static java.util.List<Integer> vaneWants;
    private static int vaneIndex, vaneAt, vaneClicks;

    private static void seventhLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 6 0 300");
            command("adrifttest seventhlight");
        }
        if (lighthouse == null || seventhPlaces == null) {
            if (since > 2 && waited++ < 1500) clockHeld = true;
            if (waited == 1500) log("the Seventh Light wasn't built");
            seventhStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - seventhStepAt;
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5);
        Vec3 vault = lightAt(7.5, floor + 0.5, 1.5);
        switch (seventhStep) {
            case 0 -> {
                // Off the reef and up the ladder: standing on the landing's stage, walking into the ladder, climbing.
                Vec3 stage = lightAt(seventhPlaces[0] + 0.5 + seventhOut.getStepX(), 1, seventhPlaces[1] + 0.5 + seventhOut.getStepZ());
                if (t == 1) tp(stage);
                if (t == 6) {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(seventhPlaces[0] + 0.5 - seventhOut.getStepX(), 3, seventhPlaces[1] + 0.5 - seventhOut.getStepZ()));
                    mc.options.keyUp.setDown(true);
                    climbStart = t;
                }
                if (t == 20) log("the Seventh: at the ladder's foot, " + String.format(java.util.Locale.ROOT, "%.1f", player.getY() - lighthouse[2]) + " up, on a ladder " + player.onClimbable());
                if (t > 20 && (player.onGround() && player.getY() - lighthouse[2] > 15 || t > 500)) {
                    mc.options.keyUp.setDown(false);
                    log("the Seventh: up the ladder from the landing: on the stack's top " + player.onGround() + ", "
                            + String.format(java.util.Locale.ROOT, "%.1f", player.getY() - lighthouse[2]) + " up after " + (t - climbStart) + " ticks");
                    seventhStep++;
                    seventhStepAt = since;
                }
            }
            case 1 -> {
                // Arlo's note, on the gallery by his bed.
                if (t == 1) tp(lightAt(2.5, base + 17, -0.5));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(2.5, base + 17.7, 1.5));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String note = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen screen) {
                        var book = screen.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        note = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Seventh: the note on the gallery: screen " + screenName(mc) + ", " + note + "; his bed " + at(mc, lightAt(-1.5, base + 17.5, 0.5)));
                    player.closeContainer();
                    seventhStep++;
                    seventhStepAt = since;
                }
            }
            case 2 -> {
                // Down in the flooded lower room, the locker and his sighting book.
                Vec3 locker = lightAt(seventhPlaces[2] + 0.5, seventhPlaces[3] + 0.5, seventhPlaces[4] + 0.5);
                if (t == 1) tp(lightAt(seventhPlaces[5] + 0.5, seventhPlaces[3], seventhPlaces[6] + 0.5));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, locker);
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String bookText = "";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                        for (var slot : screen.getMenu().slots) {
                            var book = slot.getItem().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                            if (book != null && book.title().raw().equals("Sighting Book")) {
                                for (var page : book.pages()) bookText += page.raw().getString() + "\n";
                            }
                        }
                    }
                    var lines = java.util.regex.Pattern.compile("(The \\w+ Light): [a-z-]+ \\((\\d+)\\)").matcher(bookText);
                    while (lines.find()) sighted.put(lines.group(1), Integer.parseInt(lines.group(2)));
                    int rungs = 0;
                    for (int y = 1; y < floor - 1; y++) if (at(mc, lightAt(7.5, y + 0.5, -1.5)).is(net.minecraft.world.level.block.Blocks.LADDER)) rungs++;
                    log("the Seventh: the shaft from the hut's hatch (" + at(mc, lightAt(7.5, floor - 0.5, -1.5)).getBlock() + "): " + rungs + " rungs of " + (floor - 2)
                            + "; the lower room's locker, " + -seventhPlaces[3] + " under the water: " + loot(mc, player) + "; the sighting book's bearings " + sighted);
                    player.closeContainer();
                    seventhStep++;
                    seventhStepAt = since;
                }
            }
            case 3 -> {
                // The lens.
                if (t == 1) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                }
                if (t == 4) {
                    select(player, 0);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 6) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 14) {
                    log("the Seventh: the lamp, the lens set: " + at(mc, lamp));
                    // Each vane's turns: from where it points round to the eighth nearest its light's bearing in the book.
                    vaneWants = new java.util.ArrayList<>();
                    StringBuilder check = new StringBuilder();
                    for (int[] vane : seventhVanes) {
                        String name = dev.adrift.world.Lighthouses.name(vane[2]);
                        name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
                        Integer bearing = sighted.get(name);
                        check.append(' ').append(name).append(" book ").append(bearing).append(" puzzle ").append(vane[3]);
                        BlockPos pos = findIn(mc, vane[0], vane[1], dev.adrift.registry.ModRegistry.SIGHTING_VANE.get());
                        int now = pos == null ? 0 : mc.level.getBlockState(pos).getValue(dev.adrift.story.SightingVaneBlock.POINT);
                        int want = Math.round((bearing == null ? vane[3] : bearing) / 45.0F) % 8;
                        vaneWants.add(want);
                        check.append(" (pointing ").append(now * 45).append(')');
                    }
                    log("the Seventh: the named lights' bearings," + check + "; to point " + vaneWants);
                    command("item replace entity @s hotbar.5 with air");
                    seventhStep++;
                    seventhStepAt = since;
                }
            }
            case 4 -> {
                // The vanes turned, one click an eighth, each onto its light: clicked until it points where the book says.
                if (t == 1) {
                    vaneIndex = 0;
                    vaneAt = t;
                    vaneClicks = 0;
                }
                if (vaneIndex >= seventhVanes.size()) {
                    if (t - vaneAt == 10) {
                        StringBuilder points = new StringBuilder();
                        for (int[] v : seventhVanes) {
                            BlockPos pos = findIn(mc, v[0], v[1], dev.adrift.registry.ModRegistry.SIGHTING_VANE.get());
                            points.append(' ').append(pos == null ? "?" : mc.level.getBlockState(pos).getValue(dev.adrift.story.SightingVaneBlock.POINT) * 45);
                        }
                        log("the Seventh: the vanes set by the book (" + vaneClicks + " clicks), pointing" + points + ": the vault " + at(mc, vault));
                        command("gamemode spectator");
                        seventhStep++;
                        seventhStepAt = since;
                    }
                    return;
                }
                int[] v = seventhVanes.get(vaneIndex);
                BlockPos at = findIn(mc, v[0], v[1], dev.adrift.registry.ModRegistry.SIGHTING_VANE.get());
                int u = t - vaneAt;
                if (at == null) {
                    log("the Seventh: no vane at " + v[0] + "," + v[1]);
                    vaneIndex++;
                    vaneAt = t;
                    return;
                }
                if (u == 1) {
                    tp(Vec3.atBottomCenterOf(at).add(0, -1, 1.3));
                    select(player, 5);
                }
                if (u == 4) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(at));
                if (u >= 8 && u % 8 == 0) {
                    if (mc.level.getBlockState(at).getValue(dev.adrift.story.SightingVaneBlock.POINT) == vaneWants.get(vaneIndex) || u > 240) {
                        vaneIndex++;
                        vaneAt = t;
                    } else {
                        player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(at));
                        KeyMapping.click(mc.options.keyUse.getKey());
                        vaneClicks++;
                    }
                }
            }
            case 5 -> {
                int lx = seventhPlaces[0], lz = seventhPlaces[1];
                java.util.List<View> views = java.util.List.of(
                        new View("overview", 70, 45, 70, 0, 4, 0),
                        new View("the_reef", lx * 2.8, 4, lz * 2.8, 0, 14, 0),
                        new View("the_ladder", lx + seventhOut.getStepX() * 7 + 3, 6, lz + seventhOut.getStepZ() * 7 + 3, lx, 10, lz),
                        new View("the_lower_room", seventhPlaces[5] + 11, 2.5, seventhPlaces[6] + 1, seventhPlaces[5], 0, seventhPlaces[6]),
                        new View("the_gallery", 2.5, base + 18.6, 2.5, -2, base + 17.2, 0.5),
                        new View("the_vanes", -19, base + 6, 2, -6, base, 0),
                        new View("arlos_hut", -1, base + 4, -10, 6, base + 2, 0),
                        new View("in_the_lower_room", 14.5, 1.3, 0.5, 8.5, -0.5, -0.5));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("58_seventh_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    private static net.minecraft.world.level.block.state.BlockState at(Minecraft mc, Vec3 pos) {
        return mc.level.getBlockState(BlockPos.containing(pos));
    }

    /** Selects a hotbar slot holding an item (or puts the item in the last one): true if it was already carried. */
    private static boolean holding(LocalPlayer player, net.minecraft.world.item.Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                select(player, slot);
                return true;
            }
        }
        return false;
    }

    /** The inventory menu's slot holding an item, or -1. */
    private static int menuSlot(LocalPlayer player, java.util.function.Predicate<net.minecraft.world.item.ItemStack> what) {
        var menu = player.inventoryMenu;
        for (int i = 9; i <= 44; i++) if (what.test(menu.getSlot(i).getItem())) return i;
        return -1;
    }

    private static void click(Minecraft mc, LocalPlayer player, int slot, int button, net.minecraft.world.inventory.ContainerInput input) {
        mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, button, input, player);
    }

    /** Where a bell's ringer stands: beside its post, on whatever's under it there (the knoll, the quay, the drowned street). */
    private static Vec3 bellStand(Minecraft mc, BlockPos bell) {
        int y = bell.getY() - 1;
        while (y > bell.getY() - 12 && mc.level.getBlockState(new BlockPos(bell.getX(), y, bell.getZ() + 1)).getCollisionShape(mc.level, BlockPos.ZERO).isEmpty()) y--;
        return new Vec3(bell.getX() + 0.5, y + 1, bell.getZ() + 1.5);
    }

    private static void secondLight(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 1 0 300");
            command("adrifttest secondlight");
        }
        if (lighthouse == null || secondQuay == Integer.MIN_VALUE) {
            if (since > 2 && waited++ < 1200) clockHeld = true;
            if (waited == 1200) log("the Second Light wasn't built");
            secondStepAt = since;
            return;
        }
        clockHeld = true;
        int t = since - secondStepAt;
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        int[] gen = dev.adrift.world.SecondLight.generator();
        Vec3 generator = lightAt(gen[0] + 0.5, 0.5, gen[1] + 0.5);
        Vec3 lamp = lightAt(0.5, base + 17.5, 0.5);
        int engineDoor = (dev.adrift.world.SecondLight.ENGINE_Z0 + dev.adrift.world.SecondLight.ENGINE_Z1) / 2;
        Vec3 catcher = lightAt((dev.adrift.world.SecondLight.ENGINE_X0 + dev.adrift.world.SecondLight.ENGINE_X1) / 2 + 1.5, 5.5, engineDoor + 0.5);
        BlockPos locker = dev.adrift.world.SecondLightPiece.locker();
        Vec3 lockerAt = lightAt(locker.getX() + 0.5, locker.getY() + 0.5, locker.getZ() + 0.5);
        var level = mc.level;
        switch (secondStep) {
            case 0 -> {
                // Ida's note, on the lectern in her house.
                if (t == 1) tp(lightAt(6.5, floor, 2.5));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(5.5, floor + 0.7, 2.5));
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    String note = "none";
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen lectern) {
                        var book = lectern.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        note = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ", " + book.pages().size() + " pages: "
                                + book.pages().getFirst().raw().getString().replace('\n', ' ');
                    }
                    log("the Second: the note on Ida's lectern: screen " + screenName(mc) + ", " + note);
                    player.closeContainer();
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 1 -> {
                // The lens tried in the lamp before the generator runs: it stays dark.
                if (t == 1) {
                    tp(lightAt(0.5, base + 17, -0.5));
                    command("item replace entity @s hotbar.0 with adrift:lamp_lens");
                }
                if (t == 6) {
                    select(player, 0);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    log("the Second: the lamp, the lens tried before the generator runs: " + at(mc, lamp) + ", lenses left "
                            + player.getInventory().countItem(dev.adrift.registry.ModRegistry.LAMP_LENS.get()));
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 2 -> {
                // The generator tried by hand and with seawater: salted, it won't go.
                if (t == 1) {
                    tp(lightAt(gen[0] - 1.5, 0, gen[1] + 0.5));
                    command("item replace entity @s hotbar.1 with adrift:seawater_cup");
                    command("item replace entity @s hotbar.2 with air");
                }
                if (t == 6) {
                    select(player, 2);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, generator);
                }
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 12) select(player, 1);
                if (t == 14) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 22) {
                    log("the Second: the generator, tried by hand and with seawater: " + at(mc, generator) + "; the player in water " + player.isInWater());
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 3 -> {
                // Fresh water from the rain catcher on the engine house's roof: three cups.
                if (t == 1) {
                    tp(catcher.add(-1, -0.5, 0));
                    command("item replace entity @s hotbar.2 with adrift:cup 3");
                }
                if (t == 6) {
                    select(player, 2);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, catcher);
                }
                if (t == 8 || t == 14 || t == 20) {
                    holding(player, dev.adrift.registry.ModRegistry.CUP.get());
                    KeyMapping.click(mc.options.keyUse.getKey());
                }
                if (t == 28) {
                    log("the Second: the engine house's rain catcher: " + at(mc, catcher) + ", fresh cups "
                            + player.getInventory().countItem(dev.adrift.registry.ModRegistry.FRESH_WATER_CUP.get()));
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 4 -> {
                // The salt flushed out with them.
                if (t == 1) tp(lightAt(gen[0] - 1.5, 0, gen[1] + 0.5));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, generator);
                if (t == 8 || t == 14 || t == 20) {
                    holding(player, dev.adrift.registry.ModRegistry.FRESH_WATER_CUP.get());
                    KeyMapping.click(mc.options.keyUse.getKey());
                }
                if (t == 28) {
                    log("the Second: the generator, flushed three times: " + at(mc, generator) + ", fresh cups left "
                            + player.getInventory().countItem(dev.adrift.registry.ModRegistry.FRESH_WATER_CUP.get()));
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 5 -> {
                // Down through the hatch into the flooded store, and the old locker's spent cells.
                if (t == 1) tp(lockerAt.add(1, -0.5, 1));
                if (t == 6) player.lookAt(EntityAnchorArgument.Anchor.EYES, lockerAt);
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    StringBuilder held = new StringBuilder();
                    if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                        var menu = screen.getMenu();
                        for (int i = 0; i < 27; i++) {
                            var stack = menu.getSlot(i).getItem();
                            if (stack.isEmpty()) continue;
                            held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem())
                                    .append(stack.is(dev.adrift.registry.ModRegistry.BRINE_CELL.get()) ? " (charged " + dev.adrift.story.BrineCellItem.charged(stack) + ")" : "");
                            mc.gameMode.handleContainerInput(menu.containerId, i, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
                        }
                    }
                    log("the Second: the flooded store's locker: screen " + screenName(mc) + ", holding" + held + "; the store's water "
                            + player.isUnderWater());
                    player.closeContainer();
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 6 -> {
                // A spent cell filled again in the crafting grid: the cell, a nugget and a cup of seawater.
                if (t == 2) tp(lightAt(gen[0] - 1.5, 0, gen[1] + 0.5));
                if (t == 6) {
                    int cell = menuSlot(player, stack -> stack.is(dev.adrift.registry.ModRegistry.BRINE_CELL.get()));
                    if (cell >= 0) {
                        click(mc, player, cell, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                        click(mc, player, 1, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                    }
                }
                if (t == 9) {
                    int nugget = menuSlot(player, stack -> stack.is(net.minecraft.world.item.Items.IRON_NUGGET));
                    if (nugget >= 0) {
                        click(mc, player, nugget, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                        click(mc, player, 2, 1, net.minecraft.world.inventory.ContainerInput.PICKUP);
                        click(mc, player, nugget, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                    }
                }
                if (t == 12) {
                    int sea = menuSlot(player, stack -> stack.is(dev.adrift.registry.ModRegistry.SEAWATER_CUP.get()));
                    if (sea >= 0) {
                        click(mc, player, sea, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                        click(mc, player, 3, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                    }
                }
                if (t == 16) {
                    log("the Second: the crafting grid's result: " + player.inventoryMenu.getSlot(0).getItem());
                    click(mc, player, 0, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE);
                }
                if (t == 22) {
                    for (int grid = 1; grid <= 4; grid++) {
                        if (!player.inventoryMenu.getSlot(grid).getItem().isEmpty()) click(mc, player, grid, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE);
                    }
                    int charged = 0;
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (dev.adrift.story.BrineCellItem.charged(player.getInventory().getItem(i))) charged++;
                    log("the Second: cells charged in the inventory after the refill: " + charged);
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 7 -> {
                // The cell in, and the starter pulled.
                if (t == 1) {
                    int slot = menuSlot(player, dev.adrift.story.BrineCellItem::charged);
                    if (slot >= 9 && slot < 36) click(mc, player, slot, 3, net.minecraft.world.inventory.ContainerInput.SWAP);
                }
                if (t == 4) {
                    for (int slot = 0; slot < 9; slot++) if (dev.adrift.story.BrineCellItem.charged(player.getInventory().getItem(slot))) select(player, slot);
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, generator);
                }
                if (t == 6) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 12) log("the Second: the generator, a charged cell put in: " + at(mc, generator));
                if (t == 14) {
                    command("item replace entity @s hotbar.4 with air");
                    select(player, 4);
                }
                if (t == 16) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 26) {
                    log("the Second: the generator, its starter pulled: " + at(mc, generator));
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 8 -> {
                // Now the lens lights the lamp.
                if (t == 1) tp(lightAt(0.5, base + 17, -0.5));
                if (t == 6) {
                    holding(player, dev.adrift.registry.ModRegistry.LAMP_LENS.get());
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lamp);
                }
                if (t == 8) KeyMapping.click(mc.options.keyUse.getKey());
                if (t == 16) {
                    log("the Second: the lamp, the lens set with the generator running: " + at(mc, lamp) + ", lenses left "
                            + player.getInventory().countItem(dev.adrift.registry.ModRegistry.LAMP_LENS.get()));
                    // The bells: the tune's second note first (wrong), then the tune.
                    secondRings = new java.util.ArrayList<>();
                    java.util.List<Integer> order = new java.util.ArrayList<>();
                    order.add(secondTune.get(1));
                    order.addAll(secondTune);
                    for (int metal : order) {
                        for (int[] bell : secondBells) if (bell[2] == metal) secondRings.add(bell);
                    }
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 9 -> {
                // Each bell rung in turn: walk up, ring it.
                int ring = t / 20, within = t % 20;
                if (ring < secondRings.size()) {
                    int[] bell = secondRings.get(ring);
                    BlockPos found = findIn(mc, bell[0], bell[1], dev.adrift.registry.ModRegistry.SIGNAL_BELL.get());
                    if (found == null) {
                        if (within == 0) log("the Second: no bell found at " + bell[0] + ", " + bell[1]);
                        return;
                    }
                    if (within == 1) {
                        tp(bellStand(mc, found));
                        command("item replace entity @s hotbar.5 with air");
                        select(player, 5);
                    }
                    if (within == 8) player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(found));
                    if (within == 10) KeyMapping.click(mc.options.keyUse.getKey());
                    if (within == 18 && ring == 0) {
                        BlockPos vault = findIn(mc, dev.adrift.world.Lighthouses.VAULT.getX(), dev.adrift.world.Lighthouses.VAULT.getZ(),
                                dev.adrift.registry.ModRegistry.KEEPER_VAULT.get());
                        log("the Second: a bell rung out of the tune (metal " + bell[2] + ", at " + (found.getY() - lighthouse[2]) + " up): the vault "
                                + (vault == null ? "missing" : level.getBlockState(vault)));
                    }
                } else if (within == 5) {
                    BlockPos vault = findIn(mc, dev.adrift.world.Lighthouses.VAULT.getX(), dev.adrift.world.Lighthouses.VAULT.getZ(),
                            dev.adrift.registry.ModRegistry.KEEPER_VAULT.get());
                    log("the Second: her bells rung in her tune " + secondTune + ": the vault " + (vault == null ? "missing" : level.getBlockState(vault)));
                    command("gamemode spectator");
                    secondStep++;
                    secondStepAt = since;
                }
            }
            case 10 -> {
                // Photographs, from about the island.
                int quay = secondQuay;
                java.util.List<View> views = java.util.List.of(
                        new View("overview", 70, 46, 70, 0, 6, 12),
                        new View("from_the_sea", 6, 6, quay + 40, 0, 10, 10),
                        new View("the_quay", -9, 6, quay - 2, 2, 1, dev.adrift.world.SecondLight.QUAY_ROOT + 2),
                        new View("the_engine_house", -6, 3, engineDoor + 0.5, 4, 1.5, engineDoor + 0.5),
                        new View("inside_the_engine_house", 3.5, 1.6, engineDoor + 0.5, gen[0] + 0.5, 0.6, gen[1] + 0.5),
                        new View("the_drowned_row", dev.adrift.world.SecondLight.ROW_X + 16, 6, 30, dev.adrift.world.SecondLight.ROW_X, 1, 4),
                        new View("the_steps", 0.5, 3, dev.adrift.world.SecondLight.QUAY_ROOT + 8, 0.5, 16, 16),
                        new View("idas_house", 14, floor + 4, 12, 6.5, floor + 2, 2),
                        new View("inside_idas_house", 6.5, floor + 0.8, 3.2, 6.5, floor + 0.6, -3));
                int view = t / 72, within = t % 72;
                if (view >= views.size()) {
                    if (within == 10) {
                        report(mc, player, "done");
                        mc.stop();
                    }
                    return;
                }
                View v = views.get(view);
                if (within == 1) {
                    Vec3 eye = lightAt(v.ex(), v.ey(), v.ez()), focus = lightAt(v.fx(), v.fy(), v.fz());
                    command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
                    mc.options.hideGui = true;
                }
                if (within == 66) shot("53_second_light_" + v.name());
                if (within == 68) mc.options.hideGui = false;
            }
            default -> { }
        }
    }

    /** The ladder in the First Light's tower: how many rungs, and the lowest's height above the tower's floor (-1 if none). */
    private static String rungs(Minecraft mc) {
        int base = dev.adrift.world.Lighthouses.towerFloor(0), count = 0, lowest = -1;
        for (int up = 0; up <= 16; up++) {
            if (mc.level.getBlockState(BlockPos.containing(lightAt(0.5, base + up, -0.5))).is(net.minecraft.world.level.block.Blocks.LADDER)) {
                count++;
                if (lowest < 0) lowest = up;
            }
        }
        return count + " rungs, the lowest " + lowest + " up";
    }

    /**
     * The First Light's chain, as a player would go: Tomas's note read at the lectern, the tower door found locked, the key
     * fetched from the sunken locker in the boathouse's slip, the door unlocked with it, the torn-away rungs put back.
     */
    private static void firstChain(Minecraft mc, LocalPlayer player, int t) {
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        BlockPos door = BlockPos.containing(lightAt(0.5, base, 2.5));
        switch (t) {
            case 0 -> command("adrifttest firstlight");
            case 2 -> tp(lightAt(6.5, floor, -1.5));
            case 6 -> player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(6.5, floor + 0.7, -2.5));
            case 8 -> KeyMapping.click(mc.options.keyUse.getKey());
            case 16 -> {
                String note = "none";
                if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.LecternScreen lectern) {
                    var book = lectern.getMenu().getBook().get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                    note = book == null ? "no book" : "\"" + book.title().raw() + "\" by " + book.author() + ": " + book.pages().getFirst().raw().getString().replace('\n', ' ');
                }
                log("the note on the cottage's lectern: screen " + screenName(mc) + ", " + note);
                player.closeContainer();
            }
            case 18 -> {
                command("item replace entity @s hotbar.8 with air");
                select(player, 8);
                tp(lightAt(0.5, base, 4.5));
            }
            case 22 -> player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(0.5, base + 1, 2.5));
            case 24 -> KeyMapping.click(mc.options.keyUse.getKey());
            case 30 -> log("the tower door, tried by hand: " + mc.level.getBlockState(door) + "; " + rungs(mc) + " in the tower");
            case 32 -> {
                if (firstPlaces == null) {
                    log("the First Light's places weren't reported");
                } else {
                    // Into the boathouse's slip, beside the sunken locker.
                    tp(lightAt(firstPlaces[2] - 1.5, firstPlaces[3] + 0.1, firstPlaces[4] + 0.5));
                }
            }
            case 38 -> {
                if (firstPlaces != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(firstPlaces[2] + 0.5, firstPlaces[3] + 0.5, firstPlaces[4] + 0.5));
            }
            case 40 -> KeyMapping.click(mc.options.keyUse.getKey());
            case 48 -> {
                StringBuilder held = new StringBuilder();
                if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                    var menu = screen.getMenu();
                    for (int i = 0; i < 27; i++) {
                        var stack = menu.getSlot(i).getItem();
                        if (stack.isEmpty()) continue;
                        held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem());
                        mc.gameMode.handleContainerInput(menu.containerId, i, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
                    }
                }
                log("the boathouse's sunken locker: screen " + screenName(mc) + ", holding" + held + "; the slip's water " + player.isInWater()
                        + ", deep enough for the eel " + (dev.adrift.predator.Predator.swimming(player)));
                player.closeContainer();
            }
            case 52 -> {
                tp(lightAt(0.5, base, 4.5));
                // The key into the hotbar from wherever the locker's shift-click put it (the hotbar may be full).
                int slot = player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(dev.adrift.registry.ModRegistry.TOWER_KEY.get()));
                if (slot >= 9) click(mc, player, slot, 6, net.minecraft.world.inventory.ContainerInput.SWAP);
            }
            case 56 -> {
                int slot = player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(dev.adrift.registry.ModRegistry.TOWER_KEY.get()));
                if (slot >= 0 && slot < 9) select(player, slot);
                log("the tower key in hand: " + player.getMainHandItem());
                player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(0.5, base + 1, 2.5));
            }
            case 58 -> KeyMapping.click(mc.options.keyUse.getKey());
            case 66 -> log("the tower door, the key turned in it: " + mc.level.getBlockState(door) + ", keys left "
                    + player.getInventory().countItem(dev.adrift.registry.ModRegistry.TOWER_KEY.get()));
            case 68 -> {
                tp(lightAt(0.5, base, 0.5));
                command("item replace entity @s hotbar.7 with minecraft:ladder 5");
            }
            case 72 -> select(player, 7);
            case 100 -> {
                log("the tower's ladder, the rungs put back: " + rungs(mc));
                chainDone = true;
            }
            default -> {
                // The rungs put back one by one, against the wall where the wave tore them off, from the floor up.
                if (t >= 74 && t < 74 + 5 * 5 && (t - 74) % 5 == 0) {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(0.5, base + (t - 74) / 5 + 0.5, -1.01));
                }
                if (t >= 74 && t < 74 + 5 * 5 && (t - 74) % 5 == 2) KeyMapping.click(mc.options.keyUse.getKey());
            }
        }
    }

    private static void lighthouseStep(Minecraft mc, LocalPlayer player, RaftEntity ship, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 0 upcurrent 125");
            command("adrifttest lighthouse answer 0");
        }
        if (lighthouse == null || clicks == null) {
            // It is built a chunk a tick (a big island): wait for its reply, up to 45 seconds, the test's clock held.
            if (since > 2 && waited++ < 900) {
                phaseStart = tick - 3;
                clockHeld = true;
            }
            if (waited >= 900) {
                log("the lighthouse wasn't built (or no answer)");
                predPhase = 0;
            }
            return;
        }
        int floor = dev.adrift.world.Lighthouses.hutFloor(0);
        if (since == 10) tp(lightAt(5.5, floor, 0.5));
        if (since == 16) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(7.5, floor + 0.5, -0.5));
        if (since == 18) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 26) {
            StringBuilder held = new StringBuilder();
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                var menu = screen.getMenu();
                for (int i = 0; i < 27; i++) {
                    var stack = menu.getSlot(i).getItem();
                    if (stack.isEmpty()) continue;
                    held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem());
                    mc.gameMode.handleContainerInput(menu.containerId, i, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
                }
            }
            log("the keeper's chest: screen " + screenName(mc) + ", holding" + held);
            log("the station's beacon in the hut: " + mc.level.getBlockState(BlockPos.containing(lightAt(7.5, floor, 0.5))));
        }
        if (since == 30) {
            player.closeContainer();
            for (var stack : player.getInventory().getNonEquipmentItems()) {
                var content = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                if (content != null && content.title().raw().contains("Logbook")) {
                    String clue = content.pages().stream().map(page -> page.raw().getString()).filter(page -> page.contains("Light the three fires")).findFirst().orElse("(no clue)");
                    log("the logbook \"" + content.title().raw() + "\" by " + content.author() + ", " + content.pages().size() + " pages; its clue: " + clue);
                }
            }
        }
        // The First Light's chain (John's call: a chain of things to do on each island), the clock held while it goes.
        if (since == 32 && !chainDone) {
            clockHeld = true;
            firstChain(mc, player, chainTick++);
            return;
        }
        // The lamp, at the top: the lens in it.
        int top = dev.adrift.world.Lighthouses.towerFloor(0) + 17;
        if (since == 34) tp(lightAt(0.5, top, -0.5));
        if (since == 38) holdItem(player, dev.adrift.registry.ModRegistry.LAMP_LENS.get());
        if (since == 42) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(0.5, top + 0.5, 0.5));
        if (since == 44) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 54) {
            log("the lamp after the lens: " + mc.level.getBlockState(BlockPos.containing(lightAt(0.5, top, 0.5))) + ", lenses left "
                    + player.getInventory().countItem(dev.adrift.registry.ModRegistry.LAMP_LENS.get()));
        }
        if (since == 55) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            // From off the island, high up: the whole of it, the lighthouse on its summit.
            command("gamemode spectator");
            tp(lightAt(-62.5, 52, 78.5));
        }
        if (since == 58) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(0.5, 14, 0.5));
        if (since == 61) command("gamemode survival");
        // Its turning beam, sweeping round (the road unfinished): which way it points, a few ticks apart.
        if (since == 52 || since == 59) {
            float yaw = mc.level.getBlockEntity(BlockPos.containing(lightAt(0.5, top, 0.5))) instanceof dev.adrift.story.LighthouseLampBlockEntity lamp ? lamp.beamYaw : Float.NaN;
            if (since == 52) beamBefore = yaw;
            else log(String.format("the lamp's turning beam: at %.1f degrees, then %.1f seven ticks later (sweeping); the road: %d lit, all lit %s",
                    beamBefore, yaw, RoadClient.litCount(), RoadClient.allLit()));
        }
        if (since == 60) shot("23_the_lighthouse");
        // The braziers: the second one first, wrong (they all go out), then all three in order.
        lightBrazier(mc, player, clicks.get(1), since, 62);
        if (since == 76) {
            BlockPos wrong = findIn(mc, clicks.get(1)[0], clicks.get(1)[1], dev.adrift.registry.ModRegistry.BRAZIER.get());
            log("a brazier lit out of order: " + (wrong == null ? "missing" : mc.level.getBlockState(wrong)));
        }
        for (int i = 0; i < 3; i++) lightBrazier(mc, player, clicks.get(i), since, 80 + i * 14);
        if (since == 130) {
            BlockPos vault = BlockPos.containing(lightAt(7.5, floor, 1.5));
            log("after the braziers in order: the vault " + mc.level.getBlockState(vault));
            tp(lightAt(5.5, floor, 0.5));
        }
        if (since == 136) player.lookAt(EntityAnchorArgument.Anchor.EYES, lightAt(7.5, floor + 0.5, 1.5));
        if (since == 138) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 146) {
            StringBuilder held = new StringBuilder();
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                for (int i = 0; i < 9; i++) {
                    var stack = screen.getMenu().getSlot(i).getItem();
                    if (stack.isEmpty()) continue;
                    var content = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                    held.append(' ').append(stack.getCount()).append(' ').append(stack.getItem())
                            .append(content == null ? "" : " \"" + content.title().raw() + "\": " + content.pages().getFirst().raw().getString().replace('\n', ' '));
                }
            }
            log("the keeper's vault: screen " + screenName(mc) + ", holding" + held);
        }
        if (since == 148) {
            // The voyage's advancements so far (story/StoryProgress): reaching the light, its puzzle, relighting it.
            for (String name : new String[] {"landfall", "keepers_secret", "light_1", "light_2"}) {
                command("execute if entity @s[advancements={adrift:story/" + name + "=true}] run tellraw @s \"story: " + name + " done\"");
            }
            // The journal's entries for them, written into the story book (John's call: the book is the survivor's own).
            command("adrifttest journal");
        }
        // All nine lit (the road finished, "when the last lamp turns"): the beam turns on until it points at the Rise, and
        // holds; seen from behind the tower, looking along it. Then the road as it was, for what follows.
        if (since == 150) {
            player.closeContainer();
            command("adrifttest lights all");
        }
        BlockPos lampPos = BlockPos.containing(lightAt(0.5, top, 0.5));
        if (since == 158) {
            double aim = Math.toDegrees(Math.atan2(-(RoadClient.riseX() - lampPos.getX()), RoadClient.riseZ() - lampPos.getZ()));
            // Its turning worked through, tick by tick, from a quarter turn short of the Rise.
            var turning = new dev.adrift.story.LighthouseLampBlockEntity(lampPos, dev.adrift.registry.ModRegistry.LIGHTHOUSE_LAMP.get().defaultBlockState());
            turning.beamYaw = (float) (aim - 90);
            turning.beamTime = 0;
            int facing = -1;
            boolean held = true;
            for (int t = 1; t <= 300; t++) {
                float yaw = LampRenderer.beamYaw(turning, t);
                boolean on = Math.abs(Math.floorMod(Math.round((yaw - aim) * 100), 36000) / 100.0) < 0.01 || Math.abs(Math.floorMod(Math.round((yaw - aim) * 100), 36000) / 100.0 - 360) < 0.01;
                if (on && facing < 0) facing = t;
                if (facing >= 0 && !on) held = false;
            }
            log(String.format("all nine lit: the road %s, the Rise at %d, %d (%.0f degrees from this lamp); a beam a quarter turn off it turns to face it in %d ticks, then holds %s",
                    RoadClient.allLit() ? "finished" : "not yet finished", RoadClient.riseX(), RoadClient.riseZ(), aim, facing, held));
            if (mc.level.getBlockEntity(lampPos) instanceof dev.adrift.story.LighthouseLampBlockEntity lamp) lamp.beamYaw = Float.NaN;
            // Off to the side of the beam, a little above it, looking across at it heading off toward the Rise (watching
            // from the air, in spectator mode, not falling).
            command("gamemode spectator");
            Vec3 along = new Vec3(RoadClient.riseX() - lampPos.getX(), 0, RoadClient.riseZ() - lampPos.getZ()).normalize();
            Vec3 side = new Vec3(-along.z, 0, along.x);
            tp(Vec3.atCenterOf(lampPos).add(side.scale(30)).add(along.scale(-6)).add(0, 8, 0));
            beamLook = Vec3.atCenterOf(lampPos).add(along.scale(32)).add(0, -3, 0);
        }
        if (since == 162 && beamLook != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, beamLook);
        if (since == 168) {
            float yaw = mc.level.getBlockEntity(lampPos) instanceof dev.adrift.story.LighthouseLampBlockEntity lamp ? lamp.beamYaw : Float.NaN;
            log(String.format("the lamp's beam with all nine lit: at %.1f degrees", yaw));
            mc.gui.getChat().clearMessages(false);
        }
        if (since == 170) shot("23b_the_beam_points_to_the_rise");
        if (since == 172) {
            command("adrifttest lights restore");
            command("gamemode survival");
        }
        if (since == 178) {
            log("the road put back: " + RoadClient.litCount() + " lit, all lit " + RoadClient.allLit());
            command("adrifttest board");
        }
        // Back aboard once this game has the raft in sight again.
        if (since >= 180 && ship != null && ship.isAboard(player.position(), ship.position(), ship.getYRot())) {
            predPhase = 13;
            phaseStart = tick;
        } else if (since > 400) {
            log("not back aboard after the lighthouse (the raft " + (ship == null ? "out of sight" : "in sight") + ")");
            predPhase = 13;
            phaseStart = tick;
        }
    }

    private static float beamBefore;
    private static Vec3 beamLook;

    /**
     * The hammer: a raft plank clicked on top of the core won't come apart by hand (John's call: the frame takes a
     * hammer), and does with the hammer, back into the player's hands; oak planks on the deck still break by hand.
     */
    private static void hammerStep(Minecraft mc, LocalPlayer player, RaftEntity ship, int since) {
        // A cell a grave takes only third (graves take the core's free cells in turn, from -1, 1, -1: RaftGraves), clicked
        // from right beside it, so no other block can take the ray.
        BlockPos spot = new BlockPos(-1, 1, 1);
        BlockPos clear = ship.origin().offset(spot);
        if (since == 2) {
            log("the hammer's spot held " + ship.blockAt(spot) + " before it was cleared");
            command("execute in adrift:hold run setblock " + clear.getX() + " " + clear.getY() + " " + clear.getZ() + " air");
            stand(player, ship, 0, 1);
            holdItem(player, dev.adrift.registry.ModRegistry.RAFT_PLANK_ITEM.get());
        }
        if (since == 8) useAt(mc, player, ship, new Vec3(-1, 1, 1));
        if (since == 16) {
            log("a raft plank clicked on top of the core: " + ship.blockAt(spot));
            command("item replace entity @s hotbar.8 with air");
            select(player, 8);
        }
        if (since == 20) {
            aimAt(player, ship, new Vec3(-1, 1.5, 1));
            hold(mc.options.keyAttack, true);
            KeyMapping.click(mc.options.keyAttack.getKey());
        }
        if (since == 100) {
            hold(mc.options.keyAttack, false);
            log("hit by hand for 80 ticks: " + ship.blockAt(spot) + ", overlay: " + overlay(mc));
            planks = player.getInventory().countItem(dev.adrift.registry.ModRegistry.RAFT_PLANK_ITEM.get());
            command("item replace entity @s hotbar.8 with adrift:hammer");
        }
        if (since == 106) {
            aimAt(player, ship, new Vec3(-1, 1.5, 1));
            hold(mc.options.keyAttack, true);
            KeyMapping.click(mc.options.keyAttack.getKey());
        }
        if (since == 136) {
            hold(mc.options.keyAttack, false);
            log("hit with the hammer for 30 ticks: " + ship.blockAt(spot) + ", raft planks carried " + planks + " -> "
                    + player.getInventory().countItem(dev.adrift.registry.ModRegistry.RAFT_PLANK_ITEM.get()) + ", hammer damage "
                    + player.getMainHandItem().getDamageValue());
            holdItem(player, net.minecraft.world.item.Items.OAK_PLANKS);
        }
        if (since == 140) useAt(mc, player, ship, new Vec3(-1, 1, 1));
        if (since == 148) {
            command("item replace entity @s hotbar.8 with air");
            select(player, 8);
        }
        if (since == 152) {
            log("oak planks clicked on top of the core: " + ship.blockAt(spot));
            aimAt(player, ship, new Vec3(-1, 1.5, 1));
            hold(mc.options.keyAttack, true);
            KeyMapping.click(mc.options.keyAttack.getKey());
        }
        if (since == 168) {
            log("breaking the oak planks: " + Math.round(RaftInput.breakingProgress() * 100) + "% through");
            shot("23b_cracks_on_oak_planks");
        }
        if (since == 252) {
            hold(mc.options.keyAttack, false);
            log("oak planks hit by hand for 100 ticks: " + ship.blockAt(spot));
            // The recipes learned (John's call: only what the game needs; no boats), now oak planks have been held.
            var context = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(mc.level);
            java.util.Set<String> results = new java.util.TreeSet<>();
            for (var collection : player.getRecipeBook().getCollections()) {
                for (var recipe : collection.getRecipes()) {
                    var result = recipe.display().result().resolveForFirstStack(context);
                    if (!result.isEmpty()) results.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).getPath());
                }
            }
            log("recipes learned: " + results.size() + "; a boat " + results.stream().anyMatch(r -> r.endsWith("boat") || r.endsWith("raft"))
                    + ", oak button " + results.contains("oak_button") + ", oak stairs " + results.contains("oak_stairs") + ", hammer "
                    + results.contains("hammer"));
            log("the recipes: " + String.join(" ", results));
        }
        // The cup: dipped in the sea past the raft's west edge, tipped out (sneaking), dipped again and poured into the
        // still, then dipped in the still.
        Vec3 sea = new Vec3(-2.6, -0.5, 1.6);
        if (since == 256) {
            stand(player, ship, -1, 1);
            command("item replace entity @s hotbar.8 with adrift:cup");
            select(player, 8);
        }
        if (since == 262 || since == 290) aimAt(player, ship, sea);
        if (since == 266 || since == 294) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 274) log("a cup dipped in the sea: holding " + player.getMainHandItem());
        if (since == 276) hold(mc.options.keyShift, true);
        if (since == 279) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 283) hold(mc.options.keyShift, false);
        if (since == 286) {
            log("the cup tipped out, sneaking: holding " + player.getMainHandItem());
            BlockPos still = ship.origin().offset(2, 2, 0);
            command("execute in adrift:hold run setblock " + still.getX() + " " + still.getY() + " " + still.getZ() + " adrift:still[level=0,fresh=false]");
        }
        if (since == 300) useAt(mc, player, ship, new Vec3(2, 2.5, 0));
        if (since == 310) {
            log("a cup of seawater poured into the still: " + ship.blockAt(new BlockPos(2, 2, 0)) + ", holding " + player.getMainHandItem());
            useAt(mc, player, ship, new Vec3(2, 2.5, 0));
        }
        if (since == 320) {
            log("an empty cup dipped in the still: " + ship.blockAt(new BlockPos(2, 2, 0)) + ", holding " + player.getMainHandItem());
            stand(player, ship, 0, 0);
            // Drunk from, it's empty (and the seawater makes thirst worse).
            player.setXRot(-60);
            thirstBefore = dev.adrift.survival.Survival.thirst(player);
            hold(mc.options.keyUse, true);
        }
        if (since == 362) {
            hold(mc.options.keyUse, false);
            log(String.format(java.util.Locale.ROOT, "a cup of seawater drunk: holding %s, thirst %.0f -> %.0f", player.getMainHandItem(), thirstBefore,
                    dev.adrift.survival.Survival.thirst(player)));
            stand(player, ship, -1, 1);
        }
        // Dipped again, and poured back into the sea by right-clicking it, not sneaking (John's call: it kept being drunk).
        if (since == 364 || since == 370) aimAt(player, ship, sea);
        if (since == 366 || since == 372) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 369) log("dipped again: holding " + player.getMainHandItem());
        if (since == 378) {
            log("a cup of seawater poured back into the sea, not sneaking: holding " + player.getMainHandItem());
            stand(player, ship, 0, 0);
        }
        // Mining under water: iron ore set five blocks down, behind the drifting raft, mined with a stone pickaxe by a swimmer
        // floating over it (as quickly as on land: Diving).
        if (since == 2) diveFrom = ship.position();
        if (since == 394) {
            Vec3 drift = ship.position().subtract(diveFrom);
            Vec3 back = drift.lengthSqr() > 0.01 ? drift.normalize().scale(-9) : new Vec3(-9, 0, 0);
            int x = Mth.floor(ship.getX() + back.x), z = Mth.floor(ship.getZ() + back.z);
            int top = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            dive = new BlockPos(x, top - 5, z);
            command("setblock " + x + " " + (top - 5) + " " + z + " minecraft:iron_ore");
            command("item replace entity @s hotbar.8 with minecraft:stone_pickaxe");
            select(player, 8);
        }
        if (since == 398 && dive != null) tp(new Vec3(dive.getX() + 0.5, dive.getY() + 2.4, dive.getZ() + 0.5));
        if (since == 402 && dive != null) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(dive));
            var ore = net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState();
            log(String.format(java.util.Locale.ROOT, "floating over iron ore %d blocks down (in water %s, on ground %s): mining speed %.2f with a stone pickaxe "
                    + "(4.00 on land; Minecraft's own under water and floating: 0.16)", mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
                    dive.getX(), dive.getZ()) - 1 - dive.getY(), player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER), player.onGround(), player.getDestroySpeed(ore)));
            hold(mc.options.keyAttack, true);
            KeyMapping.click(mc.options.keyAttack.getKey());
        }
        if (since > 402 && since < 610 && dive != null && diveBroke < 0 && mc.level.getBlockState(dive).isAir()) diveBroke = since - 402;
        if (since == 610) {
            hold(mc.options.keyAttack, false);
            log("the iron ore under water: " + (diveBroke < 0 ? "not broken in 208 ticks" : "broken in " + diveBroke + " ticks") + ", raw iron carried "
                    + player.getInventory().countItem(net.minecraft.world.item.Items.RAW_IRON));
            tp(ship.localToWorld(new Vec3(0, 1, 0)));
        }
        // A message in a bottle, opened: the letter, with where the next dark light is on its back.
        if (since == 616) {
            stand(player, ship, 0, 0);
            booksBefore = books(player);
            // A free slot for the letter (by now the inventory's full, and a full one drops it at the player's feet).
            command("item replace entity @s hotbar.7 with minecraft:air");
            command("item replace entity @s hotbar.8 with adrift:message_bottle");
            select(player, 8);
            player.setXRot(-60);
        }
        if (since == 622) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 630) {
            for (var stack : player.getInventory().getNonEquipmentItems()) {
                var content = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                if (content != null && !booksBefore.contains(content.title().raw())) {
                    log("a message in a bottle opened: \"" + content.title().raw() + "\" by " + content.author() + ", " + content.pages().size()
                            + " pages; the last: " + content.pages().getLast().raw().getString().replace('\n', ' '));
                }
            }
            log("message bottles left " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.MESSAGE_BOTTLE.get()) + ", glass bottles "
                    + player.getInventory().countItem(net.minecraft.world.item.Items.GLASS_BOTTLE));
        }
        // Mending a bitten plank with the hammer: refused with no driftwood, done with a driftwood for each bite.
        BlockPos bitten = new BlockPos(-1, 1, 1);
        if (since == 632) {
            BlockPos at = ship.origin().offset(bitten);
            command("execute in adrift:hold run setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " adrift:raft_plank[damage=2]");
            command("clear @s adrift:driftwood");
            command("item replace entity @s hotbar.8 with adrift:hammer");
            select(player, 8);
            stand(player, ship, 0, 1);
        }
        if (since == 638 || since == 650) useAt(mc, player, ship, new Vec3(-1, 1.5, 1));
        if (since == 646) {
            log("a plank bitten twice, the hammer with no driftwood: " + ship.blockAt(bitten) + ", overlay: " + overlay(mc));
            command("give @s adrift:driftwood 2");
        }
        if (since == 658) {
            log("the hammer with two driftwood: " + ship.blockAt(bitten) + ", driftwood left "
                    + player.getInventory().countItem(dev.adrift.registry.ModRegistry.DRIFTWOOD.get()) + ", hammer damage " + player.getMainHandItem().getDamageValue());
        }
        // The still broken (by hand, off its campfire): its drop on the deck, drawn as a small block, and picked up when walked onto.
        if (since == 660) {
            stand(player, ship, 1, 1);
            command("item replace entity @s hotbar.8 with minecraft:air");
            select(player, 8);
        }
        if (since == 664) {
            aimAt(player, ship, new Vec3(2, 2.5, 0));
            hold(mc.options.keyAttack, true);
            KeyMapping.click(mc.options.keyAttack.getKey());
        }
        if (since > 664 && since < 780 && stillBroke < 0 && ship.blockAt(new BlockPos(2, 2, 0)).isAir()) stillBroke = since - 644;
        if (since == 780) {
            hold(mc.options.keyAttack, false);
            StringBuilder drops = new StringBuilder();
            for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8))) {
                if (!item.getItem().is(dev.adrift.registry.ModRegistry.STILL_ITEM.get())) continue;
                stillDrop = item;
                drops.append(String.format(java.util.Locale.ROOT, " at local %s", ship.worldToLocal(item.position())));
            }
            log("the still broken by hand: " + (stillBroke < 0 ? "not in 116 ticks" : "in " + stillBroke + " ticks") + "; its drop" + (drops.length() == 0 ? " nowhere" : drops));
            // Where the server has every item near, in the sea and in the hold.
            String where = "[{\"text\":\"item at \"},{\"nbt\":\"Pos\",\"entity\":\"@s\"},{\"text\":\" \"},{\"nbt\":\"Item.id\",\"entity\":\"@s\"}]";
            command("execute as @e[type=item,distance=..16] run tellraw @p " + where);
            command("execute in adrift:hold as @e[type=item] run tellraw @p " + where);
            if (stillDrop != null) tp(stillDrop.position());
        }
        if (since == 810) {
            log("walked onto the still's drop: stills carried " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.STILL_ITEM.get())
                    + ", the drop still there " + (stillDrop != null && !stillDrop.isRemoved()));
            // Put back: not on the bare deck (John's call: only on a fire), but on its campfire.
            stand(player, ship, 1, 1);
            command("item replace entity @s hotbar.8 with adrift:still");
            select(player, 8);
        }
        if (since == 814) useAt(mc, player, ship, new Vec3(0, 1, 1));
        if (since == 822) {
            log("a still placed on the bare deck (it has its own fire): " + ship.blockAt(new BlockPos(0, 1, 1)));
            BlockPos placed = ship.origin().offset(0, 1, 1);
            command("execute in adrift:hold run setblock " + placed.getX() + " " + placed.getY() + " " + placed.getZ() + " air");
            command("give @s adrift:still");
            useAt(mc, player, ship, new Vec3(2, 1.42, 0));
        }
        // To the deck's edge first by the server's teleport: moved there at once by the client, the server objected ("moved
        // wrongly").
        if (since == 826) tp(ship.localToWorld(new Vec3(1, 1, -1)));
        if (since == 830) {
            log("a still placed back on the campfire there: " + ship.blockAt(new BlockPos(2, 2, 0)) + " on " + ship.blockAt(new BlockPos(2, 1, 0)));
            // Sneaking to the deck's edge (its north side, with nothing beyond), then looking back down at its side, while the
            // raft drifts.
            Vec3 from = ship.localToWorld(new Vec3(1, 1, -1)), to = ship.localToWorld(new Vec3(1, 1, -2));
            player.setYRot((float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)));
            player.setXRot(0);
            hold(mc.options.keyShift, true);
            hold(mc.options.keyUp, true);
        }
        if (since == 832) {
            hold(mc.options.keyUp, false);
            log("sneaked to the edge: at local " + ship.worldToLocal(player.position()) + ", on ground " + player.onGround());
        }
        if (since == 834) aimAt(player, ship, new Vec3(1, 0.5, -1.5));
        if (since > 836 && since <= 896) {
            Vec3 local = ship.worldToLocal(player.position());
            if (edgeLast != null) edgeJump = Math.max(edgeJump, local.distanceTo(edgeLast));
            edgeLast = local;
            if (!ship.isAboard(player.position(), ship.position(), ship.getYRot())) edgeOff++;
        }
        if (since == 896) {
            log(String.format(java.util.Locale.ROOT, "sneaking at the edge, leaning past it for 60 ticks: off the raft %d ticks, moved on the deck at most %.3f blocks a tick, at local %s",
                    edgeOff, edgeJump, ship.worldToLocal(player.position())));
            hold(mc.options.keyShift, false);
            stand(player, ship, 1, -1);
            holdItem(player, dev.adrift.registry.ModRegistry.FLOTSAM_NET_ITEM.get());
        }
        // A flotsam net lashed onto the water beside the raft, as a plank is (from a free cell, at the water past its edge).
        if (since == 900) useAt(mc, player, ship, new Vec3(1, 1, -2));
        if (since == 908) {
            log("a flotsam net lashed onto the water beside the raft: " + ship.blockAt(new BlockPos(1, 0, -2)));
            BlockPos at = ship.origin().offset(1, 0, -2);
            command("execute in adrift:hold run setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " air");
        }
        // The recipes taught along the way (John's call): from flotsam alone, nothing of what islands bring (no iron, no
        // furnace, no tools or weapons but the copper spear); then raw iron, a log and the eel's meat each teach theirs.
        if (since == 910) {
            command("clear @s");
            command("recipe take @s *");
            command("advancement revoke @s everything");
        }
        if (since == 916) {
            for (String thing : new String[] {"adrift:driftwood 4", "adrift:plastic 4", "adrift:scrap 4", "minecraft:kelp 2", "minecraft:dried_kelp 2",
                    "minecraft:string 2", "minecraft:iron_nugget 3", "minecraft:oak_planks 4", "adrift:sail 1"}) {
                command("give @s " + thing);
            }
        }
        String[] later = {"furnace", "iron_ingot", "iron_chain", "smoker", "lantern", "wooden_axe", "wooden_pickaxe", "wooden_hoe", "wooden_shovel",
                "wooden_sword", "stone_sword", "bow", "spice_rack", "torch", "cooked_eel"};
        if (since == 926) {
            var known = learnedResults(mc, player);
            log("from flotsam alone: " + known.size() + " recipes; of those that wait for later: "
                    + java.util.Arrays.stream(later).filter(known::contains).toList() + "; of the raft's: "
                    + java.util.Arrays.stream(new String[] {"raft_plank", "hook", "copper_spear", "campfire_from_driftwood", "cup", "hammer", "kelp_bandage",
                            "helm", "still", "water_tank", "flotsam_net"}).filter(r -> known.contains(r) || r.equals("campfire_from_driftwood") && known.contains("campfire")).toList());
            command("give @s minecraft:raw_iron 1");
        }
        if (since == 936) {
            var known = learnedResults(mc, player);
            log("with raw iron: " + java.util.Arrays.stream(later).filter(known::contains).toList());
            command("give @s minecraft:oak_log 1");
            command("give @s adrift:raw_eel 1");
        }
        if (since == 946) {
            var known = learnedResults(mc, player);
            log("with a log and the eel's meat too: " + java.util.Arrays.stream(later).filter(known::contains).toList());
            command("clear @s");
            command("item replace entity @s hotbar.0 with adrift:plan_rain_catcher");
            command("item replace entity @s hotbar.1 with adrift:rain_catcher");
            command("item replace entity @s hotbar.2 with adrift:sail");
            command("item replace entity @s hotbar.3 with adrift:cup");
            command("adrifttest raincatcher 20");
            command("weather rain");
            select(player, 0);
            stand(player, ship, 0, 0);
        }
        // A salvaged plan, studied, teaches its recipe and is used up.
        if (since == 956) {
            // Looking down at the deck, as a player studying something on the raft would be.
            player.setXRot(80);
            log("about to study the plan: holding " + player.getMainHandItem() + ", aiming at " + RaftInput.aim(mc, player, false));
        }
        if (since == 958) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 966) {
            log("a plan studied: rain catcher learned " + learnedResults(mc, player).contains("rain_catcher") + ", the plan left "
                    + player.getInventory().countItem(dev.adrift.registry.ModRegistry.PLAN_RAIN_CATCHER.get()));
            select(player, 1);
        }
        // A rain catcher on the deck, in the rain, fills with fresh water; a cup dips it out.
        if (since == 967) {
            // A free cell of the deck to stand on, with two more beside it (open sky over them: on the raft, nothing over
            // them) for the rain catcher and the square sail.
            free.clear();
            java.util.List<BlockPos> open = new java.util.ArrayList<>();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 3; z++) {
                    if (!ship.blockAt(new BlockPos(x, 0, z)).isAir() && ship.blockAt(new BlockPos(x, 1, z)).isAir() && ship.blockAt(new BlockPos(x, 2, z)).isAir()
                            && ship.blockAt(new BlockPos(x, 3, z)).isAir()) {
                        open.add(new BlockPos(x, 1, z));
                    }
                }
            }
            for (BlockPos at : open) {
                java.util.List<BlockPos> beside = new java.util.ArrayList<>();
                for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    if (open.contains(at.offset(step[0], 0, step[1]))) beside.add(at.offset(step[0], 0, step[1]));
                }
                if (beside.size() >= 2) {
                    free.add(beside.get(0));
                    free.add(beside.get(1));
                    standAt = at;
                    break;
                }
            }
            log("free cells of the deck for a rain catcher and a square sail: " + free + ", standing at " + standAt);
        }
        if (since == 967 && free.size() == 2) stand(player, ship, standAt.getX(), standAt.getZ());
        if (since == 968 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)));
        if (since == 972 && free.size() == 2) {
            log("a rain catcher placed on the deck: " + ship.blockAt(free.get(0)));
            select(player, 2);
            sailsBefore = ship.sails();
        }
        if (since == 973 && free.size() == 2) stand(player, ship, standAt.getX(), standAt.getZ());
        if (since == 974 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(1)));
        if (since == 980 && free.size() == 2) {
            log("a sail put up: " + ship.blockAt(free.get(1)) + ", over it " + ship.blockAt(free.get(1).above()) + " and " + ship.blockAt(free.get(1).above(2))
                    + "; sails " + sailsBefore + " -> " + ship.sails());
        }
        if (since == 983 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(1)).add(0, 1.5, 0));
        if (since == 987 && free.size() == 2) {
            log("the sail clicked: " + ship.blockAt(free.get(1).above(2)) + ", the raft's sails set " + ship.sailSet());
        }
        if (since == 1036 && free.size() == 2) {
            stand(player, ship, standAt.getX(), standAt.getZ());
            aimAt(player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.6, 0));
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (since == 1038 && free.size() == 2) shot("24_a_rain_catcher_and_a_square_sail");
        if (since == 1039) mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (since == 1040 && free.size() == 2) {
            log("the rain catcher after 68 ticks of rain: " + ship.blockAt(free.get(0)));
            select(player, 3);
        }
        if (since == 1041 && free.size() == 2) stand(player, ship, standAt.getX(), standAt.getZ());
        if (since == 1042 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.5, 0));
        if (since == 1046) {
            if (free.size() == 2) log("a cup dipped in the rain catcher: holding " + player.getMainHandItem() + ", the catcher now " + ship.blockAt(free.get(0)));
            command("weather clear");
            for (BlockPos cell : free) {
                BlockPos at = ship.origin().offset(cell);
                command("execute in adrift:hold run setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " air");
            }
            command("clear @s");
            drift = ship.position();
        }
        // A chart table on the deck says where the next dark light is; an iron hook goes out further; and a wreck, on the
        // rocks beside an island built behind the drifting raft, holds the ship's log and a plan in her captain's chest.
        if (since == 1050) {
            command("item replace entity @s hotbar.0 with adrift:chart_table");
            command("item replace entity @s hotbar.1 with adrift:iron_hook");
            select(player, 0);
            Vec3 away = drift.subtract(ship.position()).multiply(1, 0, 1);
            away = away.lengthSqr() > 1.0E-4 ? away.normalize() : new Vec3(1, 0, 0);
            BlockPos at = BlockPos.containing(ship.position().add(away.scale(50)));
            wreckIsland = at;
            command("adrifttest wreck " + at.getX() + " " + at.getZ());
        }
        if (since == 1054 && free.size() == 2) stand(player, ship, standAt.getX(), standAt.getZ());
        if (since == 1056 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)));
        if (since == 1060 && free.size() == 2) {
            log("a chart table placed on the deck: " + ship.blockAt(free.get(0)));
            useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.85, 0));
        }
        if (since == 1066) {
            select(player, 1);
            stand(player, ship, 0, 0);
            // Out over the water, level: away from the raft's middle, past its far side.
            player.setYRot(ship.getYRot());
            player.setXRot(-12);
        }
        if (since == 1068) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 1098) {
            var hook = dev.adrift.flotsam.HookEntity.clientOut(player);
            log("an iron hook thrown: " + (hook == null ? "none out" : "out as " + hook.kind() + ", " + String.format(java.util.Locale.ROOT, "%.1f", hook.distanceTo(player))
                    + " blocks off"));
            KeyMapping.click(mc.options.keyUse.getKey());
        }
        if (since == 1140) {
            log("the iron hook reeled in: one still out " + (dev.adrift.flotsam.HookEntity.clientOut(player) != null) + ", holding " + player.getMainHandItem());
            if (wreck != null) {
                // Out from the island, a little above her, looking back at her.
                command("effect give @s minecraft:night_vision 30 0 true");
                Vec3 out = Vec3.atCenterOf(wreck).subtract(Vec3.atCenterOf(wreckIsland)).multiply(1, 0, 1).normalize();
                Vec3 eye = Vec3.atCenterOf(wreck).add(out.scale(9)).add(0, 3, 0);
                command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %d %d %d", eye.x, eye.y, eye.z, wreck.getX(), wreck.getY(), wreck.getZ()));
            }
        }
        if (since == 1150 && wreck != null) mc.options.hideGui = true;
        if (since == 1152 && wreck != null) shot("25_a_wreck");
        if (since == 1153) mc.options.hideGui = false;
        if (since == 1156) {
            tp(ship.localToWorld(new Vec3(0, 1, 0)));
            command("effect clear @s minecraft:night_vision");
        }
        if (since == 1162) {
            stand(player, ship, 0, 0);
            for (BlockPos cell : free) {
                BlockPos at = ship.origin().offset(cell);
                command("execute in adrift:hold run setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " air");
            }
            command("clear @s");
        }
        // The drowned tower, built beside the raft's course: its pockets stay dry (water can't rise into them), its hall's
        // chest holds the tablets; a diver in it wearing the diving mask loses breath a third as fast, and the eel stays out.
        if (since == 1166) {
            Vec3 away = drift.subtract(ship.position()).multiply(1, 0, 1);
            away = away.lengthSqr() > 1.0E-4 ? away.normalize() : new Vec3(1, 0, 0);
            BlockPos at = BlockPos.containing(ship.position().add(new Vec3(away.z, 0, -away.x).scale(45)));
            command("adrifttest tower " + at.getX() + " " + at.getZ());
        }
        if (since == 1240) command("adrifttest tower check");
        // The lower lab: Dr. Varga's pass from the hall's chest opens its bulkhead, and the observatory's data is the player's.
        if (since == 1242) command("adrifttest lab");
        if (since == 1246 && pocket != null) {
            command("item replace entity @s armor.head with adrift:diving_mask");
            command("effect give @s minecraft:night_vision 60 0 true");
            // Into the water under the pocket, a floor down.
            command("tp @s " + (pocket.getX() + 0.5) + " " + (pocket.getY() - 5) + " " + (pocket.getZ() + 0.5) + " 0 0");
        }
        if (since == 1252 && pocket != null) {
            airBefore = player.getAirSupply();
            command("adrifttest tower check");
        }
        if (since == 1312 && pocket != null) {
            log(String.format("in the drowned tower's water for 60 ticks wearing the diving mask: air %d -> %d", airBefore, player.getAirSupply()));
            // The faceplate's overlay is drawn with the HUD, so it stays; the chat goes.
            mc.gui.getChat().clearMessages(false);
        }
        if (since == 1314 && pocket != null) shot("26a_through_the_diving_mask");
        if (since == 1316 && pocket != null) {
            command("tp @s " + (pocket.getX() + 0.5) + " " + (pocket.getY() - 2.2) + " " + (pocket.getZ() + 0.5) + " 180 -10");
        }
        if (since == 1322 && pocket != null) {
            log("up into the pocket: head in water " + player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) + ", air " + player.getAirSupply());
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
        if (since == 1326 && pocket != null) shot("26b_in_a_pocket_of_the_drowned_tower");
        if (since == 1328) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            command("item replace entity @s armor.head with air");
            mc.options.hideGui = false;
            tp(ship.localToWorld(new Vec3(0, 1, 0)));
            command("effect clear @s minecraft:night_vision");
        }
        // A fish trap lashed onto the water beside the raft catches fish; a paddle wheel fed a driftwood counts as two sails
        // and burns only while the raft's driven forward.
        if (since == 1334) {
            stand(player, ship, 1, -1);
            command("item replace entity @s hotbar.0 with adrift:fish_trap");
            command("item replace entity @s hotbar.1 with adrift:paddle_wheel");
            command("item replace entity @s hotbar.2 with adrift:driftwood 4");
            command("adrifttest fishtrap 20");
            select(player, 0);
        }
        if (since == 1338) useAt(mc, player, ship, new Vec3(1, 1, -2));
        if (since == 1342) log("a fish trap lashed onto the water beside the raft: " + ship.blockAt(new BlockPos(1, 0, -2)));
        if (since == 1344 && free.size() == 2) {
            stand(player, ship, standAt.getX(), standAt.getZ());
            select(player, 1);
            sailsBefore = ship.engines();
        }
        if (since == 1346 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)));
        if (since == 1350 && free.size() == 2) {
            log("a paddle wheel placed on the deck: " + ship.blockAt(free.get(0)) + ", engines burning " + sailsBefore + " -> " + ship.engines());
            select(player, 2);
        }
        if (since == 1352 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.6, 0));
        if (since == 1358 && free.size() == 2) {
            log("the paddle wheel fed a driftwood: " + ship.blockAt(free.get(0)) + ", engines burning " + ship.engines() + ", the helm's top speed " + ship.topSpeed());
            command("adrift raft go 0.2 0");
        }
        if (since == 1374 && free.size() == 2) {
            aimAt(player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.5, 0));
            mc.gui.getChat().clearMessages(false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (since == 1377 && free.size() == 2) shot("27_a_paddle_wheel_driving_the_raft");
        if (since == 1378) mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (since == 1380 && free.size() == 2) {
            log("the raft driven forward: the paddle wheel " + ship.blockAt(free.get(0)));
            command("adrift raft go 0 0");
        }
        if (since == 1400 && free.size() == 2) {
            log("the raft stopped: the paddle wheel " + ship.blockAt(free.get(0)));
            stand(player, ship, 1, -1);
        }
        if (since == 1404) useAt(mc, player, ship, new Vec3(1, 0.5, -2));
        if (since == 1410) {
            StringBuilder caught = new StringBuilder();
            if (mc.player.containerMenu != mc.player.inventoryMenu) {
                for (int i = 0; i < 9; i++) {
                    var stack = mc.player.containerMenu.getSlot(i).getItem();
                    if (!stack.isEmpty()) caught.append(' ').append(stack.getCount()).append(' ').append(stack.getItem());
                }
            }
            log("the fish trap after 70 ticks on the water: screen " + screenName(mc) + ", holding" + caught);
            mc.setScreen(null);
            for (BlockPos cell : new BlockPos[] {new BlockPos(1, 0, -2), free.isEmpty() ? null : free.get(0)}) {
                if (cell == null) continue;
                BlockPos at = ship.origin().offset(cell);
                command("execute in adrift:hold run setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " air");
            }
            command("clear @s");
        }
        // A planter on the deck: wheat seeds planted, watered once with fresh water, grow to be harvested; a warding
        // lantern lit keeps the eel off the raft and off a swimmer beside it.
        if (since == 1414 && free.size() == 2) {
            stand(player, ship, standAt.getX(), standAt.getZ());
            command("item replace entity @s hotbar.0 with adrift:planter");
            command("item replace entity @s hotbar.1 with minecraft:wheat_seeds 2");
            command("item replace entity @s hotbar.2 with adrift:fresh_water_cup");
            command("item replace entity @s hotbar.3 with adrift:ward_lantern");
            command("item replace entity @s hotbar.4 with adrift:driftwood 2");
            command("adrifttest planter 4");
            select(player, 0);
        }
        if (since == 1418 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)));
        if (since == 1421 && free.size() == 2) select(player, 1);
        if (since == 1423 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.7, 0));
        if (since == 1426 && free.size() == 2) {
            log("wheat planted in a planter: " + ship.blockAt(free.get(0)));
            select(player, 2);
        }
        if (since == 1428 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.7, 0));
        if (since == 1432 && free.size() == 2) {
            log("the planter watered: " + ship.blockAt(free.get(0)) + ", holding " + player.getMainHandItem());
            select(player, 3);
        }
        if (since == 1434 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(1)));
        if (since == 1438 && free.size() == 2) select(player, 4);
        if (since == 1440 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(1)).add(0, 0.5, 0));
        if (since == 1444 && free.size() == 2) {
            log("a warding lantern fed a driftwood: " + ship.blockAt(free.get(1)));
            command("adrifttest ward");
        }
        if (since == 1448) {
            // Into the sea beside the raft, within the lantern's light.
            Vec3 side = ship.localToWorld(new Vec3(0, 0, 6));
            command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", side.x, ship.getY() - 1.5, side.z));
        }
        if (since == 1452) command("adrifttest ward");
        if (since == 1456) tp(ship.localToWorld(new Vec3(0, 1, 0)));
        if (since == 1460 && free.size() == 2) {
            stand(player, ship, standAt.getX(), standAt.getZ());
            log("the planter after 80 ticks: " + ship.blockAt(free.get(0)));
            wheatBefore = player.getInventory().countItem(net.minecraft.world.item.Items.WHEAT);
            select(player, 5);
        }
        if (since == 1462 && free.size() == 2) {
            mc.gui.getChat().clearMessages(false);
            aimAt(player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 1.2, 0));
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (since == 1465 && free.size() == 2) shot("28_a_planter_and_a_warding_lantern");
        if (since == 1466) mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (since == 1468 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.7, 0));
        if (since == 1472 && free.size() == 2) {
            log("the wheat harvested: the planter " + ship.blockAt(free.get(0)) + ", wheat " + wheatBefore + " -> "
                    + player.getInventory().countItem(net.minecraft.world.item.Items.WHEAT));
            for (BlockPos cell : free) {
                BlockPos at = ship.origin().offset(cell);
                command("execute in adrift:hold run setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " air");
            }
            command("clear @s");
        }
        if (since == 1476) {
            stand(player, ship, 0, 0);
            command("adrifttest place 1 1 -2");
            command("adrifttest place 1 0 -2");
            command("adrifttest place -1 2 0");
        }
        // An infuser on the deck, through its screen (John's calls: what's to be infused above, what with below; two steps):
        // iron nuggets and charcoal make carbon steel nuggets; those below and raft planks above make carbon-infused planks,
        // and a hook a carbon hook.
        if (since == 1482 && free.size() == 2) {
            stand(player, ship, standAt.getX(), standAt.getZ());
            command("item replace entity @s hotbar.0 with adrift:infuser");
            command("item replace entity @s hotbar.1 with minecraft:iron_nugget 3");
            command("item replace entity @s hotbar.2 with minecraft:charcoal 1");
            command("item replace entity @s hotbar.3 with adrift:raft_plank 2");
            command("item replace entity @s hotbar.4 with air");
            command("item replace entity @s hotbar.5 with adrift:hook");
            command("item replace entity @s hotbar.6 with adrift:driftwood 2");
            command("adrifttest infuser 6");
            select(player, 0);
        }
        if (since == 1486 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)));
        // Its campfire fed a driftwood through its side, as the still's is (John's call: what's powered runs on campfires).
        if (since == 1488 && free.size() == 2) select(player, 6);
        if (since == 1489 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.6, 0));
        if (since == 1490 && free.size() == 2) select(player, 4);
        if (since == 1491 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.6, 0));
        if (since == 1495 && mc.player.containerMenu instanceof dev.adrift.survival.InfuserMenu menu) {
            // The hotbar's slots follow the infuser's three and the inventory's twenty-seven.
            mc.gameMode.handleContainerInput(menu.containerId, 31, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
            mc.gameMode.handleContainerInput(menu.containerId, 32, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        }
        if (since == 1499) {
            log("the infuser's screen (" + screenName(mc) + "), iron nuggets and charcoal shift-clicked in: "
                    + (mc.player.containerMenu instanceof dev.adrift.survival.InfuserMenu menu ? menu.getSlot(0).getItem() + " above, carbon stored " + menu.carbon()
                    + ", its campfire's fuel " + menu.fuel() + " ticks" : "no infuser screen") + "; driftwood left " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.DRIFTWOOD.get()));
        }
        // The screen as a piece is about halfway through, its bar half filled.
        if (since >= 1497 && since <= 1522 && !infuserShot && mc.player.containerMenu instanceof dev.adrift.survival.InfuserMenu menu
                && menu.progress() >= 0.4F && menu.progress() <= 0.8F) {
            infuserShot = true;
            log("the infuser's bar at " + Math.round(menu.progress() * 100) + "%");
            shot("29_the_infusers_screen");
        }
        if (since == 1524 && mc.player.containerMenu instanceof dev.adrift.survival.InfuserMenu menu) {
            log("the first step: made " + menu.getSlot(2).getItem() + ", carbon left " + menu.carbon());
            mc.gameMode.handleContainerInput(menu.containerId, 2, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
            for (int i = 3; i < menu.slots.size(); i++) {
                if (menu.getSlot(i).getItem().is(dev.adrift.registry.ModRegistry.CARBON_STEEL_NUGGET.get())) {
                    mc.gameMode.handleContainerInput(menu.containerId, i, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
                    break;
                }
            }
            mc.gameMode.handleContainerInput(menu.containerId, 33, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        }
        if (since == 1546 && mc.player.containerMenu instanceof dev.adrift.survival.InfuserMenu menu) {
            log("the second step: made " + menu.getSlot(2).getItem() + ", carbon steel left " + menu.steel());
            mc.gameMode.handleContainerInput(menu.containerId, 2, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
            mc.gameMode.handleContainerInput(menu.containerId, 35, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        }
        if (since == 1558 && mc.player.containerMenu instanceof dev.adrift.survival.InfuserMenu menu) {
            log("a hook infused with carbon steel: made " + menu.getSlot(2).getItem() + "; carbon-infused planks carried "
                    + player.getInventory().countItem(dev.adrift.registry.ModRegistry.REINFORCED_RAFT_PLANK_ITEM.get()));
            mc.setScreen(null);
            BlockPos at = ship.origin().offset(free.get(0));
            command("execute in adrift:hold run setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " air");
            command("clear @s");
        }
        // The radio (John's call: the way to each island found by tuning in a code on a set with a battery and aerials):
        // its plan studied teaches the set; a direction finder on the deck with two aerial masts near and a brine cell in,
        // switched on, wants a third; with it, its dials turned to the Second Light's frequency, its needle points to her
        // from the raft; a frequency nobody sends on is static; its cell run down switches it off; and the cell's recipes
        // make a charged cell from seawater, a bottle's or a cup's, leaving the bottle or cup.
        if (since == 1562) {
            command("adrifttest radio");
            command("adrifttest radio craft");
            command("item replace entity @s hotbar.0 with adrift:plan_direction_finder");
            command("item replace entity @s hotbar.1 with adrift:brine_cell");
            select(player, 0);
            stand(player, ship, standAt.getX(), standAt.getZ());
            player.setXRot(80);
        }
        if (since == 1564) KeyMapping.click(mc.options.keyUse.getKey());
        if (since == 1570 && free.size() == 2) {
            var learned = learnedResults(mc, player);
            log("the direction finder's plan studied: the finder learned " + learned.contains("direction_finder") + ", the aerial mast " + learned.contains("aerial_mast")
                    + ", the brine cell " + learned.contains("brine_cell") + "; the plan left " + player.getInventory().countItem(dev.adrift.registry.ModRegistry.PLAN_DIRECTION_FINDER.get()));
            BlockPos finder = ship.origin().offset(free.get(0)), mast = ship.origin().offset(free.get(1));
            command("execute in adrift:hold run setblock " + finder.getX() + " " + finder.getY() + " " + finder.getZ() + " adrift:direction_finder[facing=south]");
            for (int up = 0; up < 2; up++) command("execute in adrift:hold run setblock " + mast.getX() + " " + (mast.getY() + up) + " " + mast.getZ() + " adrift:aerial_mast");
            select(player, 1);
        }
        if (since == 1574 && free.size() == 2) useAt(mc, player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0, 0.5, 0));
        if (since == 1578 && mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu) {
            // The cell shift-clicked in (the hotbar's slots follow the finder's one and the inventory's twenty-seven), switched on.
            mc.gameMode.handleContainerInput(menu.containerId, 29, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
            mc.gameMode.handleInventoryButtonClick(menu.containerId, dev.adrift.story.DirectionFinderMenu.SWITCH);
        }
        if (since == 1590) {
            log("the direction finder with two aerial masts: " + (mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu
                    ? "on " + menu.on() + ", " + menu.status() + ", aerials " + menu.aerials() + ", charge " + menu.charge() + "%, the cell " + menu.getSlot(0).getItem()
                    : "no finder screen (" + screenName(mc) + ")"));
            if (free.size() == 2) {
                BlockPos mast = ship.origin().offset(free.get(1));
                command("execute in adrift:hold run setblock " + mast.getX() + " " + (mast.getY() + 2) + " " + mast.getZ() + " adrift:aerial_mast");
            }
        }
        // Its dials turned to the Second Light's frequency, each figure up from where it stands.
        if (since == 1594 && radioFrequency > 0 && mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu) {
            String figures = String.format("%04d", radioFrequency), now = String.format("%04d", menu.frequency());
            for (int digit = 0; digit < 4; digit++) {
                int turns = Math.floorMod((figures.charAt(digit) - '0') - (now.charAt(digit) - '0'), 10);
                for (int i = 0; i < turns; i++) mc.gameMode.handleInventoryButtonClick(menu.containerId, digit);
            }
        }
        if (since == 1606) {
            if (mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu) {
                int off = Math.abs(Math.floorMod(menu.bearing() - radioBearing + 180, 360) - 180);
                log("the direction finder tuned to " + menu.frequency() + " (the Second Light's " + radioFrequency + "): " + menu.status() + ", the station "
                        + (menu.station() < 0 ? "none" : dev.adrift.world.Lighthouses.stationName(menu.station())) + ", bearing " + menu.bearing()
                        + " (truly " + radioBearing + ", " + off + " off), signal " + menu.strength() + " of 5 at about " + radioDistance + " blocks, aerials " + menu.aerials());
                // Its radar: the islands round the raft, the tuned station's blip at its distance and bearing off the bow.
                var view = dev.adrift.client.RadarClient.view(mc, 1.0F);
                if (view == null) {
                    log("the radar: no scan");
                } else {
                    var seen = dev.adrift.client.RadarClient.seen(view);
                    long islands = seen.stream().filter(b -> b.blip().kind() == dev.adrift.story.Radar.ISLAND).count();
                    long lights = seen.stream().filter(b -> b.blip().kind() == dev.adrift.story.Radar.LIGHT || b.blip().kind() == dev.adrift.story.Radar.LIT).count();
                    var tuned = seen.stream().filter(dev.adrift.client.RadarClient.Seen::tuned).findFirst();
                    int offBow = (int) Math.round(Math.toDegrees(Math.atan2(Math.sin(Math.toRadians(radioBearing - view.heading())), Math.cos(Math.toRadians(radioBearing - view.heading())))));
                    log("the radar: " + seen.size() + " blips (" + islands + " small islands, " + lights + " lights' islands), up the raft's heading "
                            + Math.round(view.heading()) + " (aboard " + view.aboard() + "); the tuned station's blip " + tuned.map(b -> Math.round(b.distance()) + " blocks off, "
                            + Math.round(Math.toDegrees(b.angle())) + " degrees from straight up").orElse("missing") + " (truly about " + radioDistance + ", " + offBow + ")");
                }
            } else {
                log("no finder screen to tune (" + screenName(mc) + ")");
            }
            mc.gui.getChat().clearMessages(false);
        }
        if (since == 1608) shot("44_the_direction_finder");
        // A frequency nobody sends on: the units turned up (twice, if once lands on another station).
        if (since == 1612 && mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu) {
            mc.gameMode.handleInventoryButtonClick(menu.containerId, 3);
        }
        if (since == 1618 && mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu
                && menu.status() == dev.adrift.story.DirectionFinderBlockEntity.Status.TUNED) {
            mc.gameMode.handleInventoryButtonClick(menu.containerId, 3);
        }
        if (since == 1624) {
            if (mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu) {
                log("the direction finder off its station, on " + menu.frequency() + ": " + menu.status());
            }
            if (free.size() == 2) {
                BlockPos finder = ship.origin().offset(free.get(0));
                command("adrifttest radio drain " + finder.getX() + " " + finder.getY() + " " + finder.getZ());
            }
        }
        if (since == 1640) {
            log("the direction finder's cell run down: " + (mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu
                    ? "on " + menu.on() + ", " + menu.status() + ", charge " + menu.charge() + "%" : "no finder screen"));
            mc.setScreen(null);
            // Seen on the deck from the raft's middle: the set and its masts.
            stand(player, ship, 0, 0);
        }
        if (since == 1642 && free.size() == 2) {
            aimAt(player, ship, Vec3.atLowerCornerOf(free.get(0)).add(0.5, 0.8, 0.5));
        }
        if (since == 1644) shot("45_the_radio_on_the_deck");
        if (since == 1648 && free.size() == 2) {
            BlockPos finder = ship.origin().offset(free.get(0)), mast = ship.origin().offset(free.get(1));
            command("execute in adrift:hold run setblock " + finder.getX() + " " + finder.getY() + " " + finder.getZ() + " air");
            for (int up = 2; up >= 0; up--) command("execute in adrift:hold run setblock " + mast.getX() + " " + (mast.getY() + up) + " " + mast.getZ() + " air");
            command("clear @s");
        }
        if (since == 1652) predPhase = 0;
    }

    /** What the player has learned to make: the results of the recipes in their book. */
    private static java.util.Set<String> learnedResults(Minecraft mc, LocalPlayer player) {
        var context = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(mc.level);
        java.util.Set<String> results = new java.util.TreeSet<>();
        for (var collection : player.getRecipeBook().getCollections()) {
            for (var recipe : collection.getRecipes()) {
                var result = recipe.display().result().resolveForFirstStack(context);
                if (!result.isEmpty()) results.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).getPath());
            }
        }
        return results;
    }

    private static int planks, meatBefore, sailsBefore;
    private static final java.util.List<BlockPos> free = new java.util.ArrayList<>();
    private static BlockPos standAt = BlockPos.ZERO;
    private static BlockPos wreck, wreckIsland = BlockPos.ZERO, pocket;
    private static int airBefore, wheatBefore;
    private static boolean infuserShot;
    private static int radioFrequency, radioBearing, radioDistance;
    private static int puzzleN = -1, puzzleStage, puzzleSince;
    private static int stormAt = -1, overboard;
    /** The First Light's views (see ADRIFT_TEST_FIRSTLIGHT): when they began, where her things are, and which view's next. */
    private static int firstAt = -1, firstView, firstSince;
    private static int[] firstPlaces;
    private static final java.util.List<int[]> firstFires = new java.util.ArrayList<>();

    /** A camera spot and where it looks, as offsets from the light's middle and heights above its water. */
    private record View(String name, double ex, double ey, double ez, double fx, double fy, double fz) {}

    private static void firstLightViews(Minecraft mc, LocalPlayer player, int since) {
        if (since == 2) {
            command("adrifttest lighthouse 0 0 300");
            command("adrifttest firstlight");
        }
        if (lighthouse == null || firstPlaces == null) {
            if (since > 2 && waited++ < 1200) clockHeld = true;
            if (waited == 1200) log("the First Light wasn't built");
            firstSince = since;
            return;
        }
        int floor = dev.adrift.world.Lighthouses.hutFloor(0), base = dev.adrift.world.Lighthouses.towerFloor(0);
        int bx = firstPlaces[0], bz = firstPlaces[1];
        java.util.List<View> views = new java.util.ArrayList<>(java.util.List.of(
                new View("overview", 62, 44, -58, 6, 10, 2),
                new View("from_the_sea", 92, 6, 26, 0, 14, 0),
                new View("the_cove", bx + 22, 7, bz - 16, bx, 2, bz + 2),
                new View("the_jetty", bx + 20, 4, bz + 14, bx + 6, 1, bz + 5),
                new View("the_boathouse", bx - 3, 4, bz - 1.5, bx + 3, -1, bz + 1),
                new View("the_cottage", -6, floor + 4, -12, 6.5, floor + 2, 0.5),
                new View("inside_the_cottage", 6.5, floor + 0.8, 3.2, 6.5, floor + 0.6, -3),
                new View("the_tower_door", 0.5, base + 1.6, 7.5, 0.5, base + 1, 2.5),
                new View("inside_the_tower", 0.5, base + 0.4, 1.4, 0.5, base + 7, -1.5),
                new View("the_steps", 13, floor + 2, 0, 34, 2, 0)));
        if (!firstFires.isEmpty()) {
            int[] fire = firstFires.getFirst();
            views.add(new View("a_fire", fire[0] + 5, 0, fire[1] + 5, fire[0] + 0.5, -100, fire[1] + 0.5));
        }
        if (firstView >= views.size()) {
            if (since - firstSince == 20) {
                report(mc, player, "done");
                mc.stop();
            }
            return;
        }
        View view = views.get(firstView);
        int at = since - firstSince;
        if (at == 1) {
            double ey = view.ey(), fy = view.fy();
            if (view.name().equals("a_fire")) {
                // The fire stands on its plinth, wherever the rock is: find it, and look at it from beside and above.
                BlockPos found = findIn(mc, (int) Math.floor(view.fx()), (int) Math.floor(view.fz()), dev.adrift.registry.ModRegistry.BRAZIER.get());
                fy = found == null ? 20 : found.getY() - lighthouse[2] + 0.5;
                ey = fy + 3;
            }
            Vec3 eye = lightAt(view.ex(), ey, view.ez());
            Vec3 focus = lightAt(view.fx(), fy, view.fz());
            command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z));
            mc.options.hideGui = true;
        }
        if (at == 70) shot("52_first_light_" + view.name());
        if (at == 72) {
            mc.options.hideGui = false;
            firstView++;
            firstSince = since;
        }
    }
    /** The journey mode: when it began, which stage it's on, since when, and where the place stands (from the command). */
    private static int journeyAt = -1, journeyIndex, journeySince, journeyPhase;
    private static int[] journeyTarget;
    private static final String[] JOURNEYS = System.getenv("ADRIFT_TEST_JOURNEYS") != null ? System.getenv("ADRIFT_TEST_JOURNEYS").split(",")
            : new String[] {"light 1", "light 2", "light 3", "light 4", "light 5", "light 6", "light 7", "light 8", "light 9", "tower", "rise"};

    /**
     * The journey commands (see ADRIFT_TEST_JOURNEY), to each stage in turn: the raft berthed off the place and the player
     * aboard it, its fittings and the player's kit as at that stage, the First Light's lamp and vault as the story has
     * them, and a picture of the place from the deck.
     */
    private static final java.util.List<String[]> braziersSeen = new java.util.ArrayList<>();
    private static int brazierShot = -1, brazierSince;

    private static void journeyStep(Minecraft mc, LocalPlayer player) {
        // ADRIFT_TEST_BRAZIERS: after the journeys, the First Light's braziers found and each photographed from beside it.
        if (journeyIndex >= JOURNEYS.length && System.getenv("ADRIFT_TEST_BRAZIERS") != null && brazierShot < 3) {
            int since = tick - brazierSince;
            if (brazierShot < 0) {
                command("adrifttest braziers");
                brazierShot = 0;
                brazierSince = tick;
            } else if (brazierShot < braziersSeen.size()) {
                String[] seen = braziersSeen.get(brazierShot);
                int bx = Integer.parseInt(seen[1]), by = Integer.parseInt(seen[2]), bz = Integer.parseInt(seen[3]);
                if (since == 20) command(String.format(java.util.Locale.ROOT, "tp @s %d %d %d facing %d %.1f %d", bx + 5, by + 2, bz + 5, bx, by - 1.12, bz));
                if (since == 120) {
                    mc.options.hideGui = true;
                    shot("51_brazier_" + seen[0]);
                }
                if (since == 124) {
                    mc.options.hideGui = false;
                    brazierShot++;
                    brazierSince = tick;
                }
            } else if (since > 100) {
                brazierShot = 3;
            }
            return;
        }
        if (journeyIndex >= JOURNEYS.length) {
            if (tick - journeySince == 20) {
                report(mc, player, "done");
                mc.stop();
            }
            return;
        }
        String stage = JOURNEYS[journeyIndex];
        int since = tick - journeySince;
        RaftEntity ship = raft(mc, player);
        switch (journeyPhase) {
            case 0 -> {
                journeyTarget = null;
                command("adrift journey " + stage);
                journeyPhase = 1;
                journeySince = tick;
            }
            case 1 -> {
                if (since % 40 == 0 && since <= 400) {
                    StringBuilder rafts = new StringBuilder();
                    for (var entity : mc.level.entitiesForRendering()) {
                        if (entity instanceof RaftEntity known) rafts.append(String.format(java.util.Locale.ROOT, " [%.0f %.0f %.0f, %d blocks]", known.getX(), known.getY(), known.getZ(), known.grid().size()));
                    }
                    log(String.format(java.util.Locale.ROOT, "journey %s t=%d: the player at %.1f %.1f %.1f (in water %s), rafts known:%s", stage, since,
                            player.getX(), player.getY(), player.getZ(), player.isInWater(), rafts));
                }
                boolean aboard = ship != null && ship.isAboard(player.position(), ship.position(), ship.getYRot());
                boolean there = journeyTarget != null && ship != null && Math.hypot(ship.getX() - journeyTarget[0], ship.getZ() - journeyTarget[1]) < 400;
                if ((there && aboard && since > 160) || since > 1600) {
                    java.util.Map<String, Integer> blocks = new java.util.TreeMap<>();
                    if (ship != null) {
                        for (var state : ship.grid().values()) {
                            blocks.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), 1, Integer::sum);
                        }
                    }
                    var inventory = player.getInventory();
                    int charts = 0, letters = 0, parts = 0;
                    for (var stack : inventory.getNonEquipmentItems()) {
                        var book = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
                        if (book != null && book.title().raw().equals("Keeper's Chart")) charts++;
                        if (book != null && book.title().raw().equals("A Letter")) letters++;
                        for (var part : dev.adrift.registry.ModRegistry.RESONATOR_PARTS) if (stack.is(part.get())) parts += stack.getCount();
                    }
                    log(String.format(java.util.Locale.ROOT, "journey %s after %d ticks: aboard %s, the raft %.0f blocks from the place, its blocks %s; carrying lenses %d,"
                                    + " charts %d, parts %d, a diving mask %s, the resonator %s, the data %s, the letter %d, an iron hook %s",
                            stage, since, aboard, ship == null || journeyTarget == null ? -1.0 : Math.hypot(ship.getX() - journeyTarget[0], ship.getZ() - journeyTarget[1]),
                            blocks, inventory.countItem(dev.adrift.registry.ModRegistry.LAMP_LENS.get()), charts, parts,
                            inventory.countItem(dev.adrift.registry.ModRegistry.DIVING_MASK.get()) > 0,
                            inventory.countItem(dev.adrift.registry.ModRegistry.FAULT_RESONATOR_ITEM.get()) > 0,
                            inventory.countItem(dev.adrift.registry.ModRegistry.OBSERVATORY_DATA.get()) > 0, letters,
                            inventory.countItem(dev.adrift.registry.ModRegistry.IRON_HOOK.get()) > 0));
                    command("adrifttest lamp 0");
                    // The place from the deck: turned to it, looking a little up.
                    if (journeyTarget != null) {
                        player.setYRot((float) Math.toDegrees(Math.atan2(-(journeyTarget[0] + 0.5 - player.getX()), journeyTarget[1] + 0.5 - player.getZ())));
                        player.setXRot(stage.equals("tower") ? 25 : -6);
                    }
                    mc.options.hideGui = true;
                    mc.gui.getChat().clearMessages(false);
                    journeyPhase = 2;
                    journeySince = tick;
                }
            }
            case 2 -> {
                if (since == 60) shot("50_journey_" + stage.replace(' ', '_'));
                if (since == 64) {
                    mc.options.hideGui = false;
                    journeyIndex++;
                    journeyPhase = 0;
                    journeySince = tick;
                }
            }
            default -> { }
        }
    }
    private static Vec3 standMark;

    /**
     * Storms at sea (see ADRIFT_TEST_STORMS): the raft fitted out (planks, a sail set full, a rain catcher, the anchor up),
     * a category 4 hurricane pinned with the raft near its eyewall; the gale furls the sail, the wind drives the raft (as
     * its push says) with the anchor up and drags it with it down, the sea rises and the raft rocks, a player standing
     * holds on half against the wind and crouching wholly (staying aboard through it), a wave cracks a plank, the rain
     * catcher fills in its rain; the eel's visits come faster, and sent it chews through two planks; a school of gnawfins
     * nibbles the planks, and stabbed from the deck's edge they die; the radar shows the hurricane; then, the storm
     * cleared, the school goes, and a player crouching and then standing on the deck as the helm drives the raft at full
     * speed stays where they are.
     */
    private static void stormStep(Minecraft mc, LocalPlayer player, int since) {
        RaftEntity ship = raft(mc, player);
        if (since > 20 && ship != null && !ship.isAboard(player.position(), ship.position(), ship.getYRot()) && overboard++ < 3) {
            log("off the raft at t=" + since + ", at local " + ship.worldToLocal(player.position()));
        }
        // Every half second: how fast the raft goes, and where the player stands on it (for the server's movement checks).
        if (since % 10 == 0 && ship != null && since > 0 && since < 604) {
            Vec3 local = ship.worldToLocal(player.position());
            log(String.format(java.util.Locale.ROOT, "storm t=%d: the raft %.3f a tick, the sea %.2f; the player at %.2f %.2f %.2f on it, crouching %s, onGround %s",
                    since, ship.position().distanceTo(new Vec3(ship.xo, ship.yo, ship.zo)), ship.sea(), local.x, local.y, local.z, player.isShiftKeyDown(), player.onGround()));
        }
        switch (since) {
            case 0 -> {
                command("adrifttest storm setup");
                command("adrifttest raincatcher 20");
            }
            case 20 -> {
                // Crouching from the start, holding on.
                mc.options.keyShift.setDown(true);
                command("adrifttest storm hurricane 85");
            }
            case 160 -> command("adrifttest storm drift 100");
            case 280 -> {
                log("the sea in this game: " + (ship == null ? "no raft" : String.format(java.util.Locale.ROOT, "%.2f", ship.sea())) + ", a sail block now "
                        + (ship == null ? "?" : ship.blockAt(new BlockPos(0, 1, -2))));
                command("adrifttest storm hold");
                mc.options.keyShift.setDown(false);
            }
            case 286 -> {
                command("adrifttest storm hold");
                if (ship != null) standMark = ship.worldToLocal(player.position());
            }
            // Standing a second in the eyewall's wind, held only by their footing: they slide across the deck (stood there
            // longer, they'd go over), then hold on again (back aboard, if they went over).
            case 306 -> {
                Vec3 now = ship == null ? Vec3.ZERO : ship.worldToLocal(player.position());
                boolean aboard = ship != null && ship.isAboard(player.position(), ship.position(), ship.getYRot());
                log(String.format(java.util.Locale.ROOT, "standing in the hurricane a second: slid %.2f blocks across the deck, aboard %s",
                        standMark == null ? -1 : now.subtract(standMark).horizontalDistance(), aboard));
                mc.options.keyShift.setDown(true);
                if (!aboard) command("adrifttest board");
                overboard = 0;
            }
            case 360 -> {
                command("adrifttest storm anchor true");
                command("adrifttest storm drift 100");
            }
            case 480 -> command("adrifttest storm wave");
            case 490 -> command("adrifttest storm look");
            // Storms bring the eel (John's call): its visit clock runs faster in the hurricane's sea; sent, it chews through a
            // plank and goes for a second; a school of gnawfins comes for the planks; finStabbed from the deck's edge, they die.
            case 492 -> {
                command("difficulty easy");
                command("adrifttest predator on");
            }
            case 495 -> command("adrifttest storm eel");
            case 518 -> {
                command("adrifttest storm school 15");
                command("adrifttest storm frenzy");
            }
            case 496 -> {
                command("item replace entity @s hotbar.4 with minecraft:copper_spear");
                select(player, 4);
            }
            case 600 -> command("adrifttest storm check");
            case 784 -> {
                int cod = 0;
                for (var item : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(24))) {
                    if (item.getItem().is(net.minecraft.world.item.Items.COD)) cod += item.getItem().getCount();
                }
                log("the stabs at the gnawfins from the deck's edge: " + finStabs + " tries, " + finHits + " landed, " + finKills + " killed; cod they dropped " + cod);
                command("adrifttest storm check");
                // Slow their nibbling, so the raft isn't eaten away through the steps to come.
                command("adrifttest storm nibble 400");
                stand(player, ship, 0, 1);
            }
            case 788 -> {
                // Across the deck to the furled sail, in the hurricane's rain.
                mc.options.hideGui = true;
                mc.gui.getChat().clearMessages(false);
                if (ship != null) aimAt(player, ship, new Vec3(0.5, 0.6, -2.5));
            }
            case 818 -> shot("47_a_hurricane_at_sea");
            case 820 -> {
                // Over the side, down at the school round the raft.
                // As a player stabbing them would: crouched on the edge plank by one (one that's still there), looking down at it.
                if (ship != null) {
                    for (var fish : mc.level.getEntitiesOfClass(dev.adrift.predator.Gnawfin.class, player.getBoundingBox().inflate(24))) {
                        Vec3 local = ship.worldToLocal(fish.position());
                        double ex = Mth.clamp(Math.round(local.x), -3, 3), ez = Mth.clamp(Math.round(local.z), -3, 3);
                        if (!fish.isAlive() || ship.blockAt(BlockPos.containing(ex, 0, ez)).isAir()) continue;
                        Vec3 toward = new Vec3(local.x - ex, 0, local.z - ez);
                        toward = toward.lengthSqr() > 1.0E-4 ? toward.normalize().scale(0.35) : Vec3.ZERO;
                        stand(player, ship, ex + toward.x, ez + toward.z);
                        player.lookAt(EntityAnchorArgument.Anchor.EYES, fish.position());
                        break;
                    }
                }
            }
            case 822 -> {
                var fish = nearestGnawfin(mc, player);
                if (fish != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, fish.position());
            }
            case 824 -> shot("49_gnawfins_at_the_planks");
            // A direction finder on the deck, three aerial masts and a cell, switched on: the hurricane on its radar.
            case 830 -> {
                mc.options.hideGui = false;
                stand(player, ship, 0, 1);
                BlockPos finder = ship.origin().offset(1, 1, -1), mast = ship.origin().offset(-1, 1, 1);
                command("execute in adrift:hold run setblock " + finder.getX() + " " + finder.getY() + " " + finder.getZ() + " adrift:direction_finder[facing=south]");
                for (int up = 0; up < 3; up++) command("execute in adrift:hold run setblock " + mast.getX() + " " + (mast.getY() + up) + " " + mast.getZ() + " adrift:aerial_mast");
                command("item replace entity @s hotbar.1 with adrift:brine_cell");
                dev.adrift.client.DirectionFinderScreen.range = 3;
            }
            case 834 -> mc.options.keyShift.setDown(false);
            case 836 -> useAt(mc, player, ship, new Vec3(1, 1.5, -1));
            case 842 -> {
                if (mc.player.containerMenu instanceof dev.adrift.story.DirectionFinderMenu menu) {
                    mc.gameMode.handleContainerInput(menu.containerId, 29, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
                    mc.gameMode.handleInventoryButtonClick(menu.containerId, dev.adrift.story.DirectionFinderMenu.SWITCH);
                } else {
                    log("no finder screen (" + screenName(mc) + ")");
                }
            }
            case 896 -> {
                var view = dev.adrift.client.RadarClient.view(mc, 1.0F);
                if (view == null) {
                    log("the radar in the storm: no scan");
                } else {
                    var storms = dev.adrift.client.RadarClient.seen(view).stream().filter(b -> b.blip().kind() >= dev.adrift.story.Radar.STORM).toList();
                    log("the radar in the storm: " + storms.size() + " storm(s) on it" + storms.stream().map(b -> String.format(java.util.Locale.ROOT,
                            ", kind %d, its radius %d blocks, its eye %.0f blocks off", b.blip().kind() - dev.adrift.story.Radar.STORM, b.blip().station(), b.distance()))
                            .reduce("", String::concat) + "; standing at the set, holding on " + (ship.isAboard(player.position(), ship.position(), ship.getYRot()) ? "aboard" : "overboard"));
                }
                mc.gui.getChat().clearMessages(false);
            }
            case 900 -> shot("48_a_hurricane_on_the_radar");
            case 902 -> {
                player.closeContainer();
                mc.options.keyShift.setDown(false);
                log("the player off the raft for " + overboard + " ticks through the storm");
                command("storms clear");
                command("adrifttest storm anchor false");
            }
            // The storm passed: the school goes.
            case 980 -> {
                command("adrifttest storm check");
                command("adrifttest predator off");
                command("difficulty peaceful");
            }
            // After the storm, the helm driving the raft at full speed with the player on the deck (not steering), crouching
            // and then standing: the server leaves the deck's edge to their game, and they stay where they are on it.
            case 986 -> {
                mc.options.keyShift.setDown(true);
                command("adrift raft go 0.25 0");
                if (ship != null) standMark = ship.worldToLocal(player.position());
            }
            case 1036, 1086 -> {
                Vec3 now = ship == null ? Vec3.ZERO : ship.worldToLocal(player.position());
                log(String.format(java.util.Locale.ROOT, "the helm driving the raft at 0.25 a tick, the player %s on the deck 50 ticks: moved %.2f blocks on it, aboard %s",
                        since == 1036 ? "crouching" : "standing", standMark == null ? -1 : now.subtract(standMark).horizontalDistance(),
                        ship != null && ship.isAboard(player.position(), ship.position(), ship.getYRot())));
                standMark = now;
                mc.options.keyShift.setDown(false);
                if (since == 1086) command("adrift raft go 0 0");
            }
            case 1100 -> {
                report(mc, player, "done");
                mc.stop();
            }
            default -> {
                if (since > 600 && since < 780) stormStab(mc, player, ship, since);
            }
        }
    }

    private static int finStabAim = -1, finStabLast = -100, finStabs, finHits, finKills;
    private static dev.adrift.predator.Gnawfin finStabbed;
    private static float finHealth, finCharge;
    private static double finFrom;

    private static dev.adrift.predator.Gnawfin nearestGnawfin(Minecraft mc, LocalPlayer player) {
        dev.adrift.predator.Gnawfin nearest = null;
        for (var fish : mc.level.getEntitiesOfClass(dev.adrift.predator.Gnawfin.class, player.getBoundingBox().inflate(24))) {
            if (fish.isAlive() && (nearest == null || fish.distanceTo(player) < nearest.distanceTo(player))) nearest = fish;
        }
        return nearest;
    }

    /**
     * Stabbing a gnawfin as a player would: crouched on the edge plank nearest one (its outer half, the deck's edge in
     * front), looking down at it, a stab at full charge; again (the most wounded settled one first) until one is killed.
     */
    private static void stormStab(Minecraft mc, LocalPlayer player, RaftEntity ship, int since) {
        if (ship == null) return;
        if (finStabbed != null && since == finStabAim + 10) {
            boolean killed = !finStabbed.isAlive(), hit = killed || finStabbed.getHealth() < finHealth;
            if (hit) finHits++;
            if (killed) finKills++;
            log(String.format(java.util.Locale.ROOT, "stab %d at a gnawfin %.1f blocks off (charge %.2f): %s", finStabs, finFrom, finCharge,
                    killed ? "killed" : hit ? "hurt, its health " + finStabbed.getHealth() : "missed"));
            finStabbed = null;
            finStabAim = -1;
        }
        if (finStabbed == null && finKills < 1 && since - finStabLast >= 24) {
            dev.adrift.predator.Gnawfin target = null;
            Vec3 standAt = null;
            for (var fish : mc.level.getEntitiesOfClass(dev.adrift.predator.Gnawfin.class, player.getBoundingBox().inflate(24))) {
                // Settled at its plank (hardly moving), as a player would wait for.
                if (!fish.isAlive() || Math.hypot(fish.getX() - fish.xo, fish.getZ() - fish.zo) > 0.08) continue;
                Vec3 local = ship.worldToLocal(fish.position());
                double ex = Mth.clamp(Math.round(local.x), -3, 3), ez = Mth.clamp(Math.round(local.z), -3, 3);
                if (ship.blockAt(BlockPos.containing(ex, 0, ez)).isAir()) continue;
                Vec3 toward = new Vec3(local.x - ex, 0, local.z - ez);
                toward = toward.lengthSqr() > 1.0E-4 ? toward.normalize().scale(0.3) : Vec3.ZERO;
                // The most wounded first (one stabbed comes back to its plank), then the nearest.
                if (target == null || fish.getHealth() < target.getHealth()
                        || (fish.getHealth() == target.getHealth() && fish.distanceTo(player) < target.distanceTo(player))) {
                    target = fish;
                    standAt = new Vec3(ex + toward.x, 1, ez + toward.z);
                }
            }
            if (target != null) {
                stand(player, ship, standAt.x, standAt.z);
                finStabbed = target;
                finStabAim = since;
                finHealth = target.getHealth();
            }
        }
        if (finStabbed != null && (since == finStabAim + 2 || since == finStabAim + 4)) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, finStabbed.position().add(finStabbed.getDeltaMovement().scale(2)).add(0, 0.2, 0));
        }
        if (finStabbed != null && since == finStabAim + 5) {
            finFrom = player.getEyePosition().distanceTo(finStabbed.position());
            finCharge = player.getAttackStrengthScale(0);
            var raftAim = RaftInput.aim(mc, player, false);
            log("stabbing: the raft in the way " + (raftAim == null ? "no" : raftAim.local().toShortString() + " face " + raftAim.face() + " at " + String.format(java.util.Locale.ROOT, "%.2f", raftAim.distance()))
                    + ", the crosshair on " + (mc.hitResult == null ? "nothing" : mc.hitResult.getType() + (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult e ? " " + e.getEntity().getType().toShortString() : ""))
                    + ", standing at local " + ship.worldToLocal(player.position()) + ", the fish at local " + ship.worldToLocal(finStabbed.position()));
            KeyMapping.click(mc.options.keyAttack.getKey());
            finStabs++;
            finStabLast = since;
        }
    }
    private static String puzzleView;

    /** The puzzle mode's steps, for each of the Fourth to the Ninth in turn (see ADRIFT_TEST_PUZZLES). */
    private static void puzzleStep(Minecraft mc, LocalPlayer player) {
        int since = tick - puzzleSince;
        switch (puzzleStage) {
            case 0 -> {
                lighthouse = null;
                puzzleView = null;
                command("adrifttest lighthouse " + puzzleN + " " + (puzzleN - 2) * 400 + " 400");
                puzzleStage = 1;
                puzzleSince = tick;
            }
            case 1 -> {
                // Built: to where it's seen from first (a chunk's entities, the Eighth's frames, are found only once someone's
                // near), then the puzzle checked, then photographed.
                if (lighthouse != null) {
                    command("adrifttest puzzle " + puzzleN + " view");
                    puzzleStage = 3;
                    puzzleSince = tick;
                } else if (since > 1500) {
                    log("puzzle " + puzzleN + ": the lighthouse wasn't built");
                    puzzleStage = 5;
                }
            }
            case 3 -> {
                if (puzzleView != null) {
                    command("tp @s " + puzzleView);
                    puzzleStage = 4;
                    puzzleSince = tick;
                } else if (since > 200) {
                    puzzleStage = 5;
                }
            }
            case 4 -> {
                // The Fifth's strongbox with a sea stack stood on it first, as one falls there in a world now and then.
                if (since == 40 && dev.adrift.world.Lighthouses.kind(puzzleN) == dev.adrift.world.Lighthouses.Kind.KEY) command("adrifttest puzzle " + puzzleN + " stacked");
                if (since == 60) command("adrifttest puzzle " + puzzleN);
                if (since == 100) mc.gui.getChat().clearMessages(false);
                if (since == 104) {
                    shot("46_puzzle_" + (puzzleN + 1) + "_" + dev.adrift.world.Lighthouses.kind(puzzleN).name().toLowerCase(java.util.Locale.ROOT));
                    puzzleStage = 5;
                }
            }
            default -> {
                if (++puzzleN > 8) {
                    puzzleN = -2;
                    report(mc, player, "done");
                    mc.stop();
                    return;
                }
                puzzleStage = 0;
            }
        }
    }
    private static float yawMark;
    private static Vec3 drift = Vec3.ZERO;
    private static Vec3 sleepLast;
    private static double sleepJump;
    private static Vec3 edgeLast;
    private static double edgeJump;
    private static int edgeOff;
    private static int stillBroke = -1;
    private static ItemEntity stillDrop;
    private static final java.util.Set<Integer> bitesSeen = new java.util.TreeSet<>();
    private static double thirstBefore;
    private static java.util.Set<String> booksBefore = java.util.Set.of();

    /** The titles of the written books the player carries. */
    private static java.util.Set<String> books(LocalPlayer player) {
        java.util.Set<String> titles = new java.util.HashSet<>();
        for (var stack : player.getInventory().getNonEquipmentItems()) {
            var content = stack.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT);
            if (content != null) titles.add(content.title().raw());
        }
        return titles;
    }
    private static Vec3 diveFrom;
    private static BlockPos dive;
    private static int diveBroke = -1;

    /** The action-bar message showing, if any. */
    private static String overlay(Minecraft mc) {
        try {
            var field = net.minecraft.client.gui.Gui.class.getDeclaredField("overlayMessageString");
            field.setAccessible(true);
            Object text = field.get(mc.gui);
            return text == null ? "none" : ((net.minecraft.network.chat.Component) text).getString();
        } catch (ReflectiveOperationException e) {
            return "(unreadable)";
        }
    }

    /** Puts an item in the hotbar's last slot and selects it. */
    private static void holdItem(LocalPlayer player, net.minecraft.world.item.Item item) {
        int slot = player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(item));
        if (slot >= 0 && slot < 9) {
            select(player, slot);
        } else {
            command("item replace entity @s hotbar.8 with " + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item)
                    + (new net.minecraft.world.item.ItemStack(item).getMaxStackSize() == 1 ? "" : " 2"));
            select(player, 8);
        }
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
