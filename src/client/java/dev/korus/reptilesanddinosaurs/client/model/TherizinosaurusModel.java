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
 * The tallest of the two-legged plant eaters: a torso that leans forward on strong legs, a long neck that rises
 * steeply, a small head with a beak, a tail that hangs down, and two arms with three very long claws each. The feet
 * are at y = 24; the front is the negative z axis. See {@code tools/dinosaur_skins.py} for the texture regions.
 */
public class TherizinosaurusModel extends EntityModel<DinosaurRenderState> {
    private static final float PI = (float) Math.PI;
    private static final float TORSO_REST = 0.3F;
    private static final float NECK_REST = -0.95F;
    /** The arms hang down in front of the chest; while it shears they rise and spread. */
    private static final float ARM_REST = 1.3F;

    private final ModelPart torso;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart tail4;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftThigh;
    private final ModelPart leftShin;
    private final ModelPart leftFoot;
    private final ModelPart rightThigh;
    private final ModelPart rightShin;
    private final ModelPart rightFoot;

    public TherizinosaurusModel(ModelPart root) {
        super(root);
        this.torso = root.getChild("torso");
        this.neck = this.torso.getChild("neck");
        this.head = this.neck.getChild("head");
        this.tail1 = this.torso.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.leftArm = this.torso.getChild("left_arm");
        this.rightArm = this.torso.getChild("right_arm");
        this.leftThigh = root.getChild("left_thigh");
        this.leftShin = this.leftThigh.getChild("left_shin");
        this.leftFoot = this.leftShin.getChild("left_foot");
        this.rightThigh = root.getChild("right_thigh");
        this.rightShin = this.rightThigh.getChild("right_shin");
        this.rightFoot = this.rightShin.getChild("right_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // the legs hang from the root, so that the leaning torso does not tilt them
        PartDefinition torso = root.addOrReplaceChild(
                "torso",
                CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, -11.0F, -15.0F, 24.0F, 22.0F, 30.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, TORSO_REST, 0.0F, 0.0F)
        );
        PartDefinition neck = torso.addOrReplaceChild(
                "neck",
                CubeListBuilder.create().texOffs(0, 82).addBox(-6.0F, -6.0F, -14.0F, 12.0F, 12.0F, 14.0F),
                PartPose.offsetAndRotation(0.0F, -9.0F, -12.0F, NECK_REST, 0.0F, 0.0F)
        );
        PartDefinition head = neck.addOrReplaceChild(
                "head",
                CubeListBuilder.create().texOffs(56, 82).addBox(-5.0F, -5.0F, -12.0F, 10.0F, 10.0F, 12.0F),
                PartPose.offset(0.0F, 0.0F, -12.0F)
        );
        // the beak in front of the mouth
        head.addOrReplaceChild(
                "beak",
                CubeListBuilder.create().texOffs(104, 82).addBox(-4.0F, -2.0F, -5.0F, 8.0F, 4.0F, 5.0F),
                PartPose.offset(0.0F, 1.0F, -12.0F)
        );
        PartDefinition tail1 = torso.addOrReplaceChild(
                "tail1",
                CubeListBuilder.create().texOffs(0, 138).addBox(-5.0F, -5.0F, 0.0F, 10.0F, 10.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 15.0F, -0.25F, 0.0F, 0.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
                "tail2",
                CubeListBuilder.create().texOffs(52, 138).addBox(-3.5F, -3.5F, 0.0F, 7.0F, 7.0F, 11.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 11.0F, -0.15F, 0.0F, 0.0F)
        );
        PartDefinition tail3 = tail2.addOrReplaceChild(
                "tail3",
                CubeListBuilder.create().texOffs(96, 138).addBox(-2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, -0.15F, 0.0F, 0.0F)
        );
        tail3.addOrReplaceChild(
                "tail4",
                CubeListBuilder.create().texOffs(134, 138).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, -0.15F, 0.0F, 0.0F)
        );
        // the arms: a thick upper arm that hangs down, a forearm, and three claws as long as the forearm
        for (String side : new String[]{"left", "right"}) {
            boolean left = side.equals("left");
            PartDefinition arm = torso.addOrReplaceChild(
                    side + "_arm",
                    CubeListBuilder.create().texOffs(0, 112).addBox(-2.5F, -2.5F, -14.0F, 5.0F, 5.0F, 14.0F),
                    PartPose.offsetAndRotation(left ? 12.0F : -12.0F, -6.0F, -11.0F, ARM_REST, 0.0F, 0.0F)
            );
            PartDefinition forearm = arm.addOrReplaceChild(
                    side + "_forearm",
                    CubeListBuilder.create().texOffs(44, 112).addBox(-2.0F, -2.0F, -12.0F, 4.0F, 4.0F, 12.0F),
                    PartPose.offset(0.0F, 0.0F, -13.0F)
            );
            for (int i = 0; i < 3; i++) {
                forearm.addOrReplaceChild(
                        side + "_claw" + i,
                        CubeListBuilder.create().texOffs(84, 112).addBox(-0.5F, -0.5F, -10.0F, 1.0F, 1.0F, 10.0F),
                        PartPose.offsetAndRotation(i - 1, 0.0F, -11.0F, 0.0F, (i - 1) * 0.18F, 0.0F)
                );
            }
        }
        for (String side : new String[]{"left", "right"}) {
            boolean left = side.equals("left");
            PartDefinition thigh = root.addOrReplaceChild(
                    side + "_thigh",
                    CubeListBuilder.create().texOffs(0, 56).addBox(-4.5F, 0.0F, -5.0F, 9.0F, 12.0F, 10.0F),
                    PartPose.offset(left ? 8.0F : -8.0F, -3.0F, 4.0F)
            );
            PartDefinition shin = thigh.addOrReplaceChild(
                    side + "_shin",
                    CubeListBuilder.create().texOffs(44, 56).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 12.0F, 7.0F),
                    PartPose.offset(0.0F, 12.0F, 0.0F)
            );
            shin.addOrReplaceChild(
                    side + "_foot",
                    CubeListBuilder.create().texOffs(80, 56).addBox(-4.0F, 0.0F, -8.0F, 8.0F, 3.0F, 12.0F),
                    PartPose.offset(0.0F, 12.0F, 0.0F)
            );
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(DinosaurRenderState state) {
        super.setupAnim(state);
        float pitch = state.xRot * Mth.DEG_TO_RAD;
        float yaw = state.yRot * Mth.DEG_TO_RAD;
        this.neck.xRot = NECK_REST + pitch * 0.4F;
        this.neck.yRot = yaw * 0.5F;
        this.head.xRot = pitch * 0.5F;
        this.head.yRot = yaw * 0.3F;

        float walkPos = state.walkAnimationPos * 0.6662F;
        float walkSpeed = state.walkAnimationSpeed;
        float left = Mth.cos(walkPos) * walkSpeed;
        float right = Mth.cos(walkPos + PI) * walkSpeed;
        this.leftThigh.xRot = -left * 0.8F;
        this.leftShin.xRot = left * 1.0F;
        this.leftFoot.xRot = -left * 0.4F;
        this.rightThigh.xRot = -right * 0.8F;
        this.rightShin.xRot = right * 1.0F;
        this.rightFoot.xRot = -right * 0.4F;

        // the arms swing a little with the steps; for the shear they rise and spread with the claws
        this.leftArm.xRot = ARM_REST + right * 0.2F - state.shear * 0.6F;
        this.rightArm.xRot = ARM_REST + left * 0.2F - state.shear * 0.6F;
        this.leftArm.zRot = -state.shear * 0.9F;
        this.rightArm.zRot = state.shear * 0.9F;

        float sway = Mth.sin(state.ageInTicks * 0.09F) * 0.1F;
        this.tail1.yRot = sway;
        this.tail2.yRot = sway * 1.3F;
        this.tail3.yRot = sway * 1.6F;
        this.tail4.yRot = sway * 1.9F;
    }
}
