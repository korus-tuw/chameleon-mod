package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.ParasaurolophusModel;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Parasaurolophus;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class ParasaurolophusRenderer extends MobRenderer<Parasaurolophus, DinosaurRenderState, ParasaurolophusModel> {
    private static final Identifier TEXTURE = ReptilesAndDinosaursMod.id("textures/entity/dinosaur/parasaurolophus.png");
    /** The model is drawn a little larger, so that the crest reaches the top of the 3.2 blocks high hitbox. */
    private static final float MODEL_SCALE = 1.1F;

    public ParasaurolophusRenderer(EntityRendererProvider.Context context) {
        super(context, new ParasaurolophusModel(context.bakeLayer(ReptilesAndDinosaursClient.PARASAUROLOPHUS_LAYER)), 0.8F);
    }

    @Override
    public DinosaurRenderState createRenderState() {
        return new DinosaurRenderState();
    }

    @Override
    public void extractRenderState(Parasaurolophus entity, DinosaurRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.call = entity.getCallAmount(partialTicks);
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
