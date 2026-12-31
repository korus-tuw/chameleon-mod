package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.LizardModel;
import dev.korus.reptilesanddinosaurs.entity.Lizard;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import java.util.List;

public class LizardRenderer extends MobRenderer<Lizard, LizardRenderState, LizardModel> {
    /** One texture per colour, in the order of {@link Lizard#VARIANTS}. */
    private static final List<Identifier> TEXTURES = Lizard.VARIANTS.stream()
            .map(name -> ReptilesAndDinosaursMod.id("textures/entity/lizard/" + name + ".png"))
            .toList();
    /** The model is authored a little too large for the 0.6 x 0.4 hitbox. */
    private static final float MODEL_SCALE = 0.8F;

    public LizardRenderer(EntityRendererProvider.Context context) {
        super(context, new LizardModel(context.bakeLayer(ReptilesAndDinosaursClient.LIZARD_LAYER)), 0.3F);
    }

    @Override
    public LizardRenderState createRenderState() {
        return new LizardRenderState();
    }

    @Override
    public void extractRenderState(Lizard entity, LizardRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.variant = entity.getVariant();
    }

    @Override
    public Identifier getTextureLocation(LizardRenderState state) {
        int variant = state.variant >= 0 && state.variant < TEXTURES.size() ? state.variant : 0;
        return TEXTURES.get(variant);
    }

    @Override
    protected void scale(LizardRenderState state, PoseStack poseStack) {
        // the scale is applied around the feet
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }
}
