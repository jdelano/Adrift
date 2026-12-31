package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.predator.Gnawfin;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Draws a gnawfin (see {@link GnawfinModel}), its eyes and flanks glowing faintly so a school shows in a storm's dark sea. */
public class GnawfinRenderer extends MobRenderer<Gnawfin, GnawfinRenderer.State, GnawfinModel> {
    private static final Identifier TEXTURE = Adrift.id("textures/entity/gnawfin.png");
    /** Its glow (eyes and a line down each flank), drawn lit whatever the light, as a spider's eyes are. */
    private static final RenderType GLOW = RenderTypes.eyes(Adrift.id("textures/entity/gnawfin_glow.png"));

    public GnawfinRenderer(EntityRendererProvider.Context context) {
        super(context, new GnawfinModel(context.bakeLayer(GnawfinModel.LAYER)), 0.0F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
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
    public void extractRenderState(Gnawfin entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.biting = entity.biting();
        state.swimming = entity.getDeltaMovement().lengthSqr() > 0.002;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }
}
