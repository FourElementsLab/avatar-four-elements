package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityVineWhip;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Renders EntityVineWhip as a solid 3D braided emerald double-helix vine connecting
 * the bender's hand to the moving/latched tip, with a leafy vine knot at the tip.
 */
public class RenderVineWhip extends EntityRenderer<EntityVineWhip> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/vine_whip.png");

    public RenderVineWhip(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityVineWhip entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        LivingEntity owner = entity.getOwner();
        if (owner == null) {
            return;
        }

        Vec3 tipWorld = entity.getPosition(partialTick);
        Vec3 handWorld = RenderWaterWhip.getHandWorldPosition(owner, partialTick);
        Vec3 relToHand = handWorld.subtract(tipWorld);
        double len = relToHand.length();
        if (len < 0.05) {
            return;
        }

        Vec3 dir = relToHand.normalize();
        Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 1.0E-4) {
            side = new Vec3(1.0, 0.0, 0.0);
        } else {
            side = side.normalize();
        }
        Vec3 up = side.cross(dir).normalize();

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int segments = Math.max(8, Math.min(20, (int) (len * 2.0)));
        boolean taut = entity.getVineState() == EntityVineWhip.STATE_GRABBING_ENTITY
                || entity.getVineState() == EntityVineWhip.STATE_GRABBING_BLOCK;
        double waveAmp = taut ? 0.06 : 0.16;
        float time = entity.tickCount + partialTick;

        poseStack.pushPose();

        // Vine tip knot / thorny clasp
        RenderUtils.drawTexturedCube(poseStack, consumer, taut ? 0.28F : 0.20F, packedLight, 0xFF38B848);

        // Two intertwined 3D vine strands from tip (0,0,0) to hand (relToHand)
        Vec3 prevA = Vec3.ZERO;
        Vec3 prevB = Vec3.ZERO;
        for (int i = 1; i <= segments; i++) {
            double t = (double) i / segments;
            double env = Math.sin(t * Math.PI);
            double ang = t * Math.PI * 5.0 - time * 0.45;
            Vec3 base = relToHand.scale(t);
            Vec3 offA = side.scale(Math.cos(ang) * waveAmp * env).add(up.scale(Math.sin(ang) * waveAmp * env));
            Vec3 offB = offA.scale(-1.0);
            Vec3 curA = base.add(offA);
            Vec3 curB = base.add(offB);

            RenderUtils.drawRibbonSegment(
                    poseStack, consumer,
                    new Vector3f((float) prevA.x, (float) prevA.y, (float) prevA.z),
                    new Vector3f((float) curA.x, (float) curA.y, (float) curA.z),
                    0.095F, packedLight, 0xFF42C44E
            );
            RenderUtils.drawRibbonSegment(
                    poseStack, consumer,
                    new Vector3f((float) prevB.x, (float) prevB.y, (float) prevB.z),
                    new Vector3f((float) curB.x, (float) curB.y, (float) curB.z),
                    0.075F, packedLight, 0xFF1F7A2B
            );

            prevA = curA;
            prevB = curB;
        }

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityVineWhip entity) {
        return TEXTURE;
    }
}
