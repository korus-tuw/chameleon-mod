package dev.korus.reptilesanddinosaurs.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.ReptilesAndDinosaursClient;
import dev.korus.reptilesanddinosaurs.client.model.BrachiosaurusModel;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Brachiosaurus;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class BrachiosaurusRenderer extends MobRenderer<Brachiosaurus, DinosaurRenderState, BrachiosaurusModel> {
    private static final Identifier TEXTURE = ReptilesAndDinosaursMod.id("textures/entity/dinosaur/brachiosaurus.png");

    public BrachiosaurusRenderer(EntityRendererProvider.Context context) {
        super(context, new BrachiosaurusModel(context.bakeLayer(ReptilesAndDinosaursClient.BRACHIOSAURUS_LAYER)), 1.3F);
    }

    @Override
    public DinosaurRenderState createRenderState() {
        return new DinosaurRenderState();
    }

    @Override
    public void extractRenderState(Brachiosaurus entity, DinosaurRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.neckRaise = entity.getNeckRaise(partialTicks);
        state.biteHeight = entity.getNeckHeight(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(DinosaurRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(DinosaurRenderState state, PoseStack poseStack) {
        float scale = state.isBaby ? state.ageScale : 1.0F;
        poseStack.scale(scale, scale, scale);
    }
}
