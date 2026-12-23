package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntitySpiritBody;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders EntitySpiritBody:
 * - For Astral Projection: the owning player's skin, armor, and held items in a seated meditation pose.
 * - For Spirit Realm cutscenes: full adult player-sized (1.875-block) Past Avatar figures with pure white
 *   2x1 Avatar State eyes and iconic 3D headpieces (Roku's Fire Nation crown & beard, Kyoshi's golden fan
 *   headdress, Kuruk's pelt hood, Yangchen's flowing hair & beads, Szeto's advisor crown, Korra's beads, Wan's topknot).
 */
public class RenderSpiritBody extends HumanoidMobRenderer<EntitySpiritBody, PlayerModel<EntitySpiritBody>> {
    private static final float PAST_AVATAR_SCALE = 1.0F;
    private static final ResourceLocation ACCESSORIES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_accessories.png");
    private static final ResourceLocation[] PAST_AVATAR_TEXTURES = new ResourceLocation[] {
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_aang.png"),
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_korra.png"),
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_kyoshi.png"),
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_roku.png"),
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_kuruk.png"),
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_yangchen.png"),
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_szeto.png"),
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spirit/avatar_wan.png")
    };

    private final ModelPart[] avatarAccessories;

    private static final class SpiritBodyModel extends PlayerModel<EntitySpiritBody> {
        SpiritBodyModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(EntitySpiritBody entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            if (!entity.isCutsceneGhost()) {
                float breath = Mth.sin(ageInTicks * 0.08F) * 0.03F;
                this.head.xRot = 0.08F + breath * 0.5F;
                this.head.yRot = 0.0F;
                this.body.xRot = 0.04F;
                this.body.yRot = 0.0F;
                // Seated lotus legs (folded horizontally so they rest flush on the ground, never sinking)
                this.leftLeg.xRot = -1.48F;
                this.leftLeg.yRot = -0.45F;
                this.leftLeg.zRot = 0.14F;
                this.rightLeg.xRot = -1.48F;
                this.rightLeg.yRot = 0.45F;
                this.rightLeg.zRot = -0.14F;
                // Calm meditation hands resting on knees
                this.leftArm.xRot = -0.78F + breath;
                this.leftArm.yRot = 0.48F;
                this.leftArm.zRot = -0.18F;
                this.rightArm.xRot = -0.78F + breath;
                this.rightArm.yRot = -0.48F;
                this.rightArm.zRot = 0.18F;
                // Sync outer skin layers so sleeves/pants/jacket/hat match the lotus pose
                this.hat.copyFrom(this.head);
                this.jacket.copyFrom(this.body);
                this.leftSleeve.copyFrom(this.leftArm);
                this.rightSleeve.copyFrom(this.rightArm);
                this.leftPants.copyFrom(this.leftLeg);
                this.rightPants.copyFrom(this.rightLeg);
            }
        }
    }

    public RenderSpiritBody(EntityRendererProvider.Context context) {
        super(context, new SpiritBodyModel(context.bakeLayer(ModelLayers.PLAYER)), 0.45F);
        this.addLayer(new HumanoidArmorLayer<>(
                this,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()
        ));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        this.avatarAccessories = buildAvatarAccessories();
    }

    private static ModelPart[] buildAvatarAccessories() {
        ModelPart[] parts = new ModelPart[8];
        // 0: Aang — clean monk head (glowing white arrow is on the skin)
        parts[0] = null;

        // 1: Korra — Water Tribe side hair loops with turquoise beads + back ponytail
        {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("left_tail", CubeListBuilder.create().texOffs(32, 0).addBox(3.5F, -2.5F, -3.5F, 1.5F, 5.5F, 1.5F), PartPose.ZERO);
            root.addOrReplaceChild("right_tail", CubeListBuilder.create().texOffs(32, 0).addBox(-5.0F, -2.5F, -3.5F, 1.5F, 5.5F, 1.5F), PartPose.ZERO);
            root.addOrReplaceChild("left_bead", CubeListBuilder.create().texOffs(32, 16).addBox(3.3F, 1.5F, -3.7F, 1.9F, 1.6F, 1.9F), PartPose.ZERO);
            root.addOrReplaceChild("right_bead", CubeListBuilder.create().texOffs(32, 16).addBox(-5.2F, 1.5F, -3.7F, 1.9F, 1.6F, 1.9F), PartPose.ZERO);
            root.addOrReplaceChild("back_pony", CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, -4.0F, 3.8F, 3.0F, 6.0F, 2.0F), PartPose.ZERO);
            root.addOrReplaceChild("back_bead", CubeListBuilder.create().texOffs(32, 16).addBox(-1.8F, -4.2F, 3.6F, 3.6F, 1.6F, 2.4F), PartPose.ZERO);
            parts[1] = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }

        // 2: Kyoshi — iconic wide golden fan headdress crest + dark band
        {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("headband", CubeListBuilder.create().texOffs(32, 0).addBox(-4.3F, -8.3F, -4.3F, 8.6F, 1.8F, 8.6F), PartPose.ZERO);
            root.addOrReplaceChild("fan_base", CubeListBuilder.create().texOffs(48, 16).addBox(-4.5F, -9.8F, -4.2F, 9.0F, 2.0F, 1.4F), PartPose.ZERO);
            root.addOrReplaceChild("fan_gold_mid", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -12.6F, -4.0F, 12.0F, 3.2F, 1.0F), PartPose.ZERO);
            root.addOrReplaceChild("fan_gold_top", CubeListBuilder.create().texOffs(0, 0).addBox(-4.2F, -13.8F, -4.0F, 8.4F, 1.4F, 1.0F), PartPose.ZERO);
            root.addOrReplaceChild("fan_emblem", CubeListBuilder.create().texOffs(0, 0).addBox(-1.2F, -9.2F, -4.6F, 2.4F, 2.4F, 1.0F), PartPose.ZERO);
            parts[2] = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }

        // 3: Roku — iconic Fire Nation twin-pronged gold crown + hairpin + flowing white beard
        {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            // White hair topknot bun
            root.addOrReplaceChild("topknot", CubeListBuilder.create().texOffs(48, 0).addBox(-2.0F, -10.5F, -1.5F, 4.0F, 2.6F, 3.6F), PartPose.ZERO);
            // Crown gold base collar around topknot
            root.addOrReplaceChild("crown_base", CubeListBuilder.create().texOffs(0, 0).addBox(-2.3F, -10.0F, -1.8F, 4.6F, 1.8F, 4.2F), PartPose.ZERO);
            // Horizontal golden hairpin sticking out both sides (classic silhouette)
            root.addOrReplaceChild("hairpin", CubeListBuilder.create().texOffs(0, 0).addBox(-5.2F, -9.8F, -0.3F, 10.4F, 0.8F, 0.8F), PartPose.ZERO);
            // Twin tall slender golden prongs rising high above crown
            root.addOrReplaceChild("prong_l", CubeListBuilder.create().texOffs(0, 0).addBox(-1.9F, -15.5F, -0.5F, 1.1F, 5.8F, 1.1F), PartPose.rotation(0.0F, 0.0F, -0.10F));
            root.addOrReplaceChild("prong_r", CubeListBuilder.create().texOffs(0, 0).addBox(0.8F, -15.5F, -0.5F, 1.1F, 5.8F, 1.1F), PartPose.rotation(0.0F, 0.0F, 0.10F));
            // 3D flowing white beard under chin + side hair locks
            root.addOrReplaceChild("beard_main", CubeListBuilder.create().texOffs(48, 0).addBox(-2.8F, -0.2F, -4.3F, 5.6F, 4.2F, 1.4F), PartPose.ZERO);
            root.addOrReplaceChild("beard_tip", CubeListBuilder.create().texOffs(48, 0).addBox(-1.6F, 3.8F, -4.1F, 3.2F, 2.2F, 1.2F), PartPose.ZERO);
            parts[3] = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }

        // 4: Kuruk — polar-bear/wolf pelt hood framing head + twin 3D fur ears
        {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("pelt_top", CubeListBuilder.create().texOffs(0, 16).addBox(-4.6F, -9.2F, -4.5F, 9.2F, 2.0F, 9.2F), PartPose.ZERO);
            root.addOrReplaceChild("pelt_back", CubeListBuilder.create().texOffs(0, 16).addBox(-4.6F, -7.5F, 3.5F, 9.2F, 8.2F, 1.4F), PartPose.ZERO);
            root.addOrReplaceChild("pelt_left", CubeListBuilder.create().texOffs(0, 16).addBox(3.7F, -7.5F, -3.5F, 1.2F, 7.6F, 7.2F), PartPose.ZERO);
            root.addOrReplaceChild("pelt_right", CubeListBuilder.create().texOffs(0, 16).addBox(-4.9F, -7.5F, -3.5F, 1.2F, 7.6F, 7.2F), PartPose.ZERO);
            root.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(0, 16).addBox(-4.2F, -11.4F, -2.5F, 2.2F, 2.4F, 2.0F), PartPose.ZERO);
            root.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(0, 16).addBox(2.0F, -11.4F, -2.5F, 2.2F, 2.4F, 2.0F), PartPose.ZERO);
            parts[4] = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }

        // 5: Yangchen — beaded Air Nomad headband + long flowing chestnut hair down the back
        {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("bead_band", CubeListBuilder.create().texOffs(0, 0).addBox(-4.2F, -7.6F, -4.2F, 8.4F, 1.0F, 8.4F), PartPose.ZERO);
            root.addOrReplaceChild("hair_back", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, -6.5F, 3.7F, 8.0F, 11.5F, 1.5F), PartPose.ZERO);
            parts[5] = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }

        // 6: Szeto — Fire Nation Grand Advisor tall tiered crimson & gold crown
        {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("hat_base", CubeListBuilder.create().texOffs(16, 0).addBox(-3.2F, -10.4F, -3.0F, 6.4F, 2.6F, 6.0F), PartPose.ZERO);
            root.addOrReplaceChild("hat_tier", CubeListBuilder.create().texOffs(16, 0).addBox(-2.2F, -13.2F, -2.0F, 4.4F, 3.0F, 4.0F), PartPose.ZERO);
            root.addOrReplaceChild("hat_gold_band", CubeListBuilder.create().texOffs(0, 0).addBox(-3.4F, -9.2F, -3.2F, 6.8F, 1.0F, 6.4F), PartPose.ZERO);
            root.addOrReplaceChild("hat_crest", CubeListBuilder.create().texOffs(0, 0).addBox(-0.8F, -14.8F, -0.8F, 1.6F, 1.8F, 1.6F), PartPose.ZERO);
            parts[6] = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }

        // 7: Wan — iconic messy dark hair topknot bun
        {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("bun", CubeListBuilder.create().texOffs(32, 0).addBox(-2.0F, -10.8F, -1.5F, 4.0F, 3.0F, 3.5F), PartPose.ZERO);
            root.addOrReplaceChild("tie", CubeListBuilder.create().texOffs(16, 0).addBox(-2.2F, -8.8F, -1.7F, 4.4F, 1.0F, 3.9F), PartPose.ZERO);
            parts[7] = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }
        return parts;
    }

    @Override
    public void render(EntitySpiritBody entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (entity.isCutsceneGhost()) {
            renderPastAvatarFigure(entity, partialTicks, poseStack, buffer);
            return;
        }

        poseStack.pushPose();
        // Legs are folded horizontally in SpiritBodyModel.setupAnim; -0.42 places seated hips right on top of the ground
        float bob = Mth.sin((entity.tickCount + partialTicks) * 0.08F) * 0.025F;
        poseStack.translate(0.0, -0.42 + bob, 0.0);
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    private void renderPastAvatarFigure(EntitySpiritBody entity, float partialTicks, PoseStack poseStack,
                                        MultiBufferSource buffer) {
        float cutsceneAlpha = entity.getCutsceneAlpha();
        if (cutsceneAlpha <= 0.02F) {
            return;
        }
        poseStack.pushPose();
        // Exact adult player transform (1.875 blocks tall, feet flush on ground)
        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        float s = 0.9375F * PAST_AVATAR_SCALE;
        poseStack.scale(-s, -s, s);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        PlayerModel<EntitySpiritBody> model = this.getModel();
        model.young = false;
        model.riding = false;
        model.crouching = false;
        model.attackTime = 0.0F;
        model.setAllVisible(true);
        model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTicks, 0.0F, 0.0F);

        ResourceLocation tex = getTextureLocation(entity);
        boolean solid = cutsceneAlpha >= 0.99F;
        int colorArgb = solid ? 0xFFFFFFFF : ((Mth.clamp((int) (cutsceneAlpha * 255.0F), 0, 255) << 24) | 0xFFFFFF);

        VertexConsumer vc = buffer.getBuffer(solid ? RenderType.entityCutoutNoCull(tex) : RenderType.entityTranslucent(tex));
        model.renderToBuffer(poseStack, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colorArgb);

        // Render iconic 3D crown / headdress / beard attached to the head
        int idx = Math.floorMod(entity.getCutsceneAvatarIndex(), this.avatarAccessories.length);
        ModelPart accessory = this.avatarAccessories[idx];
        if (accessory != null) {
            poseStack.pushPose();
            model.head.translateAndRotate(poseStack);
            VertexConsumer accVc = buffer.getBuffer(
                    solid ? RenderType.entityCutoutNoCull(ACCESSORIES_TEXTURE) : RenderType.entityTranslucent(ACCESSORIES_TEXTURE));
            accessory.render(poseStack, accVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colorArgb);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(EntitySpiritBody entity) {
        if (entity.isCutsceneGhost()) {
            int idx = Math.floorMod(entity.getCutsceneAvatarIndex(), PAST_AVATAR_TEXTURES.length);
            return PAST_AVATAR_TEXTURES[idx];
        }
        UUID ownerId = entity.getOwnerUUID();
        if (ownerId != null) {
            ClientPacketListener conn = Minecraft.getInstance().getConnection();
            if (conn != null) {
                PlayerInfo info = conn.getPlayerInfo(ownerId);
                if (info != null) {
                    return info.getSkin().texture();
                }
            }
            return DefaultPlayerSkin.get(ownerId).texture();
        }
        return DefaultPlayerSkin.getDefaultTexture();
    }
}
