package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.ChameleonModel;
import dev.korus.reptilesanddinosaurs.entity.Chameleon;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class ChameleonRenderer extends MobRenderer<Chameleon, ChameleonRenderState, ChameleonModel> {
    private static final Identifier TEXTURE = ReptilesAndDinosaursMod.id("textures/entity/chameleon.png");
    /** The model is authored a little too large for the 0.6 x 0.6 hitbox. */
    private static final float MODEL_SCALE = 0.8F;

    public ChameleonRenderer(EntityRendererProvider.Context context) {
        super(context, new ChameleonModel(context.bakeLayer(ReptilesAndDinosaursClient.CHAMELEON_LAYER)), 0.3F);
    }

    @Override
    public ChameleonRenderState createRenderState() {
        return new ChameleonRenderState();
    }

    @Override
    public void extractRenderState(Chameleon entity, ChameleonRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.camouflageAlpha = entity.getCamouflageAlpha(partialTicks);
        state.tongueExtension = entity.getTongueExtension(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(ChameleonRenderState state) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(ChameleonRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        Identifier texture = this.getTextureLocation(state);
        if (forceTransparent) {
            return RenderTypes.entityTranslucentCullItemTarget(texture);
        } else if (isBodyVisible) {
            // the cutout type ignores the alpha of the colour, blending needs the translucent type
            return state.camouflageAlpha < 1.0F ? RenderTypes.entityTranslucent(texture) : this.model.renderType(texture);
        } else {
            return appearGlowing ? RenderTypes.outline(texture) : null;
        }
    }

    @Override
    protected int getModelTint(ChameleonRenderState state) {
        // white, only the alpha channel carries the transparency
        return ARGB.white(state.camouflageAlpha);
    }

    @Override
    protected float getShadowStrength(ChameleonRenderState state) {
        // a transparent animal does not throw a solid shadow
        return super.getShadowStrength(state) * state.camouflageAlpha;
    }

    @Override
    protected void scale(ChameleonRenderState state, PoseStack poseStack) {
        // babies are drawn with the same model at half size; the scale is applied around the feet
        float scale = MODEL_SCALE * (state.isBaby ? state.ageScale : 1.0F);
        poseStack.scale(scale, scale, scale);
    }
}
