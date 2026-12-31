package dev.korus.reptilesanddinosaurs.client.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class LizardRenderState extends LivingEntityRenderState {
    /** The colour of the lizard, an index into {@link dev.korus.reptilesanddinosaurs.entity.Lizard#VARIANTS}. */
    public int variant;
}
