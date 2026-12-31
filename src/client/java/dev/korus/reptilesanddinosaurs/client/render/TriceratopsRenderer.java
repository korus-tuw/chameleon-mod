package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.TriceratopsModel;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Triceratops;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class TriceratopsRenderer extends MobRenderer<Triceratops, DinosaurRenderState, TriceratopsModel> {
    private static final Identifier TEXTURE = ReptilesAndDinosaursMod.id("textures/entity/dinosaur/triceratops.png");

    public TriceratopsRenderer(EntityRendererProvider.Context context) {
        super(context, new TriceratopsModel(context.bakeLayer(ReptilesAndDinosaursClient.TRICERATOPS_LAYER)), 1.0F);
    }

    @Override
    public DinosaurRenderState createRenderState() {
        return new DinosaurRenderState();
    }

    @Override
    public void extractRenderState(Triceratops entity, DinosaurRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.charge = entity.getChargeAmount(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(DinosaurRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(DinosaurRenderState state, PoseStack poseStack) {
        // babies, which only a spawn egg on an adult can make, are drawn smaller around the feet
        float scale = state.isBaby ? state.ageScale : 1.0F;
        poseStack.scale(scale, scale, scale);
    }
}
