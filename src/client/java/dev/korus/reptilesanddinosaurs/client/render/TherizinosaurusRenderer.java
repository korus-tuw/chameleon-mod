package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.TherizinosaurusModel;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Therizinosaurus;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class TherizinosaurusRenderer extends MobRenderer<Therizinosaurus, DinosaurRenderState, TherizinosaurusModel> {
    private static final Identifier TEXTURE = ReptilesAndDinosaursMod.id("textures/entity/dinosaur/therizinosaurus.png");
    /** The model is drawn a little larger, so that the head reaches the top of the 3.4 blocks high hitbox. */
    private static final float MODEL_SCALE = 1.05F;

    public TherizinosaurusRenderer(EntityRendererProvider.Context context) {
        super(context, new TherizinosaurusModel(context.bakeLayer(ReptilesAndDinosaursClient.THERIZINOSAURUS_LAYER)), 0.8F);
    }

    @Override
    public DinosaurRenderState createRenderState() {
        return new DinosaurRenderState();
    }

    @Override
    public void extractRenderState(Therizinosaurus entity, DinosaurRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.shear = entity.getShearAmount(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(DinosaurRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(DinosaurRenderState state, PoseStack poseStack) {
        // the scale is applied around the feet
        float scale = MODEL_SCALE * (state.isBaby ? state.ageScale : 1.0F);
        poseStack.scale(scale, scale, scale);
    }
}
