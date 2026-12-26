package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.predator.Scarback;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Draws the Scarback (see {@link ScarbackModel}). */
public class ScarbackRenderer extends MobRenderer<Scarback, ScarbackRenderer.State, ScarbackModel> {
    private static final Identifier TEXTURE = Adrift.id("textures/entity/scarback.png");

    public ScarbackRenderer(EntityRendererProvider.Context context) {
        super(context, new ScarbackModel(context.bakeLayer(ScarbackModel.LAYER)), 0.0F);
    }

    public static class State extends LivingEntityRenderState {
        boolean biting;
        boolean swimming;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Scarback entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.biting = entity.biting();
        state.swimming = entity.getDeltaMovement().lengthSqr() > 0.002;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }
}
