package dev.adrift.raft;

import dev.adrift.Adrift;
import dev.adrift.hold.RaftWorld;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The raft's packets. To the client: changes to a raft's blocks (handled in client/RaftClient). To the server: a player
 * using, placing on or breaking one of a raft's blocks, aimed on the client (client/RaftInput) and done in the hold by
 * {@link RaftInteraction}.
 */
public final class RaftNet {
    public static final StreamCodec<RegistryFriendlyByteBuf, RaftEntity.Change> CHANGE = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RaftEntity.Change::local,
            ByteBufCodecs.VAR_INT, RaftEntity.Change::state,
            ByteBufCodecs.optional(ByteBufCodecs.COMPOUND_TAG), RaftEntity.Change::data,
            RaftEntity.Change::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, List<RaftEntity.Change>> CHANGES = CHANGE.apply(ByteBufCodecs.collection(ArrayList::new));
    private static final StreamCodec<ByteBuf, Vec3> VEC3 = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    private static final StreamCodec<ByteBuf, InteractionHand> HAND = ByteBufCodecs.BOOL.map(
            offhand -> offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, hand -> hand == InteractionHand.OFF_HAND);

    /** Some of a raft's blocks changed (or, if {@code full}, here are all of them). */
    public record Blocks(int ship, boolean full, List<RaftEntity.Change> changes) implements CustomPacketPayload {
        public static final Type<Blocks> TYPE = new Type<>(Adrift.id("raft_blocks"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Blocks> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Blocks::ship, ByteBufCodecs.BOOL, Blocks::full, CHANGES, Blocks::changes, Blocks::new);

        @Override
        public Type<Blocks> type() {
            return TYPE;
        }
    }

    /**
     * A player right-clicked a face of one of the raft's blocks ({@code hit} is where, in the ship's frame shifted to the
     * block grid), facing {@code yaw} (as vanilla's use packet carries the player's facing, so a block placed faces the
     * way the player did as they clicked).
     */
    public record Use(int ship, BlockPos local, Direction face, Vec3 hit, InteractionHand hand, float yaw) implements CustomPacketPayload {
        public static final Type<Use> TYPE = new Type<>(Adrift.id("raft_use"));
        public static final StreamCodec<ByteBuf, Use> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Use::ship, BlockPos.STREAM_CODEC, Use::local, Direction.STREAM_CODEC, Use::face, VEC3, Use::hit,
                HAND, Use::hand, ByteBufCodecs.FLOAT, Use::yaw, Use::new);

        @Override
        public Type<Use> type() {
            return TYPE;
        }
    }

    /** A player put a raft plank on the water beside the raft, at {@code local}. */
    public record Lash(int ship, BlockPos local, InteractionHand hand) implements CustomPacketPayload {
        public static final Type<Lash> TYPE = new Type<>(Adrift.id("raft_lash"));
        public static final StreamCodec<ByteBuf, Lash> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Lash::ship, BlockPos.STREAM_CODEC, Lash::local, HAND, Lash::hand, Lash::new);

        @Override
        public Type<Lash> type() {
            return TYPE;
        }
    }

    /** A player finished breaking one of the raft's blocks. */
    public record Break(int ship, BlockPos local) implements CustomPacketPayload {
        public static final Type<Break> TYPE = new Type<>(Adrift.id("raft_break"));
        public static final StreamCodec<ByteBuf, Break> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Break::ship, BlockPos.STREAM_CODEC, Break::local, Break::new);

        @Override
        public Type<Break> type() {
            return TYPE;
        }
    }

    private RaftNet() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RaftNet::onRegister);
    }

    /**
     * To the server: this client has finished loading the world and has a raft's deck beside it to stand on, so the
     * server can stop holding the player there (see RaftWorld's boarding).
     */
    public record Boarded() implements CustomPacketPayload {
        public static final Type<Boarded> TYPE = new Type<>(Adrift.id("raft_boarded"));
        public static final StreamCodec<ByteBuf, Boarded> STREAM_CODEC = StreamCodec.unit(new Boarded());

        @Override
        public Type<Boarded> type() {
            return TYPE;
        }
    }

    /**
     * To a client: its player has been taken to a raft far off (story/Journey): say again once the deck there is loaded
     * (as at joining: {@link Boarded}), so the server holds them on it until then.
     */
    public record Reboard() implements CustomPacketPayload {
        public static final Type<Reboard> TYPE = new Type<>(Adrift.id("raft_reboard"));
        public static final StreamCodec<ByteBuf, Reboard> STREAM_CODEC = StreamCodec.unit(new Reboard());

        @Override
        public Type<Reboard> type() {
            return TYPE;
        }
    }

    /** To the server: craft a recipe of the player's recipe book from the crafting picker, once or (many) as often as can be. */
    public record Craft(net.minecraft.world.item.crafting.display.RecipeDisplayId recipe, boolean many) implements CustomPacketPayload {
        public static final Type<Craft> TYPE = new Type<>(Adrift.id("craft"));
        public static final StreamCodec<ByteBuf, Craft> STREAM_CODEC = StreamCodec.composite(
                net.minecraft.world.item.crafting.display.RecipeDisplayId.STREAM_CODEC, Craft::recipe,
                net.minecraft.network.codec.ByteBufCodecs.BOOL, Craft::many, Craft::new);

        @Override
        public Type<Craft> type() {
            return TYPE;
        }
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Blocks.TYPE, Blocks.STREAM_CODEC);
        registrar.playToClient(Reboard.TYPE, Reboard.STREAM_CODEC);
        registrar.playToServer(Use.TYPE, Use.STREAM_CODEC, (use, context) -> {
            RaftEntity ship = ship(context, use.ship());
            if (ship != null) {
                ServerPlayer player = (ServerPlayer) context.player();
                if (Float.isFinite(use.yaw())) player.setYRot(use.yaw());
                RaftInteraction.use(player, ship, use.local(), use.face(), use.hit(), use.hand());
            }
        });
        registrar.playToServer(Lash.TYPE, Lash.STREAM_CODEC, (lash, context) -> {
            RaftEntity ship = ship(context, lash.ship());
            if (ship != null) RaftInteraction.lash((ServerPlayer) context.player(), ship, lash.local(), lash.hand());
        });
        registrar.playToServer(Break.TYPE, Break.STREAM_CODEC, (broke, context) -> {
            RaftEntity ship = ship(context, broke.ship());
            if (ship != null) RaftInteraction.breakBlock((ServerPlayer) context.player(), ship, broke.local());
        });
        registrar.playToServer(Boarded.TYPE, Boarded.STREAM_CODEC, (boarded, context) -> RaftWorld.boarded((ServerPlayer) context.player()));
        registrar.playToServer(Craft.TYPE, Craft.STREAM_CODEC,
                (craft, context) -> dev.adrift.craft.CraftPicker.craft((ServerPlayer) context.player(), craft.recipe(), craft.many()));
    }

    private static RaftEntity ship(IPayloadContext context, int id) {
        Entity entity = context.player().level().getEntity(id);
        return entity instanceof RaftEntity ship ? ship : null;
    }
}
