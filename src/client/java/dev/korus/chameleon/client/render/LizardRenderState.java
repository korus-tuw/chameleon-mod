package dev.korus.chameleon.client.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class LizardRenderState extends LivingEntityRenderState {
    /** The colour of the lizard, an index into {@link dev.korus.chameleon.entity.Lizard#VARIANTS}. */
    public int variant;
}
