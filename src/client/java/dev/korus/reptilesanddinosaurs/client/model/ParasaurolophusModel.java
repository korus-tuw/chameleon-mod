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
 * A two-legged plant eater: a torso that leans forward, strong hind legs with big feet, small arms, a tail held out
 * and a head with a duck bill and a long crest that points backwards. The feet are at y = 24; the front is the
 * negative z axis. See {@code tools/dinosaur_skins.py} for the texture regions.
 */
public class ParasaurolophusModel extends EntityModel<DinosaurRenderState> {
    private static final float PI = (float) Math.PI;
    private static final float TORSO_REST = 0.28F;
    private static final float NECK_REST = -0.75F;
    private static final float CREST_REST = -0.55F;
    /** How far the head goes back and the bill opens while it calls. */
    private static final float CALL_HEAD = -0.45F;
    private static final float CALL_JAW = 0.5F;

    private final ModelPart torso;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart crest;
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

    public ParasaurolophusModel(ModelPart root) {
        super(root);
        this.torso = root.getChild("torso");
        this.neck = this.torso.getChild("neck");
        this.head = this.neck.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.crest = this.head.getChild("crest");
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
                CubeListBuilder.create().texOffs(0, 0).addBox(-9.0F, -9.0F, -14.0F, 18.0F, 18.0F, 28.0F),
                PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, TORSO_REST, 0.0F, 0.0F)
        );
        PartDefinition neck = torso.addOrReplaceChild(
                "neck",
                CubeListBuilder.create().texOffs(0, 48).addBox(-5.0F, -5.0F, -9.0F, 10.0F, 10.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -8.0F, -12.0F, NECK_REST, 0.0F, 0.0F)
        );
        PartDefinition head = neck.addOrReplaceChild(
                "head",
                CubeListBuilder.create().texOffs(44, 48).addBox(-4.5F, -4.5F, -10.0F, 9.0F, 9.0F, 12.0F),
                PartPose.offset(0.0F, -1.0F, -8.0F)
        );
        // the duck bill in front of the mouth
        head.addOrReplaceChild(
                "bill",
                CubeListBuilder.create().texOffs(92, 48).addBox(-4.0F, -2.5F, -3.0F, 8.0F, 5.0F, 5.0F),
                PartPose.offset(0.0F, -0.5F, -11.0F)
        );
        // the lower jaw turns on a pivot at the back of the head and drops when it calls
        head.addOrReplaceChild(
                "jaw",
                CubeListBuilder.create().texOffs(124, 48).addBox(-4.0F, 0.0F, -10.0F, 8.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 2.5F, 1.0F)
        );
        head.addOrReplaceChild(
                "crest",
                CubeListBuilder.create().texOffs(168, 48).addBox(-1.5F, -19.0F, -3.0F, 3.0F, 19.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 2.0F, CREST_REST, 0.0F, 0.0F)
        );
        PartDefinition tail1 = torso.addOrReplaceChild(
                "tail1",
                CubeListBuilder.create().texOffs(0, 72).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 8.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, 13.0F, -0.1F, 0.0F, 0.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
                "tail2",
                CubeListBuilder.create().texOffs(48, 72).addBox(-3.5F, -3.0F, 0.0F, 7.0F, 6.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 11.0F, 0.12F, 0.0F, 0.0F)
        );
        PartDefinition tail3 = tail2.addOrReplaceChild(
                "tail3",
                CubeListBuilder.create().texOffs(92, 72).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 11.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 11.0F, 0.15F, 0.0F, 0.0F)
        );
        tail3.addOrReplaceChild(
                "tail4",
                CubeListBuilder.create().texOffs(128, 72).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.2F, 0.0F, 0.0F)
        );
        torso.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create().texOffs(200, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(8.0F, -1.0F, -8.0F, 0.35F, 0.0F, 0.0F)
        );
        torso.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create().mirror().texOffs(200, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(-8.0F, -1.0F, -8.0F, 0.35F, 0.0F, 0.0F)
        );
        for (String side : new String[]{"left", "right"}) {
            boolean left = side.equals("left");
            PartDefinition thigh = root.addOrReplaceChild(
                    side + "_thigh",
                    CubeListBuilder.create().texOffs(96, 0).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 9.0F, 8.0F),
                    PartPose.offset(left ? 7.0F : -7.0F, 8.0F, 5.0F)
            );
            PartDefinition shin = thigh.addOrReplaceChild(
                    side + "_shin",
                    CubeListBuilder.create().texOffs(132, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 7.0F, 6.0F),
                    PartPose.offset(0.0F, 9.0F, 0.0F)
            );
            shin.addOrReplaceChild(
                    side + "_foot",
                    CubeListBuilder.create().texOffs(160, 0).addBox(-3.5F, -3.0F, -7.0F, 7.0F, 3.0F, 10.0F),
                    PartPose.offset(0.0F, 7.0F, 0.0F)
            );
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(DinosaurRenderState state) {
        super.setupAnim(state);
        float pitch = state.xRot * Mth.DEG_TO_RAD;
        float yaw = state.yRot * Mth.DEG_TO_RAD;
        // for the call the head is thrown back, the crest points up and the bill opens
        this.neck.xRot = NECK_REST + CALL_HEAD * state.call + pitch * 0.4F;
        this.neck.yRot = yaw * 0.5F;
        this.head.xRot = pitch * 0.5F;
        this.head.yRot = yaw * 0.3F;
        this.jaw.xRot = CALL_JAW * state.call;
        this.crest.xRot = CREST_REST - 0.15F * state.call;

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
        this.leftArm.xRot = 0.35F + right * 0.25F;
        this.rightArm.xRot = 0.35F + left * 0.25F;

        float sway = Mth.sin(state.ageInTicks * 0.09F) * 0.12F;
        this.tail1.yRot = sway;
        this.tail2.yRot = sway * 1.3F;
        this.tail3.yRot = sway * 1.6F;
        this.tail4.yRot = sway * 1.9F;

        if (state.isBaby) {
            this.head.xScale = this.head.yScale = this.head.zScale = 1.3F;
        }
    }
}
