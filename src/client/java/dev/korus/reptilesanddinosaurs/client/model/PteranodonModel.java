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
 * A pterosaur: a slim body, a short neck, a long beak with a crest that points backwards, two wings of two parts each
 * with a span of five and a half blocks, a short tail with a vane and small legs that hang down. On the ground the
 * wings are folded along the body. The feet are at y = 24; the front is the negative z axis. See
 * {@code tools/dinosaur_skins.py} for the texture regions.
 */
public class PteranodonModel extends EntityModel<DinosaurRenderState> {
    /** How far the wings beat up and down while it flies, and how fast. */
    private static final float FLAP_AMOUNT = 0.5F;
    private static final float FLAP_SPEED = 0.22F;
    /** The angle of the folded wings on the ground, and how far they are swept back in the dive. */
    private static final float FOLDED_YAW = -1.25F;
    private static final float FOLDED_TIP_YAW = -2.1F;
    private static final float DIVE_YAW = -0.85F;
    private static final float WING_REST = 0.12F;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart beak;
    private final ModelPart crest;
    private final ModelPart fish;
    private final ModelPart tail;
    private final ModelPart leftWing;
    private final ModelPart leftWingTip;
    private final ModelPart rightWing;
    private final ModelPart rightWingTip;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public PteranodonModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = this.body.getChild("neck");
        this.head = this.neck.getChild("head");
        this.beak = this.head.getChild("beak");
        this.crest = this.head.getChild("crest");
        this.fish = this.beak.getChild("fish");
        this.tail = this.body.getChild("tail");
        this.leftWing = this.body.getChild("left_wing");
        this.leftWingTip = this.leftWing.getChild("left_wing_tip");
        this.rightWing = this.body.getChild("right_wing");
        this.rightWingTip = this.rightWing.getChild("right_wing_tip");
        this.leftLeg = this.body.getChild("left_leg");
        this.rightLeg = this.body.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -12.0F, 8.0F, 8.0F, 24.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F)
        );
        PartDefinition neck = body.addOrReplaceChild(
                "neck",
                CubeListBuilder.create().texOffs(0, 34).addBox(-3.0F, -3.0F, -10.0F, 6.0F, 6.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, -10.0F, -0.15F, 0.0F, 0.0F)
        );
        PartDefinition head = neck.addOrReplaceChild(
                "head",
                CubeListBuilder.create().texOffs(0, 52).addBox(-3.0F, -3.0F, -9.0F, 6.0F, 5.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, -9.0F)
        );
        // the long beak; the crest points backwards over the neck and slopes down
        PartDefinition beak = head.addOrReplaceChild(
                "beak",
                CubeListBuilder.create().texOffs(34, 52).addBox(-1.5F, -1.5F, -12.0F, 3.0F, 3.0F, 12.0F),
                PartPose.offset(0.0F, 0.5F, -8.0F)
        );
        head.addOrReplaceChild(
                "crest",
                CubeListBuilder.create().texOffs(0, 68).addBox(-1.0F, -4.0F, 0.0F, 2.0F, 4.0F, 14.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 2.0F, 0.35F, 0.0F, 0.0F)
        );
        // the catch hangs from the beak; it is only shown while the pteranodon carries a fish
        beak.addOrReplaceChild(
                "fish",
                CubeListBuilder.create().texOffs(34, 68).addBox(-1.5F, 0.0F, -9.0F, 3.0F, 3.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, -11.0F, 0.0F, 0.0F, 0.0F)
        );
        body.addOrReplaceChild(
                "tail",
                CubeListBuilder.create()
                        .texOffs(58, 104).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 12.0F)
                        .texOffs(0, 120).addBox(-4.0F, -0.5F, 10.0F, 8.0F, 1.0F, 6.0F),    // the vane
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, -0.1F, 0.0F, 0.0F)
        );
        PartDefinition leftWing = body.addOrReplaceChild(
                "left_wing",
                CubeListBuilder.create().texOffs(0, 88).addBox(0.0F, -1.0F, -6.0F, 26.0F, 2.0F, 12.0F),
                PartPose.offset(4.0F, 1.0F, -2.0F)
        );
        leftWing.addOrReplaceChild(
                "left_wing_tip",
                CubeListBuilder.create().texOffs(0, 104).addBox(0.0F, -1.0F, -4.0F, 20.0F, 2.0F, 8.0F),
                PartPose.offset(26.0F, 0.0F, 0.0F)
        );
        PartDefinition rightWing = body.addOrReplaceChild(
                "right_wing",
                CubeListBuilder.create().mirror().texOffs(0, 88).addBox(-26.0F, -1.0F, -6.0F, 26.0F, 2.0F, 12.0F),
                PartPose.offset(-4.0F, 1.0F, -2.0F)
        );
        rightWing.addOrReplaceChild(
                "right_wing_tip",
                CubeListBuilder.create().mirror().texOffs(0, 104).addBox(-20.0F, -1.0F, -4.0F, 20.0F, 2.0F, 8.0F),
                PartPose.offset(-26.0F, 0.0F, 0.0F)
        );
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(60, 88).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(76, 88).addBox(-2.0F, 7.0F, -2.0F, 4.0F, 1.0F, 5.0F);    // the foot
        body.addOrReplaceChild("left_leg", leg, PartPose.offset(2.0F, 2.0F, 7.0F));
        body.addOrReplaceChild("right_leg", leg, PartPose.offset(-2.0F, 2.0F, 7.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(DinosaurRenderState state) {
        super.setupAnim(state);
        // the body follows the view a little; in the dive it leans nose first
        float pitch = state.xRot * Mth.DEG_TO_RAD;
        float yaw = state.yRot * Mth.DEG_TO_RAD;
        this.body.xRot = state.dive * 0.8F;
        this.body.yRot = yaw * 0.2F;
        this.neck.xRot = -0.15F + pitch * 0.3F - state.dive * 0.6F;
        this.neck.yRot = yaw * 0.5F;
        this.head.xRot = pitch * 0.4F;
        this.head.yRot = yaw * 0.3F;
        this.fish.visible = state.carrying;

        // the wings: beating while it flies, swept back in the dive, folded along the body on the ground
        float flight = state.flight;
        float flap = Mth.sin(state.ageInTicks * FLAP_SPEED) * FLAP_AMOUNT * flight * (1.0F - state.dive);
        float folded = 1.0F - flight;
        this.leftWing.zRot = -(WING_REST + flap) * flight + 0.1F * folded;
        this.rightWing.zRot = (WING_REST + flap) * flight - 0.1F * folded;
        this.leftWing.yRot = DIVE_YAW * state.dive + FOLDED_YAW * folded;
        this.rightWing.yRot = -DIVE_YAW * state.dive - FOLDED_YAW * folded;
        this.leftWingTip.yRot = -0.25F * flight * (1.0F - state.dive) - 0.6F * state.dive + FOLDED_TIP_YAW * folded;
        this.rightWingTip.yRot = 0.25F * flight * (1.0F - state.dive) + 0.6F * state.dive - FOLDED_TIP_YAW * folded;
        this.leftWingTip.zRot = -flap * 0.5F;
        this.rightWingTip.zRot = flap * 0.5F;

        // the legs hang down in the air and take small steps on the ground
        float walk = state.walkAnimationPos * 0.6662F;
        float step = Mth.cos(walk) * state.walkAnimationSpeed;
        this.leftLeg.xRot = step * 0.6F * folded;
        this.rightLeg.xRot = -step * 0.6F * folded;

        this.tail.yRot = Mth.sin(state.ageInTicks * 0.08F) * 0.08F + yaw * 0.15F;
    }
}
