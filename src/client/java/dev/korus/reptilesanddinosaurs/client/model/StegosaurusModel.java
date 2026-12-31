package dev.korus.reptilesanddinosaurs.client.model;

import dev.korus.reptilesanddinosaurs.client.render.DinosaurRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A heavy four-legged body with a high arched back that carries two rows of plates, a small head that hangs low and a
 * long tail with four spikes. The plates get bigger towards the middle of the back; the feet are at y = 24, the front
 * is the negative z axis. See {@code tools/dinosaur_skins.py} for the texture regions.
 */
public class StegosaurusModel extends EntityModel<DinosaurRenderState> {
    private static final float PI = (float) Math.PI;
    /** The plates along the back: the position along the body, the height, the length; they stand alternately left and right. */
    private static final float[][] PLATES = {{-14.0F, 8.0F, 5.0F}, {-8.0F, 12.0F, 7.0F}, {-2.0F, 14.0F, 8.0F}, {4.0F, 13.0F, 8.0F}, {10.0F, 10.0F, 6.0F}, {16.0F, 6.0F, 4.0F}};

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightHindLeg;

    public StegosaurusModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = this.body.getChild("neck");
        this.head = this.neck.getChild("head");
        this.tail1 = this.body.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.leftFrontLeg = this.body.getChild("left_front_leg");
        this.rightFrontLeg = this.body.getChild("right_front_leg");
        this.leftHindLeg = this.body.getChild("left_hind_leg");
        this.rightHindLeg = this.body.getChild("right_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-12.0F, -8.0F, -20.0F, 24.0F, 16.0F, 40.0F)
                        .texOffs(0, 58).addBox(-9.0F, -13.0F, -14.0F, 18.0F, 6.0F, 26.0F),   // the arch of the back
                PartPose.offset(0.0F, 6.0F, 0.0F)
        );
        PartDefinition neck = body.addOrReplaceChild(
                "neck",
                CubeListBuilder.create().texOffs(0, 90).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, -21.0F, 0.25F, 0.0F, 0.0F)
        );
        neck.addOrReplaceChild(
                "head",
                CubeListBuilder.create().texOffs(36, 90).addBox(-4.0F, -3.5F, -10.0F, 8.0F, 7.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, -5.0F, 0.2F, 0.0F, 0.0F)
        );
        // two rows of plates, leaning backwards; the texture offsets lie in a row at v = 90
        for (int i = 0; i < PLATES.length; i++) {
            float[] plate = PLATES[i];
            float height = plate[1];
            float length = plate[2];
            body.addOrReplaceChild(
                    "plate" + i,
                    CubeListBuilder.create().texOffs(80 + i * 20, 90).addBox(-0.5F, -height, -length / 2.0F, 1.0F, height, length),
                    PartPose.offsetAndRotation(i % 2 == 0 ? 2.5F : -2.5F, -12.0F, plate[0], -0.3F, 0.0F, 0.0F)
            );
        }
        PartDefinition tail1 = body.addOrReplaceChild(
                "tail1",
                CubeListBuilder.create().texOffs(0, 112).addBox(-4.0F, -4.0F, 0.0F, 8.0F, 8.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, 20.0F, -0.15F, 0.0F, 0.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
                "tail2",
                CubeListBuilder.create().texOffs(48, 112).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 11.0F, -0.15F, 0.0F, 0.0F)
        );
        PartDefinition tail3 = tail2.addOrReplaceChild(
                "tail3",
                CubeListBuilder.create().texOffs(88, 112).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 9.0F, -0.1F, 0.0F, 0.0F)
        );
        // four spikes that point backwards and outwards, two on each side
        for (String side : new String[]{"left", "right"}) {
            boolean left = side.equals("left");
            for (int i = 0; i < 2; i++) {
                tail3.addOrReplaceChild(
                        side + "_spike" + i,
                        CubeListBuilder.create().texOffs(120, 112).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 14.0F),
                        PartPose.offsetAndRotation(left ? 1.5F : -1.5F, i == 0 ? -0.5F : 1.5F, 7.0F,
                                -0.35F - i * 0.2F, left ? 0.3F + i * 0.15F : -0.3F - i * 0.15F, 0.0F)
                );
            }
        }
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(0, 140).addBox(-3.5F, 0.0F, -5.0F, 7.0F, 16.0F, 10.0F);
        body.addOrReplaceChild("left_front_leg", frontLeg, PartPose.offset(8.0F, 2.0F, -12.0F));
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-8.0F, 2.0F, -12.0F));
        CubeListBuilder hindLeg = CubeListBuilder.create()
                .texOffs(40, 140).addBox(-4.0F, 0.0F, -5.5F, 8.0F, 16.0F, 11.0F)
                .texOffs(88, 140).addBox(-5.0F, -6.0F, -7.0F, 10.0F, 8.0F, 14.0F);    // the thigh
        body.addOrReplaceChild("left_hind_leg", hindLeg, PartPose.offset(8.0F, 2.0F, 10.0F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-8.0F, 2.0F, 10.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(DinosaurRenderState state) {
        super.setupAnim(state);
        // the small head follows the view; the neck takes half of the turn
        this.neck.xRot = 0.25F + state.xRot * Mth.DEG_TO_RAD * 0.5F;
        this.neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
        this.head.xRot = 0.2F + state.xRot * Mth.DEG_TO_RAD * 0.4F;

        float walkPos = state.walkAnimationPos * 0.6662F;
        float walkSpeed = state.walkAnimationSpeed;
        this.leftFrontLeg.xRot = Mth.cos(walkPos) * 0.6F * walkSpeed;
        this.rightFrontLeg.xRot = Mth.cos(walkPos + PI) * 0.6F * walkSpeed;
        this.leftHindLeg.xRot = Mth.cos(walkPos + PI) * 0.6F * walkSpeed;
        this.rightHindLeg.xRot = Mth.cos(walkPos) * 0.6F * walkSpeed;

        // the tail sways gently, and sweeps far to the side of an attacker
        float sway = Mth.sin(state.ageInTicks * 0.06F) * 0.08F;
        this.tail1.yRot = sway + state.tailSwing * 0.6F;
        this.tail2.yRot = sway * 1.3F + state.tailSwing * 0.7F;
        this.tail3.yRot = sway * 1.6F + state.tailSwing * 0.7F;
    }
}
