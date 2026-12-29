package dev.korus.chameleon.client;

import dev.korus.chameleon.ChameleonMod;
import dev.korus.chameleon.client.model.ChameleonModel;
import dev.korus.chameleon.client.model.LizardModel;
import dev.korus.chameleon.client.render.ChameleonRenderer;
import dev.korus.chameleon.client.render.LizardRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ChameleonClient implements ClientModInitializer {
    public static final ModelLayerLocation CHAMELEON_LAYER = new ModelLayerLocation(ChameleonMod.id("chameleon"), "main");
    public static final ModelLayerLocation LIZARD_LAYER = new ModelLayerLocation(ChameleonMod.id("lizard"), "main");

    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        EntityRendererRegistry.register(ChameleonMod.CHAMELEON, ChameleonRenderer::new);
        EntityRendererRegistry.register(ChameleonMod.LIZARD, LizardRenderer::new);
        ModelLayerRegistry.registerModelLayer(CHAMELEON_LAYER, ChameleonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(LIZARD_LAYER, LizardModel::createBodyLayer);
        ChameleonMod.LOGGER.info("Chameleon client initialised");
    }
}
