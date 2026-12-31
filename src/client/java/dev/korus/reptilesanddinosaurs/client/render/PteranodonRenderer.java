package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.PteranodonModel;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Pteranodon;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class PteranodonRenderer extends MobRenderer<Pteranodon, DinosaurRenderState, PteranodonModel> {
    private static final Identifier TEXTURE = ReptilesAndDinosaursMod.id("textures/entity/dinosaur/pteranodon.png");

    public PteranodonRenderer(EntityRendererProvider.Context context) {
        super(context, new PteranodonModel(context.bakeLayer(ReptilesAndDinosaursClient.PTERANODON_LAYER)), 0.5F);
    }

    @Override
    public DinosaurRenderState createRenderState() {
        return new DinosaurRenderState();
    }

    @Override
    public void extractRenderState(Pteranodon entity, DinosaurRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.flight = entity.getFlightAmount(partialTicks);
        state.dive = entity.getDiveAmount(partialTicks);
        state.carrying = entity.isCarrying();
    }

    @Override
    public Identifier getTextureLocation(DinosaurRenderState state) {
        return TEXTURE;
    }
}
