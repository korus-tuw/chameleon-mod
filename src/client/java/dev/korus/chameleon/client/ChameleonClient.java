package dev.korus.chameleon.client;

import dev.korus.chameleon.ChameleonMod;
import dev.korus.chameleon.client.model.ChameleonModel;
import dev.korus.chameleon.client.render.ChameleonRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ChameleonClient implements ClientModInitializer {
    public static final ModelLayerLocation CHAMELEON_LAYER = new ModelLayerLocation(ChameleonMod.id("chameleon"), "main");

    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        EntityRendererRegistry.register(ChameleonMod.CHAMELEON, ChameleonRenderer::new);
        ModelLayerRegistry.registerModelLayer(CHAMELEON_LAYER, ChameleonModel::createBodyLayer);
        ChameleonMod.LOGGER.info("Chameleon client initialised");
    }
}
