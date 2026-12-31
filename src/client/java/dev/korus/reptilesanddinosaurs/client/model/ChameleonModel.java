package dev.korus.reptilesanddinosaurs.client.model;

import dev.korus.reptilesanddinosaurs.client.render.ChameleonRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class ChameleonModel extends EntityModel<ChameleonRenderState> {
    private static final float PI = (float) Math.PI;
    /** How far the tongue reaches in units of the model (16 units are one block before the model is scaled). */
    private static final float TONGUE_LENGTH = 24.0F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart leftEye;
    private final ModelPart rightEye;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart tail4;
    private final ModelPart tail5;
    private final ModelPart leftHindLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightFrontLeg;

    public ChameleonModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.tongue = this.head.getChild("tongue");
        this.leftEye = this.head.getChild("left_eye");
        this.rightEye = this.head.getChild("right_eye");
        this.tail2 = this.body.getChild("tail1").getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.tail5 = this.tail4.getChild("tail5");
        this.leftHindLeg = this.body.getChild("left_hind_leg");
        this.rightHindLeg = this.body.getChild("right_hind_leg");
        this.leftFrontLeg = this.body.getChild("left_front_leg");
        this.rightFrontLeg = this.body.getChild("right_front_leg");
    }

    /**
     * A lizard with a laterally compressed body, a casque on the head, two big eyes that move like turrets, short legs
     * and a long tail that is coiled up behind. The front of the model is the negative z axis; see the texture generator
     * in {@code tools/make_textures.py} for the meaning of every region of the 64 x 128 texture.
     */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -4.0F, 6.0F, 5.0F, 8.0F)
                        .texOffs(0, 32).addBox(0.0F, -3.5F, -3.0F, 0.0F, 1.0F, 6.0F), // crest on the back
                PartPose.offset(0.0F, 18.5F, 0.0F)
        );
        PartDefinition head = body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 4.0F)
                        .texOffs(0, 26).addBox(-1.0F, -4.0F, -2.0F, 2.0F, 2.0F, 2.0F)   // casque
                        .texOffs(10, 26).addBox(-1.0F, -1.0F, -6.0F, 2.0F, 2.0F, 2.0F), // snout
                PartPose.offset(0.0F, -1.5F, -3.5F)
        );
        // The tongue lies inside the snout and is stretched out of it: the pivot sits one unit behind the tip of the
        // snout, and only the scale along the z axis changes, so the tongue grows out of the mouth.
        PartDefinition tongue = head.addOrReplaceChild(
                "tongue",
                CubeListBuilder.create().texOffs(0, 64).addBox(-0.5F, -0.5F, -TONGUE_LENGTH, 1.0F, 1.0F, TONGUE_LENGTH),
                PartPose.offset(0.0F, 0.2F, -5.0F)
        );
        tongue.addOrReplaceChild(
                "tongue_tip",
                CubeListBuilder.create().texOffs(52, 64).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, -TONGUE_LENGTH)
        );
        // the pupils are painted on the west face of the eye texture, so the left eye is mirrored
        head.addOrReplaceChild(
                "left_eye",
                CubeListBuilder.create().mirror().texOffs(20, 26).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(2.0F, -0.5F, -2.0F)
        );
        head.addOrReplaceChild(
                "right_eye",
                CubeListBuilder.create().texOffs(20, 26).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(-2.0F, -0.5F, -2.0F)
        );
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(30, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(40, 0).addBox(-1.0F, 2.0F, -2.0F, 2.0F, 1.0F, 3.0F); // foot with the toes to the front
        body.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(2.2F, 2.5F, 3.0F));
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.2F, 2.5F, 3.0F));
        body.addOrReplaceChild("left_front_leg", leg, PartPose.offset(2.2F, 2.5F, -2.5F));
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.2F, 2.5F, -2.5F));
        // five segments that bend more and more downwards make the coil
        PartDefinition tail1 = body.addOrReplaceChild(
                "tail1", CubeListBuilder.create().texOffs(0, 44).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, -0.5F, 0.0F, 0.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
                "tail2", CubeListBuilder.create().texOffs(10, 44).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, -0.8F, 0.0F, 0.0F)
        );
        PartDefinition tail3 = tail2.addOrReplaceChild(
                "tail3", CubeListBuilder.create().texOffs(20, 44).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, -0.9F, 0.0F, 0.0F)
        );
        PartDefinition tail4 = tail3.addOrReplaceChild(
                "tail4", CubeListBuilder.create().texOffs(30, 44).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, -0.8F, 0.0F, 0.0F)
        );
        tail4.addOrReplaceChild(
                "tail5", CubeListBuilder.create().texOffs(40, 44).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, -0.7F, 0.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 64, 128);
    }

    @Override
    public void setupAnim(ChameleonRenderState state) {
        super.setupAnim(state);
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        // a scale of zero would be a degenerate matrix, this little rest stays inside the snout
        this.tongue.zScale = 0.01F + 0.99F * Mth.clamp(state.tongueExtension, 0.0F, 1.0F);

        float walkPos = state.walkAnimationPos * 0.6662F;
        float walkSpeed = state.walkAnimationSpeed;
        this.leftFrontLeg.xRot = Mth.cos(walkPos) * 1.2F * walkSpeed;
        this.rightFrontLeg.xRot = Mth.cos(walkPos + PI) * 1.2F * walkSpeed;
        this.leftHindLeg.xRot = Mth.cos(walkPos + PI) * 1.2F * walkSpeed;
        this.rightHindLeg.xRot = Mth.cos(walkPos) * 1.2F * walkSpeed;

        // the coiled tail sways gently
        float sway = Mth.sin(state.ageInTicks * 0.11F) * 0.12F;
        this.tail2.yRot = sway;
        this.tail3.yRot = sway * 1.5F;
        this.tail4.yRot = sway * 1.5F;
        this.tail5.yRot = sway;

        // the eyes look around independently of each other and of the head
        this.leftEye.yRot = turret(state.ageInTicks, 0.3F);
        this.leftEye.xRot = turret(state.ageInTicks, 1.7F) * 0.6F;
        this.rightEye.yRot = turret(state.ageInTicks, 2.9F);
        this.rightEye.xRot = turret(state.ageInTicks, 4.1F) * 0.6F;

        if (state.isBaby) {
            // like the baby animals of the game, the head stays proportionally bigger
            this.head.xScale = 1.5F;
            this.head.yScale = 1.5F;
            this.head.zScale = 1.5F;
        }
    }

    /**
     * An angle between -0.7 and 0.7 that moves to a new random value roughly once a second and reaches it within
     * a few ticks; different seeds give independent eyes.
     */
    private static float turret(float ageInTicks, float seed) {
        float time = ageInTicks / 22.0F + seed * 10.0F;
        int slot = Mth.floor(time);
        float progress = Mth.clamp((time - slot) * 5.0F, 0.0F, 1.0F);
        return Mth.lerp(progress, turretTarget(slot - 1, seed), turretTarget(slot, seed));
    }

    private static float turretTarget(int slot, float seed) {
        return Mth.sin(slot * 12.9898F + seed * 7.233F) * 0.7F;
    }
}
