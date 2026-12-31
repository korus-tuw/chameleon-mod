package dev.korus.reptilesanddinosaurs.client.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ChameleonRenderState extends LivingEntityRenderState {
    /** Opacity of the model: 1 is fully visible, {@link dev.korus.reptilesanddinosaurs.entity.Chameleon#CAMOUFLAGE_ALPHA} while camouflaged. */
    public float camouflageAlpha = 1.0F;
    /** How far the tongue is out: 0 is pulled in, 1 is fully out. */
    public float tongueExtension;
}
