package com.crowsofwar.avatar.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Lightweight procedural 3D Minecraft-style Lion Turtle spirit model (head + monumental reaching paw)
 * rendered during the canonical Energybending unlock cinematic.
 */
public class ModelLionTurtleSpirit extends Model {
    private final ModelPart root;
    private final ModelPart headGroup;
    private final ModelPart jaw;
    private final ModelPart pawGroup;
    private final ModelPart claw1;
    private final ModelPart claw2;
    private final ModelPart claw3;

    public ModelLionTurtleSpirit(ModelPart root) {
        super(RenderType::entityTranslucentEmissive);
        this.root = root;
        this.headGroup = root.getChild("headGroup");
        this.jaw = this.headGroup.getChild("jaw");
        this.pawGroup = root.getChild("pawGroup");
        this.claw1 = this.pawGroup.getChild("claw1");
        this.claw2 = this.pawGroup.getChild("claw2");
        this.claw3 = this.pawGroup.getChild("claw3");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Massive ancient Lion Turtle Head (faces +Z in local model space)
        PartDefinition headGroup = root.addOrReplaceChild("headGroup",
                CubeListBuilder.create()
                        // Upper cranium & snout
                        .texOffs(0, 0).addBox(-8.0F, -10.0F, -8.0F, 16, 11, 16)
                        .texOffs(0, 27).addBox(-6.0F, -5.0F, 8.0F, 12, 6, 5)
                        // Heavy sculpted brow ridge
                        .texOffs(0, 38).addBox(-9.0F, -11.5F, -2.0F, 18, 4, 12)
                        // Majestic swept mane/shell collar slabs behind head
                        .texOffs(0, 54).addBox(-11.0F, -12.0F, -11.0F, 22, 6, 4)
                        // Left & Right ancient horns / crest ridges
                        .texOffs(48, 0).addBox(-9.5F, -15.0F, -7.0F, 3, 6, 5)
                        .texOffs(48, 0).mirror().addBox(6.5F, -15.0F, -7.0F, 3, 6, 5)
                        // Glowing eyes (UV region 48..64, 12..20 painted bright #00E5FF)
                        .texOffs(48, 12).addBox(-6.5F, -7.2F, 7.6F, 4, 2, 1)
                        .texOffs(48, 12).addBox(2.5F, -7.2F, 7.6F, 4, 2, 1),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // Articulated lower jaw & beard tuft
        headGroup.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-6.5F, 0.0F, -5.0F, 13, 4, 15)
                        .texOffs(48, 16).addBox(-3.5F, 4.0F, 5.0F, 7, 4, 4),
                PartPose.offset(0.0F, 1.0F, 1.0F));

        // Monumental outstretched Lion Turtle Paw & 3 sculpted claws (reaches forward along +Z toward player)
        PartDefinition pawGroup = root.addOrReplaceChild("pawGroup",
                CubeListBuilder.create()
                        // Forearm
                        .texOffs(0, 0).addBox(-4.5F, -4.5F, -10.0F, 9, 9, 14)
                        // Broad ancient palm
                        .texOffs(0, 27).addBox(-5.5F, -4.0F, 4.0F, 11, 7, 9),
                PartPose.offset(7.5F, 9.5F, 6.0F));

        // 3 sculpted curved claws (UV 48..64, 26..38 has bright gold #FFD54F glowing tips)
        pawGroup.addOrReplaceChild("claw1",
                CubeListBuilder.create().texOffs(48, 26).addBox(-1.5F, -1.5F, 0.0F, 3, 3, 7),
                PartPose.offsetAndRotation(-3.6F, -0.5F, 12.5F, 0.14F, -0.10F, 0.0F));
        pawGroup.addOrReplaceChild("claw2",
                CubeListBuilder.create().texOffs(48, 26).addBox(-1.5F, -1.5F, 0.0F, 3, 3, 8),
                PartPose.offsetAndRotation(0.0F, -0.8F, 13.0F, 0.12F, 0.0F, 0.0F));
        pawGroup.addOrReplaceChild("claw3",
                CubeListBuilder.create().texOffs(48, 26).addBox(-1.5F, -1.5F, 0.0F, 3, 3, 7),
                PartPose.offsetAndRotation(3.6F, -0.5F, 12.5F, 0.14F, 0.10F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Animates serene breathing on the head/jaw and extends the monumental paw forward during Phase 2.
     */
    public void animate(float reach, float tSec) {
        float breath = Mth.sin(tSec * 1.8F);
        this.headGroup.y = breath * 0.6F;
        this.headGroup.xRot = 0.08F + breath * 0.03F;
        this.jaw.xRot = 0.06F + Math.max(0.0F, breath) * 0.06F + reach * 0.05F;

        // Paw glides smoothly forward (+Z) and slightly inward (-X) toward the player's forehead/chest
        this.pawGroup.x = Mth.lerp(reach, 8.5F, 1.5F);
        this.pawGroup.y = Mth.lerp(reach, 11.5F, 6.5F) + breath * 0.35F;
        this.pawGroup.z = Mth.lerp(reach, 4.0F, 18.0F);
        this.pawGroup.xRot = Mth.lerp(reach, 0.25F, -0.04F);

        float curl = Mth.lerp(reach, 0.22F, 0.04F);
        this.claw1.xRot = curl;
        this.claw2.xRot = curl * 0.85F;
        this.claw3.xRot = curl;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
