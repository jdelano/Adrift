package dev.adrift.story;

import dev.adrift.Adrift;
import dev.adrift.registry.ModRegistry;
import dev.adrift.world.Lighthouses;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The survivors (John's calls: the ending is the survivors and the observatory's data, with the nine parts of a machine
 * that lifts the sea): the forty-one who left the Ninth Light, camped on the Rise, where the road ends, past the Ninth
 * ({@link #at}; built by {@code world/RisePiece}). Six of them stand round the camp's fire, keepers and the observatory's
 * night technician, as mannequins wearing their own skins (drawn by {@code tools/textures.py}), named, who can't be hurt or
 * pushed. Right-clicked, they talk, a line a click ({@code data/adrift/story/survivors.txt}, drafts for John): Maren
 * Tal tells what the Rise is, and what the Fault Resonator needs; once the sea has gone down, they say so.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Survivors {
    /** Someone at the camp: the key of their lines and skin, their name, their arms (slim or wide), where round the fire. */
    public record Survivor(String key, String name, boolean slim, int angle) {}

    public static final List<Survivor> ALL = List.of(
            new Survivor("maren", "Maren Tal", true, 0),
            new Survivor("teodor", "Teodor Ames", false, 60),
            new Survivor("ida", "Ida Vell", true, 120),
            new Survivor("oren", "Oren Sallow", false, 180),
            new Survivor("sefa", "Sefa Moor", true, 240),
            new Survivor("arlo", "Arlo Finch", false, 300));
    /** The tag a survivor's mannequin carries, and the one naming who they are. */
    public static final String TAG = "adrift_survivor", WHO = "adrift_survivor_";
    /** The Rise's island: its radii and how high it rises; the radius of the camp's flat top; how far its reach goes. */
    public static final float A = 24, B = 20;
    public static final int PEAK = 5, CAMP = 11, REACH = 40;
    /** For the in-game test: the Rise built here, in place of where the world puts it. */
    public static BlockPos testAt;
    private static Map<String, Section> sections;
    /** Which line each player is on with each survivor. */
    private static final Map<UUID, Map<String, Integer>> SAID = new HashMap<>();

    private Survivors() {}

    /** Where the Rise's middle is (at height 0): past the Ninth, the next place along the road, out of the drift lane. */
    public static BlockPos at(long seed) {
        return testAt != null ? testAt : Lighthouses.place(seed, Lighthouses.COUNT);
    }

    /** Whether pos is within reach of the Rise (its island and a little more). */
    public static boolean near(long seed, BlockPos pos) {
        BlockPos at = at(seed);
        double dx = pos.getX() - at.getX(), dz = pos.getZ() - at.getZ();
        return dx * dx + dz * dz <= REACH * REACH;
    }

    public static Survivor byKey(String key) {
        for (Survivor survivor : ALL) if (survivor.key().equals(key)) return survivor;
        return null;
    }

    /** A survivor's mannequin, standing at x, y, z and facing yaw, wearing their skin. */
    public static Entity figure(ServerLevelAccessor level, Survivor who, double x, double y, double z, float yaw) {
        CompoundTag profile = new CompoundTag();
        profile.putString("texture", Adrift.MODID + ":entity/survivor/" + who.key());
        profile.putString("model", who.slim() ? "slim" : "wide");
        return mannequin(level, profile, Component.literal(who.name()), List.of(TAG, WHO + who.key()), x, y, z, yaw);
    }

    /** A player's stand-in (for the epilogue): a mannequin with their skin and name. */
    public static Entity standIn(ServerLevelAccessor level, ServerPlayer player, double x, double y, double z, float yaw) {
        var encoded = ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, ResolvableProfile.createResolved(player.getGameProfile())).result();
        CompoundTag profile = encoded.isPresent() && encoded.get() instanceof CompoundTag tag ? tag : new CompoundTag();
        return mannequin(level, profile, player.getName().copy(), List.of(Epilogue.TAG), x, y, z, yaw);
    }

    private static Entity mannequin(ServerLevelAccessor level, CompoundTag profile, Component name, List<String> tags, double x, double y, double z, float yaw) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:mannequin");
        tag.put("profile", profile);
        tag.putBoolean("immovable", true);
        tag.putBoolean("hide_description", true);
        tag.putBoolean("Invulnerable", true);
        ComponentSerialization.CODEC.encodeStart(NbtOps.INSTANCE, name).result().ifPresent(text -> tag.put("CustomName", text));
        ListTag list = new ListTag();
        for (String each : tags) list.add(StringTag.valueOf(each));
        tag.put("Tags", list);
        Entity entity = EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag), level.getLevel(),
                EntitySpawnReason.STRUCTURE).orElse(null);
        if (entity == null) return null;
        entity.snapTo(x, y, z, yaw, 0);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        level.addFreshEntity(entity);
        return entity;
    }

    /** The resonator fired: the camp's signal fires lit, for the sea going down. */
    public static void lightSignals(net.minecraft.server.level.ServerLevel level) {
        BlockPos at = at(level.getSeed());
        level.getChunk(at.getX() >> 4, at.getZ() >> 4);
        // Round the camp's height (its fire, in the middle, the top there).
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ());
        for (BlockPos pos : BlockPos.betweenClosed(at.getX() - CAMP, top - 6, at.getZ() - CAMP, at.getX() + CAMP, top + 8, at.getZ() + CAMP)) {
            var state = level.getBlockState(pos);
            if (state.is(net.minecraft.world.level.block.Blocks.CAMPFIRE) && state.getValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE)
                    && !state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) {
                level.setBlock(pos, state.setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true), net.minecraft.world.level.block.Block.UPDATE_ALL);
            }
        }
    }

    /** Talking to a survivor: a right-click on their mannequin. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (!target.entityTags().contains(TAG)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        for (String each : target.entityTags()) {
            if (each.startsWith(WHO)) talk(player, each.substring(WHO.length()));
        }
    }

    /** The survivor's next line to this player, from what they'd say now. */
    public static Component talk(ServerPlayer player, String key) {
        Survivor who = byKey(key);
        if (who == null) return Component.empty();
        String section = key;
        if (LightsState.get(player.level().getServer()).ended()) {
            section = key + " after";
        } else if (key.equals("maren")) {
            if (carries(player, ModRegistry.FAULT_RESONATOR_ITEM.get().getDefaultInstance())) section = "maren parts";
            else if (carries(player, ModRegistry.OBSERVATORY_DATA.get().getDefaultInstance())) section = "maren data";
        }
        List<String> lines = sections().containsKey(section) ? sections().get(section).pages() : sections().getOrDefault(key, new Section("", "", List.of())).pages();
        if (lines.isEmpty()) return Component.empty();
        Map<String, Integer> said = SAID.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        int index = said.merge(section, 1, Integer::sum) - 1;
        Component line = Component.literal("<" + who.name() + "> ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(lines.get(index % lines.size())).withStyle(ChatFormatting.WHITE));
        player.sendSystemMessage(line);
        return line;
    }

    private static boolean carries(ServerPlayer player, ItemStack kind) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) if (ItemStack.isSameItem(stack, kind)) return true;
        return false;
    }

    /** A book from survivors.txt ("== book key"). */
    public static ItemStack book(String key) {
        Section section = sections().get("book " + key);
        return section == null ? ItemStack.EMPTY : Lights.book(section.title(), section.author(), section.pages());
    }

    record Section(String title, String author, List<String> pages) {}

    /** The lines and books, read once: "== key", then "title:" and "author:", and "---" before each line or page. */
    static synchronized Map<String, Section> sections() {
        if (sections != null) return sections;
        Map<String, Section> read = new LinkedHashMap<>();
        try (InputStream in = Survivors.class.getResourceAsStream("/data/adrift/story/survivors.txt")) {
            if (in == null) throw new IllegalStateException("missing survivors.txt");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String key = null, title = "", author = "";
            List<String> pages = new ArrayList<>();
            StringBuilder page = null;
            for (String line = reader.readLine(); ; line = reader.readLine()) {
                if (line == null || line.startsWith("== ")) {
                    if (key != null) {
                        if (page != null) pages.add(page.toString().strip());
                        read.put(key, new Section(title, author, List.copyOf(pages)));
                    }
                    if (line == null) break;
                    key = line.substring(3).strip();
                    title = "";
                    author = "";
                    pages = new ArrayList<>();
                    page = null;
                } else if (line.startsWith("#")) {
                    continue;
                } else if (page == null && line.startsWith("title:")) {
                    title = line.substring(6).strip();
                } else if (page == null && line.startsWith("author:")) {
                    author = line.substring(7).strip();
                } else if (line.equals("---")) {
                    if (page != null) pages.add(page.toString().strip());
                    page = new StringBuilder();
                } else if (page != null) {
                    page.append(line).append('\n');
                }
            }
        } catch (Exception e) {
            Adrift.LOGGER.error("Couldn't read the survivors' lines", e);
        }
        sections = read;
        return sections;
    }
}
