package dev.korus.reptilesanddinosaurs.client;

import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.model.ChameleonModel;
import dev.korus.reptilesanddinosaurs.client.model.LizardModel;
import dev.korus.reptilesanddinosaurs.client.render.ChameleonRenderer;
import dev.korus.reptilesanddinosaurs.client.render.LizardRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ReptilesAndDinosaursClient implements ClientModInitializer {
    public static final ModelLayerLocation CHAMELEON_LAYER = new ModelLayerLocation(ReptilesAndDinosaursMod.id("chameleon"), "main");
    public static final ModelLayerLocation LIZARD_LAYER = new ModelLayerLocation(ReptilesAndDinosaursMod.id("lizard"), "main");

    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        EntityRendererRegistry.register(ReptilesAndDinosaursMod.CHAMELEON, ChameleonRenderer::new);
        EntityRendererRegistry.register(ReptilesAndDinosaursMod.LIZARD, LizardRenderer::new);
        ModelLayerRegistry.registerModelLayer(CHAMELEON_LAYER, ChameleonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(LIZARD_LAYER, LizardModel::createBodyLayer);
        ReptilesAndDinosaursMod.LOGGER.info("Reptiles and Dinosaurs client initialised");
    }
}
