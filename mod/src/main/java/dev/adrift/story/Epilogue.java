package dev.adrift.story;

import dev.adrift.Adrift;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The ending (John's calls, from his wife's idea: the nine parts make a machine that sets off a quake under the sea, and
 * the sea drains away; a closing cutscene in Minecraft): the Fault Resonator fired on the Rise. The ground shakes for five
 * seconds, the screen fades to black between cinema bars, and meanwhile the epilogue's scene is built in its own
 * dimension ({@link EpilogueScene}). Then everyone watching sees, through its camera ({@link SceneCamera}), the survivors
 * and themselves (mannequins wearing their skins) standing on the Rise as the sea drains away round it, a vast plain
 * emerging; the camera pulls back, and pans out over it while the years pass in a minute: plant life spreads out from the
 * Rise across the plain, trees grow, and villages and a town rise by the river. A title, a fade, and everyone is back where they stood, the story's last
 * advancement theirs. Its captions are drafts for John ({@code survivors.txt}, "== epilogue").
 *
 * <p>Each showing is built afresh, further along the dimension; a fired resonator shows it again to whoever asks.
 */
@EventBusSubscriber(modid = Adrift.MODID)
public final class Epilogue {
    public static final String TAG = "adrift_epilogue";
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, Adrift.id("epilogue"));
    private static final ResourceKey<WorldClock> CLOCK = ResourceKey.create(Registries.WORLD_CLOCK, Adrift.id("epilogue"));
    /** The quake's length, before the scene; and the scene's marks, in ticks from its start. */
    public static final int QUAKE = 100, DRAIN = 60, DRAIN_EVERY = 36, PAN = 640, PAN_END = 1400, TITLE = 1410, FADE = 1530, END = 1580;
    private static final int[] CAPTIONS = {90, 670, 960, 1220};
    private static Run run;

    private Epilogue() {}

    /** The showing under way, if any (for the in-game test). */
    public static Run running() {
        return run;
    }

    /** The resonator fired (or, fired before, asked to show it again): the quake, and then the epilogue for these players. */
    public static void begin(ServerLevel level, BlockPos at, List<ServerPlayer> players, boolean replay) {
        if (run != null) {
            for (ServerPlayer player : players) player.sendOverlayMessage(Component.translatable("message.adrift.epilogue_busy"));
            return;
        }
        MinecraftServer server = level.getServer();
        ServerLevel scene = server.getLevel(LEVEL);
        if (scene == null || players.isEmpty()) return;
        LightsState state = LightsState.get(server);
        if (!replay) {
            state.end();
            Survivors.lightSignals(server.overworld());
        }
        int number = state.nextScene();
        run = new Run(server, level, at, scene, new BlockPos((number % 256) * 4096 + 2048, 0, 0), List.copyOf(players), replay);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (run != null) run.tick();
    }

    /** The scene's chunks kept loaded by a showing a crash cut short, let go. */
    @SubscribeEvent
    public static void onServerStarted(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        ServerLevel scene = event.getServer().getLevel(LEVEL);
        if (scene == null) return;
        for (long chunk : scene.getForceLoadedChunks().toLongArray()) scene.setChunkForced(ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false);
    }

    /** Leaving mid-showing: back where they were, at once. */
    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (run != null && event.getEntity() instanceof ServerPlayer player) run.release(player);
    }

    /** Joining in the epilogue's dimension (left in it by a crash): back to the Rise, where the survivors are. */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != LEVEL) return;
        if (run != null && run.watching(player)) return;
        ServerLevel overworld = player.level().getServer().overworld();
        BlockPos rise = Survivors.at(overworld.getSeed());
        overworld.getChunk(rise.getX() >> 4, rise.getZ() >> 4);
        int y = overworld.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rise.getX(), rise.getZ() + 3);
        player.teleportTo(overworld, rise.getX() + 0.5, y, rise.getZ() + 3.5, Set.of(), 0, 0, false);
        if (player.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) player.setGameMode(GameType.SURVIVAL);
    }

    // ---------------------------------------------------------------- a showing

    private record Saved(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, GameType mode) {}

    public static final class Run {
        private final MinecraftServer server;
        private final ServerLevel world, level;
        private final BlockPos resonator, origin;
        private final boolean replay;
        private final List<ServerPlayer> players;
        private final Map<UUID, Saved> saved = new HashMap<>();
        private final EpilogueScene scene;
        private int tick, sceneTick = -1, waiting = -1;
        private SceneCamera camera;
        private boolean built;

        Run(MinecraftServer server, ServerLevel world, BlockPos resonator, ServerLevel level, BlockPos origin, List<ServerPlayer> players, boolean replay) {
            this.server = server;
            this.world = world;
            this.resonator = resonator;
            this.level = level;
            this.origin = origin;
            this.players = new ArrayList<>(players);
            this.replay = replay;
            this.scene = new EpilogueScene(level, origin);
        }

        public boolean watching(ServerPlayer player) {
            return saved.containsKey(player.getUUID()) || players.contains(player);
        }

        /** How far the showing has got: ticks since the scene started, or -1 before it. */
        public int sceneTick() {
            return sceneTick;
        }

        public int drainedTo() {
            return scene.drainLayer;
        }

        public BlockPos origin() {
            return origin;
        }

        void tick() {
            players.removeIf(player -> player.isRemoved() || player.hasDisconnected());
            if (sceneTick < 0) {
                quake();
                if (camera != null) {
                    EpilogueCamera.Pose shot = shot(0);
                    camera.snapTo(shot.x(), shot.y() - SceneCamera.EYE, shot.z(), shot.yaw(), shot.pitch());
                }
            } else {
                play();
            }
        }

        /** The ground shaking, the screen going dark, and the scene built while it is. */
        private void quake() {
            if (tick == 0) {
                for (ServerPlayer player : players) {
                    player.connection.send(new Shake(QUAKE + 10, 1.0F));
                    player.closeContainer();
                }
                world.playSound(null, resonator, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 3.0F, 0.5F);
            }
            if (tick < QUAKE && tick % 10 == 0) {
                for (ServerPlayer player : players) {
                    sound(player, SoundEvents.GENERIC_EXPLODE, player.position().add(0, -10, 0), 0.7F, 0.35F + tick / 400.0F);
                    sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, player.position().add(0, -16, 0), 0.6F, 0.4F);
                    if (player.level() == world) {
                        world.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, player.getX(), player.getY() - 1, player.getZ(), 6, 6, 0.5, 6, 0.01);
                    }
                }
                if (!replay) world.sendParticles(ParticleTypes.END_ROD, resonator.getX() + 0.5, resonator.getY() + 1.5, resonator.getZ() + 0.5, 30, 0.2, 3, 0.2, 0.05);
            }
            if (tick == QUAKE - 30) {
                for (ServerPlayer player : players) {
                    player.connection.send(new Cutscene(true));
                    player.connection.send(new Fade(1.0F, 30));
                }
            }
            // The scene is built from the quake's start (it's big: a plain past what the camera sees), out of sight.
            // Kept loaded, and loading in the background (not at once, as setChunkForced would, all of them).
            if (tick == 0) {
                for (ChunkPos chunk : scene.chunks()) level.getChunkSource().updateChunkForced(chunk, true);
            }
            if (!built) built = scene.buildSome(35_000_000L);
            if (built && waiting < 0 && tick >= QUAKE + 2) arrive();
            // Everyone's game loads the scene's dimension (a few seconds, while it's dark) before it begins.
            if (waiting >= 0 && (players.stream().allMatch(player -> player.connection.hasClientLoaded()) || waiting > 600)) start();
            if (waiting >= 0) waiting++;
            tick++;
        }

        /** The scene built: everyone into it (dark still), the survivors and themselves standing on the Rise. */
        private void arrive() {
            waiting = 0;
            Holder<WorldClock> clock = server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(CLOCK);
            server.clockManager().setTotalTicks(clock, 9000);
            server.clockManager().setPaused(clock, true);
            EpilogueCamera.Pose shot = shot(0);
            camera = new SceneCamera(dev.adrift.registry.ModRegistry.SCENE_CAMERA.get(), level);
            camera.snapTo(shot.x(), shot.y() - SceneCamera.EYE, shot.z(), shot.yaw(), shot.pitch());
            level.addFreshEntity(camera);
            // The row on the Rise's top: half the survivors, the players beside Maren, and the rest.
            List<Object> row = new ArrayList<>(Survivors.ALL.subList(Survivors.ALL.size() / 2, Survivors.ALL.size()));
            row.addAll(players);
            row.addAll(Survivors.ALL.subList(0, Survivors.ALL.size() / 2));
            List<Vec3> places = scene.standing(row.size());
            for (int i = 0; i < row.size(); i++) {
                Vec3 place = places.get(i);
                if (row.get(i) instanceof Survivors.Survivor who) Survivors.figure(level, who, place.x, place.y, place.z, 0);
                else if (row.get(i) instanceof ServerPlayer player) Survivors.standIn(level, player, place.x, place.y, place.z, 0);
            }
            for (ServerPlayer player : players) {
                saved.put(player.getUUID(), new Saved(player.level().dimension(), player.position(), player.getYRot(), player.getXRot(),
                        player.gameMode.getGameModeForPlayer()));
                player.setGameMode(GameType.SPECTATOR);
                player.teleportTo(level, shot.x(), shot.y(), shot.z(), Set.of(), shot.yaw(), shot.pitch(), false);
                player.setCamera(camera);
            }
        }

        /** Everyone's game has the scene: through the camera (told again, now their game has it), it fades in. */
        private void start() {
            sceneTick = 0;
            EpilogueCamera.Pose shot = shot(0);
            for (ServerPlayer player : players) {
                player.setCamera(camera);
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCameraPacket(camera));
                player.connection.send(new Cutscene(true));
                player.connection.send(new Path(origin.getX(), origin.getY(), origin.getZ(), 0));
                player.connection.send(new Fade(0.0F, 50));
                sound(player, SoundEvents.MUSIC_BIOME_MEADOW.value(), new Vec3(shot.x(), shot.y(), shot.z()), 1.0F, 1.0F);
            }
        }

        private void play() {
            // The server's camera, which the players' loaded chunks follow; each player's game films its own, smoothly.
            EpilogueCamera.Pose shot = shot(sceneTick);
            camera.snapTo(shot.x(), shot.y() - SceneCamera.EYE, shot.z(), shot.yaw(), shot.pitch());
            camera.setYHeadRot(shot.yaw());
            for (ServerPlayer player : players) {
                // Spectators who sneak stop watching: put them back. Now and then, the camera and the scene's clock said
                // again (cheap): a game that fell behind or ahead eases back in step.
                if (player.getCamera() != camera && player.level() == level) player.setCamera(camera);
                if (sceneTick % 20 == 10) player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCameraPacket(camera));
                if (sceneTick % 10 == 0) player.connection.send(new Path(origin.getX(), origin.getY(), origin.getZ(), sceneTick));
            }
            // The sea goes down a slice of a layer a tick (a layer every DRAIN_EVERY ticks), so no tick, and no frame, has
            // the whole of a layer to do; the villages' houses are built one at a time.
            if (sceneTick >= DRAIN) scene.drainStep(DRAIN_EVERY);
            scene.work();
            if (sceneTick >= PAN && sceneTick <= PAN_END) {
                if (sceneTick == PAN) {
                    // The years: the sun goes over, toward evening, as the valley grows.
                    Holder<WorldClock> clock = server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(CLOCK);
                    server.clockManager().setRate(clock, 4.5F);
                    server.clockManager().setPaused(clock, false);
                }
                scene.years(Math.min(1, (sceneTick - PAN) / (double) (PAN_END - PAN - 120)));
            }
            for (int i = 0; i < CAPTIONS.length; i++) {
                if (sceneTick == CAPTIONS[i]) {
                    List<String> lines = Survivors.sections().getOrDefault("epilogue", new Survivors.Section("", "", List.of())).pages();
                    if (i < lines.size()) for (ServerPlayer player : players) player.connection.send(new Caption(lines.get(i), 200));
                }
            }
            if (sceneTick == TITLE) {
                // Drawn by the cutscene's screen (Minecraft's own titles go with the HUD, hidden).
                for (ServerPlayer player : players) player.connection.send(new Title("message.adrift.epilogue_title", "message.adrift.epilogue_subtitle", FADE - TITLE + 30));
            }
            if (sceneTick == FADE) for (ServerPlayer player : players) player.connection.send(new Fade(1.0F, 40));
            if (sceneTick >= END) {
                finish();
                return;
            }
            sceneTick++;
        }

        /** Where the camera is at a tick of the scene (see {@link EpilogueCamera}, which each player's game follows itself). */
        private EpilogueCamera.Pose shot(int t) {
            return EpilogueCamera.at(origin.getX(), origin.getY(), origin.getZ(), t);
        }

        /** The showing over: everyone back where they stood, the scene cleared, and the story's ending theirs. */
        private void finish() {
            for (ServerPlayer player : new ArrayList<>(players)) release(player);
            level.getEntities((Entity) null, new AABB(origin.getX() + EpilogueScene.X0, 0, origin.getZ() + EpilogueScene.Z0,
                    origin.getX() + EpilogueScene.X1, 256, origin.getZ() + EpilogueScene.Z1), entity -> !(entity instanceof Player)).forEach(Entity::discard);
            for (ChunkPos chunk : scene.chunks()) level.setChunkForced(chunk.x(), chunk.z(), false);
            Holder<WorldClock> clock = server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(CLOCK);
            server.clockManager().setPaused(clock, true);
            run = null;
        }

        /** One player back where they stood, out of the cutscene, given the story's last advancement. */
        void release(ServerPlayer player) {
            players.remove(player);
            Saved where = saved.remove(player.getUUID());
            player.connection.send(new Cutscene(false));
            if (where == null) return;
            player.setCamera(player);
            ServerLevel back = server.getLevel(where.dimension());
            if (back == null) back = server.overworld();
            player.teleportTo(back, where.pos().x, where.pos().y, where.pos().z, Set.of(), where.yRot(), where.xRot(), false);
            player.setGameMode(where.mode());
            if (!replay) {
                player.sendSystemMessage(Component.translatable("message.adrift.epilogue_done"));
                StoryProgress.award(player, "the_rise");
            }
        }
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, Vec3 at, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.MASTER, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }

    private static void sound(ServerPlayer player, Holder<net.minecraft.sounds.SoundEvent> sound, Vec3 at, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(sound, SoundSource.MASTER, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }

    // ---------------------------------------------------------------- to the client (handled in client/EpilogueClient)

    /** The cutscene's screen (its cinema bars, fades and captions, and no HUD) opened, or closed. */
    public record Cutscene(boolean on) implements CustomPacketPayload {
        public static final Type<Cutscene> TYPE = new Type<>(Adrift.id("cutscene"));
        public static final StreamCodec<ByteBuf, Cutscene> STREAM_CODEC = ByteBufCodecs.BOOL.map(Cutscene::new, Cutscene::on);

        @Override
        public Type<Cutscene> type() {
            return TYPE;
        }
    }

    /** Fade the screen to black (1) or back (0) over some ticks. */
    public record Fade(float to, int ticks) implements CustomPacketPayload {
        public static final Type<Fade> TYPE = new Type<>(Adrift.id("cutscene_fade"));
        public static final StreamCodec<ByteBuf, Fade> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Fade::to, ByteBufCodecs.VAR_INT, Fade::ticks, Fade::new);

        @Override
        public Type<Fade> type() {
            return TYPE;
        }
    }

    /** A caption under the picture, for some ticks. */
    public record Caption(String text, int ticks) implements CustomPacketPayload {
        public static final Type<Caption> TYPE = new Type<>(Adrift.id("cutscene_caption"));
        public static final StreamCodec<ByteBuf, Caption> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Caption::text,
                ByteBufCodecs.VAR_INT, Caption::ticks, Caption::new);

        @Override
        public Type<Caption> type() {
            return TYPE;
        }
    }

    /** A title and subtitle (translation keys) over the picture, for some ticks. */
    public record Title(String title, String subtitle, int ticks) implements CustomPacketPayload {
        public static final Type<Title> TYPE = new Type<>(Adrift.id("cutscene_title"));
        public static final StreamCodec<ByteBuf, Title> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Title::title,
                ByteBufCodecs.STRING_UTF8, Title::subtitle, ByteBufCodecs.VAR_INT, Title::ticks, Title::new);

        @Override
        public Type<Title> type() {
            return TYPE;
        }
    }

    /** The camera's path from the scene's origin, and where the scene's clock is: each game films the shot itself. */
    public record Path(int x, int y, int z, int tick) implements CustomPacketPayload {
        public static final Type<Path> TYPE = new Type<>(Adrift.id("cutscene_path"));
        public static final StreamCodec<ByteBuf, Path> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Path::x, ByteBufCodecs.VAR_INT, Path::y,
                ByteBufCodecs.VAR_INT, Path::z, ByteBufCodecs.VAR_INT, Path::tick, Path::new);

        @Override
        public Type<Path> type() {
            return TYPE;
        }
    }

    /** The camera shaking, for some ticks, dying away. */
    public record Shake(int ticks, float strength) implements CustomPacketPayload {
        public static final Type<Shake> TYPE = new Type<>(Adrift.id("cutscene_shake"));
        public static final StreamCodec<ByteBuf, Shake> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Shake::ticks,
                ByteBufCodecs.FLOAT, Shake::strength, Shake::new);

        @Override
        public Type<Shake> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Cutscene.TYPE, Cutscene.STREAM_CODEC);
        registrar.playToClient(Fade.TYPE, Fade.STREAM_CODEC);
        registrar.playToClient(Caption.TYPE, Caption.STREAM_CODEC);
        registrar.playToClient(Shake.TYPE, Shake.STREAM_CODEC);
        registrar.playToClient(Title.TYPE, Title.STREAM_CODEC);
        registrar.playToClient(Path.TYPE, Path.STREAM_CODEC);
    }
}
