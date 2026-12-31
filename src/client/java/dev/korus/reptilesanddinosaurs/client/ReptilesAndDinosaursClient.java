package dev.korus.reptilesanddinosaurs.client;

import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.client.model.BrachiosaurusModel;
import dev.korus.reptilesanddinosaurs.client.model.ChameleonModel;
import dev.korus.reptilesanddinosaurs.client.model.LizardModel;
import dev.korus.reptilesanddinosaurs.client.model.ParasaurolophusModel;
import dev.korus.reptilesanddinosaurs.client.model.TriceratopsModel;
import dev.korus.reptilesanddinosaurs.client.render.BrachiosaurusRenderer;
import dev.korus.reptilesanddinosaurs.client.render.ChameleonRenderer;
import dev.korus.reptilesanddinosaurs.client.render.LizardRenderer;
import dev.korus.reptilesanddinosaurs.client.render.ParasaurolophusRenderer;
import dev.korus.reptilesanddinosaurs.client.render.TriceratopsRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ReptilesAndDinosaursClient implements ClientModInitializer {
    public static final ModelLayerLocation CHAMELEON_LAYER = new ModelLayerLocation(ReptilesAndDinosaursMod.id("chameleon"), "main");
    public static final ModelLayerLocation LIZARD_LAYER = new ModelLayerLocation(ReptilesAndDinosaursMod.id("lizard"), "main");
    public static final ModelLayerLocation TRICERATOPS_LAYER = new ModelLayerLocation(ReptilesAndDinosaursMod.id("triceratops"), "main");
    public static final ModelLayerLocation BRACHIOSAURUS_LAYER = new ModelLayerLocation(ReptilesAndDinosaursMod.id("brachiosaurus"), "main");
    public static final ModelLayerLocation PARASAUROLOPHUS_LAYER = new ModelLayerLocation(ReptilesAndDinosaursMod.id("parasaurolophus"), "main");

    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        EntityRendererRegistry.register(ReptilesAndDinosaursMod.CHAMELEON, ChameleonRenderer::new);
        EntityRendererRegistry.register(ReptilesAndDinosaursMod.LIZARD, LizardRenderer::new);
        EntityRendererRegistry.register(ReptilesAndDinosaursMod.TRICERATOPS, TriceratopsRenderer::new);
        EntityRendererRegistry.register(ReptilesAndDinosaursMod.BRACHIOSAURUS, BrachiosaurusRenderer::new);
        EntityRendererRegistry.register(ReptilesAndDinosaursMod.PARASAUROLOPHUS, ParasaurolophusRenderer::new);
        ModelLayerRegistry.registerModelLayer(CHAMELEON_LAYER, ChameleonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(LIZARD_LAYER, LizardModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(TRICERATOPS_LAYER, TriceratopsModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(BRACHIOSAURUS_LAYER, BrachiosaurusModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(PARASAUROLOPHUS_LAYER, ParasaurolophusModel::createBodyLayer);
        ReptilesAndDinosaursMod.LOGGER.info("Reptiles and Dinosaurs client initialised");
    }
}
