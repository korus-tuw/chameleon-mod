package dev.korus.reptilesanddinosaurs.client.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** The render state of the dinosaurs; each of them uses the fields of its own mechanic. */
public class DinosaurRenderState extends LivingEntityRenderState {
    /** Triceratops: how far the head is lowered for the charge, 0 to 1. */
    public float charge;
    /** Brachiosaurus: how far the neck is raised to the leaves, 0 to 1, and how high the leaf lies above the shoulder. */
    public float neckRaise;
    public float biteHeight;
    /** Parasaurolophus: how far the head is thrown back for the call, 0 to 1. */
    public float call;
    /** Pteranodon: how far the wings are spread, 0 to 1; how far it leans into the dive, 0 to 1; whether it carries a fish. */
    public float flight;
    public float dive;
    public boolean carrying;
    /** Stegosaurus: how far the tail is swept sideways, -1 (left) to 1 (right). */
    public float tailSwing;
    /** Therizinosaurus: how far the claws are swept, 0 to 1. */
    public float shear;
}
