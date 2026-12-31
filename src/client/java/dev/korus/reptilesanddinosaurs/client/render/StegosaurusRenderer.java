package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.StegosaurusModel;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Stegosaurus;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class StegosaurusRenderer extends MobRenderer<Stegosaurus, DinosaurRenderState, StegosaurusModel> {
    private static final Identifier TEXTURE = ReptilesAndDinosaursMod.id("textures/entity/dinosaur/stegosaurus.png");
    /** The model is drawn a little larger, so that the tallest plates reach the top of the 2.8 blocks high hitbox. */
    private static final float MODEL_SCALE = 1.1F;

    public StegosaurusRenderer(EntityRendererProvider.Context context) {
        super(context, new StegosaurusModel(context.bakeLayer(ReptilesAndDinosaursClient.STEGOSAURUS_LAYER)), 0.9F);
    }

    @Override
    public DinosaurRenderState createRenderState() {
        return new DinosaurRenderState();
    }

    @Override
    public void extractRenderState(Stegosaurus entity, DinosaurRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.tailSwing = entity.getTailSwing(partialTicks);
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
