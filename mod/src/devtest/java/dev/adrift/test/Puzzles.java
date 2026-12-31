package dev.adrift.test;

import dev.adrift.registry.ModRegistry;
import dev.adrift.story.CombinationLockBlockEntity;
import dev.adrift.story.KeeperVaultBlock;
import dev.adrift.story.Lights;
import dev.adrift.story.SightingVaneBlock;
import dev.adrift.story.SteppingStoneBlock;
import dev.adrift.world.Lighthouses;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The in-game test's check of the later lights' puzzles (`/adrifttest puzzle n`, on a light the test has built): a wrong
 * answer first, through the pieces' own code, which must leave the vault locked, then the right one, as a player would
 * give it, which must open it. And a place to see each from (`/adrifttest puzzle n view`).
 */
final class Puzzles {
    private Puzzles() {}

    /** The topmost block of a kind in a column, or null. */
    private static BlockPos find(ServerLevel level, BlockPos column, Block block) {
        for (int y = level.getMaxY(); y >= level.getMinY(); y--) if (level.getBlockState(column.atY(y)).is(block)) return column.atY(y);
        return null;
    }

    private static boolean locked(ServerLevel level, BlockPos vault) {
        return vault != null && level.getBlockState(vault).getValue(KeeperVaultBlock.LOCKED);
    }

    private static void use(ServerLevel level, ServerPlayer player, BlockPos pos) {
        level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    static String solve(ServerPlayer player, int n) {
        ServerLevel level = player.level();
        long seed = level.getSeed();
        var puzzle = Lighthouses.puzzle(seed, n);
        BlockPos middle = Lighthouses.at(seed, n);
        BlockPos vault = find(level, middle.offset(Lighthouses.VAULT.getX(), 0, Lighthouses.VAULT.getZ()), ModRegistry.KEEPER_VAULT.get());
        StringBuilder said = new StringBuilder("puzzle " + n + " (" + puzzle.kind().name().toLowerCase(Locale.ROOT) + "): ");
        if (vault == null) return said.append("no vault").toString();
        boolean wrongHeld;
        switch (puzzle.kind()) {
            case SIGNAL -> {
                BlockPos lamp = find(level, middle.offset(Lighthouses.puzzle(level.getSeed(), n).pieces().getFirst().dx(), 0, Lighthouses.puzzle(level.getSeed(), n).pieces().getFirst().dz()), ModRegistry.SIGNAL_LAMP.get());
                if (lamp == null) return said.append("no signal lamp").toString();
                said.append("the lamp at ").append(lamp.getY() - middle.getY()).append(" up; ");
                // Wrong: the first flash the other way.
                player.setShiftKeyDown(puzzle.answer().get(0) == 0);
                use(level, player, lamp);
                wrongHeld = locked(level, vault);
                for (int flash : puzzle.answer()) {
                    player.setShiftKeyDown(flash == 1);
                    use(level, player, lamp);
                }
                player.setShiftKeyDown(false);
                said.append("flashed ").append(puzzle.answer());
            }
            case KEY -> {
                var piece = puzzle.pieces().get(0);
                BlockPos column = middle.offset(piece.dx(), 0, piece.dz());
                BlockPos box = find(level, column, Blocks.CHEST), buoy = find(level, column, Blocks.RED_WOOL);
                if (box == null || buoy == null) return said.append("no strongbox (").append(box).append(") or buoy (").append(buoy).append(")").toString();
                var chest = (net.minecraft.world.Container) level.getBlockEntity(box);
                int keys = 0;
                for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(ModRegistry.VAULT_KEY.get())) keys++;
                said.append("the strongbox ").append(buoy.getY() - box.getY()).append(" under the buoy, off the ").append(Lighthouses.EIGHT[piece.value()])
                        .append(" shore, ").append(Math.round(Math.hypot(piece.dx(), piece.dz()))).append(" out, holding the key ").append(keys).append("; ");
                // Wrong: the vault tried with an empty hand.
                use(level, player, vault);
                wrongHeld = locked(level, vault);
                ItemStack key = new ItemStack(ModRegistry.VAULT_KEY.get());
                player.setItemInHand(InteractionHand.MAIN_HAND, key);
                level.getBlockState(vault).useItemOn(key, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(vault), Direction.UP, vault, false));
                said.append("the key used up ").append(player.getMainHandItem().isEmpty());
            }
            case CODE -> {
                StringBuilder read = new StringBuilder();
                for (var piece : puzzle.pieces().subList(0, 3)) {
                    BlockPos sign = find(level, middle.offset(piece.dx(), 0, piece.dz()), Blocks.SPRUCE_SIGN);
                    read.append(sign != null && level.getBlockEntity(sign) instanceof SignBlockEntity entity ? entity.getFrontText().getMessage(1, false).getString() : "?");
                }
                BlockPos lockAt = find(level, middle.offset(Lighthouses.LOCK.getX(), 0, Lighthouses.LOCK.getZ()), ModRegistry.COMBINATION_LOCK.get());
                if (lockAt == null || !(level.getBlockEntity(lockAt) instanceof CombinationLockBlockEntity lock)) return said.append("no lock").toString();
                said.append("the figures read ").append(read).append(" (the number ").append(puzzle.answer()).append("); ");
                // Wrong: the last figure one too many.
                List<Integer> answer = puzzle.answer();
                for (int i = 0; i < 3; i++) {
                    int want = i == 2 ? (answer.get(i) + 1) % 10 : answer.get(i);
                    while (lock.dial(i) != want) lock.turn(i, true);
                }
                lock.tryHandle(player);
                wrongHeld = locked(level, vault);
                lock.turn(2, false);
                said.append("the lock tried at ").append(lock.dial(0)).append(lock.dial(1)).append(lock.dial(2)).append(" opened ").append(lock.tryHandle(player));
            }
            case VANES -> {
                BlockPos[] vanes = new BlockPos[3];
                for (int i = 0; i < 3; i++) {
                    var piece = puzzle.pieces().get(i);
                    vanes[i] = find(level, middle.offset(piece.dx(), 0, piece.dz()), ModRegistry.SIGHTING_VANE.get());
                    if (vanes[i] == null) return said.append("no vane ").append(i).toString();
                }
                said.append("the vanes on ");
                for (int i = 0; i < 3; i++) said.append(Lighthouses.name(puzzle.pieces().get(i).value())).append(" (").append(puzzle.answer().get(i)).append(") ");
                // Wrong: the first two set, the third still on the far side.
                for (int i = 0; i < 2; i++) {
                    for (int k = 0; k < 8 && !Lights.sighted(level.getBlockState(vanes[i]).getValue(SightingVaneBlock.POINT), puzzle.answer().get(i)); k++) use(level, player, vanes[i]);
                }
                wrongHeld = locked(level, vault);
                for (int k = 0; k < 8 && !Lights.sighted(level.getBlockState(vanes[2]).getValue(SightingVaneBlock.POINT), puzzle.answer().get(2)); k++) use(level, player, vanes[2]);
                said.append("set to ");
                for (BlockPos vane : vanes) said.append(Lighthouses.EIGHT[level.getBlockState(vane).getValue(SightingVaneBlock.POINT)]).append(' ');
            }
            case TITHE -> {
                AABB hut = new AABB(middle.getX() + Lighthouses.HUT_X0, level.getMinY(), middle.getZ() + Lighthouses.HUT_Z0,
                        middle.getX() + Lighthouses.HUT_X1 + 1, level.getMaxY(), middle.getZ() + Lighthouses.HUT_Z1 + 1);
                List<ItemFrame> frames = level.getEntitiesOfClass(ItemFrame.class, hut);
                said.append("frames in the hut ").append(frames.size()).append("; asked ");
                for (int kind : puzzle.answer()) said.append(Lighthouses.TITHE[kind]).append(' ');
                if (frames.size() < 3) return said.toString();
                // Wrong: one of them something it didn't ask for.
                int other = 0;
                while (puzzle.answer().contains(other)) other++;
                for (int i = 0; i < 3; i++) frames.get(i).setItem(item(i == 0 ? other : puzzle.answer().get(i)));
                Lights.tithe(level, frames.get(0).blockPosition());
                wrongHeld = locked(level, vault);
                frames.get(0).setItem(item(puzzle.answer().get(0)));
                said.append("; hung, the tithe taken ").append(!locked(level, vault) || Lights.tithe(level, frames.get(0).blockPosition()));
            }
            case STONES -> {
                var path = puzzle.pieces();
                BlockPos endAt = null;
                said.append("the way ").append(path.size() - 1).append(" stones long; ");
                // Wrong: a stone off the way, which sinks.
                BlockPos wrong = null;
                outer:
                for (int dx = Lighthouses.POND_X0; dx <= Lighthouses.POND_X1; dx++) {
                    for (int dz = Lighthouses.POND_Z0; dz <= Lighthouses.POND_Z1; dz++) {
                        int fx = dx, fz = dz;
                        if (path.stream().noneMatch(stone -> stone.dx() == fx && stone.dz() == fz)) {
                            wrong = find(level, middle.offset(dx, 0, dz), ModRegistry.STEPPING_STONE.get());
                            break outer;
                        }
                    }
                }
                if (wrong == null) return said.append("no stone off the way").toString();
                ModRegistry.STEPPING_STONE.get().stepOn(level, wrong, level.getBlockState(wrong), player);
                said.append("one off it sank ").append(level.getBlockState(wrong).getValue(SteppingStoneBlock.SUNK)).append("; ");
                wrongHeld = locked(level, vault);
                int held = 0;
                for (int i = 0; i < path.size(); i++) {
                    BlockPos stone = find(level, middle.offset(path.get(i).dx(), 0, path.get(i).dz()), ModRegistry.STEPPING_STONE.get());
                    if (stone == null) return said.append("no stone ").append(i).toString();
                    var state = level.getBlockState(stone);
                    if (i == path.size() - 1) {
                        endAt = stone;
                        said.append("the far bank's stone ").append(state.getValue(SteppingStoneBlock.END)).append("; ");
                    }
                    ModRegistry.STEPPING_STONE.get().stepOn(level, stone, state, player);
                    if (!level.getBlockState(stone).getValue(SteppingStoneBlock.SUNK)) held++;
                }
                said.append(held).append(" of ").append(path.size()).append(" held");
            }
            default -> {
                return said.append("not one of the later puzzles").toString();
            }
        }
        return said.append("; a wrong answer left it locked ").append(wrongHeld).append(", the right one opened it ").append(!locked(level, vault)).toString();
    }

    private static ItemStack item(int kind) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(Lighthouses.TITHE[kind])));
    }

    /** Where to see light n's puzzle from: "view n x y z facing fx fy fz". */
    static String view(ServerPlayer player, int n) {
        ServerLevel level = player.level();
        long seed = level.getSeed();
        var puzzle = Lighthouses.puzzle(seed, n);
        BlockPos middle = Lighthouses.at(seed, n);
        BlockPos vault = find(level, middle.offset(Lighthouses.VAULT.getX(), 0, Lighthouses.VAULT.getZ()), ModRegistry.KEEPER_VAULT.get());
        int floor = vault == null ? middle.getY() : vault.getY();
        Vec3 focus, eye;
        switch (puzzle.kind()) {
            case SIGNAL -> {
                BlockPos lamp = find(level, middle.offset(Lighthouses.puzzle(level.getSeed(), n).pieces().getFirst().dx(), 0, Lighthouses.puzzle(level.getSeed(), n).pieces().getFirst().dz()), ModRegistry.SIGNAL_LAMP.get());
                focus = Vec3.atCenterOf(lamp == null ? middle : lamp);
                eye = focus.add(2.6, 0.4, 1.8);
            }
            case KEY -> {
                // From above the water, out to sea of the buoy, looking down at it and the strongbox below.
                var piece = puzzle.pieces().get(0);
                BlockPos column = middle.offset(piece.dx(), 0, piece.dz());
                BlockPos box = find(level, column, Blocks.CHEST), buoy = find(level, column, Blocks.RED_WOOL);
                Vec3 out = new Vec3(piece.dx(), 0, piece.dz()).normalize();
                focus = buoy == null || box == null ? Vec3.atCenterOf(middle) : Vec3.atCenterOf(buoy).add(Vec3.atCenterOf(box)).scale(0.5);
                eye = (buoy == null ? focus : Vec3.atCenterOf(buoy)).add(out.scale(5)).add(0, 4, 0);
            }
            case CODE -> {
                var piece = puzzle.pieces().get(0);
                BlockPos sign = find(level, middle.offset(piece.dx(), 0, piece.dz()), Blocks.SPRUCE_SIGN);
                focus = Vec3.atCenterOf(sign == null ? middle : sign);
                eye = focus.add(0, 0.3, -1.9);
            }
            case VANES -> {
                focus = new Vec3(middle.getX() - 9, floor + 1.5, middle.getZ() + 0.5);
                eye = focus.add(-6, 3, 5);
            }
            case TITHE -> {
                focus = new Vec3(middle.getX() + 5.8, floor + 1.5, middle.getZ() - 1.0);
                eye = new Vec3(middle.getX() + 7.0, floor + 1.6, middle.getZ() + 1.4);
            }
            default -> {
                focus = new Vec3(middle.getX() - 7.5, floor - 1, middle.getZ() - 0.5);
                eye = focus.add(1.5, 6, 7);
            }
        }
        // Where the player's feet go, for their eyes to be there; and what they face, lowered as much (facing aims from the
        // feet, so the line from the eyes runs to the focus).
        return String.format(Locale.ROOT, "view %d %.2f %.2f %.2f facing %.2f %.2f %.2f", n, eye.x, eye.y - 1.62, eye.z, focus.x, focus.y - 1.62, focus.z);
    }
}
