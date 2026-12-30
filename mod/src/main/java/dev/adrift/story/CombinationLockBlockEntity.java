package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The combination lock's three dials (see {@link CombinationLockBlock}). */
public class CombinationLockBlockEntity extends BlockEntity implements MenuProvider {
    private final int[] dials = new int[3];

    /** What its screen shows: the three dials. */
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return dials[index];
        }

        @Override
        public void set(int index, int value) {
            dials[index] = Math.floorMod(value, 10);
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public CombinationLockBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.COMBINATION_LOCK_ENTITY.get(), pos, state);
    }

    public int dial(int i) {
        return dials[i];
    }

    /** A dial turned up or down a figure, wrapping round. */
    public void turn(int i, boolean up) {
        dials[i] = Math.floorMod(dials[i] + (up ? 1 : -1), 10);
        if (level != null) level.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.3F, 1.8F);
        setChanged();
    }

    /** Its handle tried: whether the figures are the vault's number (and if they are, the vault opens). */
    public boolean tryHandle(Player player) {
        if (!(level instanceof ServerLevel server)) return false;
        boolean open = Lights.tryCode(server, worldPosition, new int[] {dials[0], dials[1], dials[2]});
        if (!open) {
            level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
            player.sendOverlayMessage(Component.translatable("message.adrift.lock_holds"));
        }
        return open;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.adrift.combination_lock");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CombinationLockMenu(containerId, inventory, data, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int i = 0; i < 3; i++) dials[i] = Math.floorMod(input.getIntOr("Dial" + i, 0), 10);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int i = 0; i < 3; i++) output.putInt("Dial" + i, dials[i]);
    }
}
