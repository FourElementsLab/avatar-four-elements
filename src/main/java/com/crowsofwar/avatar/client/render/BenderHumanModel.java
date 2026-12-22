package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.mob.EntityAirbender;
import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.crowsofwar.avatar.entity.mob.EntityCombustionMan;
import com.crowsofwar.avatar.entity.mob.EntityEarthbender;
import com.crowsofwar.avatar.entity.mob.EntityFirebender;
import com.crowsofwar.avatar.entity.mob.EntityHama;
import com.crowsofwar.avatar.entity.mob.EntityWaterbender;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Custom animated PlayerModel for all humanoid Avatar characters (Azula, Hama, Combustion Man,
 * and Fire/Water/Earth/Air bender NPCs) with distinct element-specific martial arts stances and
 * casting animations.
 */
public class BenderHumanModel<T extends LivingEntity> extends PlayerModel<T> {
    public BenderHumanModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        boolean aggressive = (entity instanceof Mob mob && mob.isAggressive()) || entity.swinging;
        float swing = this.attackTime > 0.0F ? Mth.sin(this.attackTime * (float) Math.PI) : 0.0F;
        float breath = Mth.sin(ageInTicks * 0.10F);

        if (entity instanceof EntityAzula) {
            // Azula: poised royal Fire Nation lightning-pointing & rapid martial strike stance
            float combat = aggressive ? 1.0F : 0.35F;
            this.rightArm.xRot = Mth.lerp(combat, this.rightArm.xRot, -1.35F - swing * 0.65F + breath * 0.06F);
            this.rightArm.yRot = -0.18F + swing * 0.35F;
            this.rightArm.zRot = 0.08F;

            this.leftArm.xRot = Mth.lerp(combat, this.leftArm.xRot, -0.75F + swing * 0.55F - breath * 0.06F);
            this.leftArm.yRot = 0.32F - swing * 0.25F;
            this.leftArm.zRot = -0.22F;

            this.body.yRot = (aggressive ? 0.16F : 0.05F) - swing * 0.38F;
        } else if (entity instanceof EntityHama) {
            // Hama: eerie bloodbending puppet-master raised claw hands swaying rhythmically
            float sway = Mth.sin(ageInTicks * 0.18F);
            float sway2 = Mth.cos(ageInTicks * 0.15F);
            float combat = aggressive ? 1.0F : 0.45F;

            this.rightArm.xRot = Mth.lerp(combat, this.rightArm.xRot, -1.45F + sway * 0.22F - swing * 0.35F);
            this.rightArm.yRot = -0.20F + sway2 * 0.18F;
            this.rightArm.zRot = 0.16F + sway * 0.12F;

            this.leftArm.xRot = Mth.lerp(combat, this.leftArm.xRot, -1.45F - sway * 0.22F - swing * 0.35F);
            this.leftArm.yRot = 0.20F - sway2 * 0.18F;
            this.leftArm.zRot = -0.16F - sway * 0.12F;

            this.head.zRot = sway * 0.08F;
        } else if (entity instanceof EntityCombustionMan) {
            // Combustion Man: heavy stoic stance, braced broad shoulders, focused forehead aim + recoil
            float combat = aggressive ? 1.0F : 0.40F;
            this.rightArm.xRot = Mth.lerp(combat, this.rightArm.xRot, -0.55F + swing * 0.30F);
            this.rightArm.zRot = 0.28F + breath * 0.04F;
            this.leftArm.xRot = Mth.lerp(combat, this.leftArm.xRot, -0.55F + swing * 0.30F);
            this.leftArm.zRot = -0.28F - breath * 0.04F;

            // Focused forward head aim, slight recoil backward on blast
            this.head.xRot += (aggressive ? 0.12F : 0.04F) - swing * 0.28F;
            this.body.xRot = (aggressive ? 0.08F : 0.02F) - swing * 0.14F;
        } else if (entity instanceof EntityFirebender) {
            // Firebender: sharp Northern Shaolin alternating fire punches
            if (aggressive) {
                this.rightArm.xRot = -1.25F - swing * 0.70F;
                this.rightArm.yRot = -0.12F + swing * 0.28F;
                this.leftArm.xRot = -0.70F + swing * 0.45F;
                this.leftArm.yRot = 0.24F;
                this.body.yRot = 0.14F - swing * 0.32F;
            } else {
                this.rightArm.xRot += breath * 0.05F;
                this.leftArm.xRot -= breath * 0.05F;
            }
        } else if (entity instanceof EntityWaterbender) {
            // Waterbender: fluid Tai Chi circular dual-arm wave arcs
            float wave = Mth.sin(ageInTicks * 0.16F);
            float waveCos = Mth.cos(ageInTicks * 0.16F);
            float w = aggressive ? 1.0F : 0.30F;
            this.rightArm.xRot = Mth.lerp(w, this.rightArm.xRot, -1.05F + wave * 0.28F - swing * 0.45F);
            this.rightArm.yRot = -0.15F + waveCos * 0.22F;
            this.rightArm.zRot = 0.14F + wave * 0.10F;

            this.leftArm.xRot = Mth.lerp(w, this.leftArm.xRot, -0.95F - wave * 0.28F - swing * 0.30F);
            this.leftArm.yRot = 0.15F - waveCos * 0.22F;
            this.leftArm.zRot = -0.14F - wave * 0.10F;
        } else if (entity instanceof EntityEarthbender) {
            // Earthbender: grounded Hung Gar low guard fists + heavy upward heave on attack
            float w = aggressive ? 1.0F : 0.30F;
            this.rightArm.xRot = Mth.lerp(w, this.rightArm.xRot, -0.85F - swing * 0.85F);
            this.rightArm.zRot = 0.22F;
            this.leftArm.xRot = Mth.lerp(w, this.leftArm.xRot, -0.85F - swing * 0.85F);
            this.leftArm.zRot = -0.22F;
            this.body.xRot = aggressive ? 0.06F - swing * 0.12F : 0.0F;
        } else if (entity instanceof EntityAirbender) {
            // Airbender: light Baguazhang palm-sweeps & nimble body flow
            float breeze = Mth.sin(ageInTicks * 0.20F);
            float w = aggressive ? 1.0F : 0.32F;
            this.rightArm.xRot = Mth.lerp(w, this.rightArm.xRot, -1.10F + breeze * 0.20F - swing * 0.55F);
            this.rightArm.zRot = 0.25F + breeze * 0.14F;
            this.leftArm.xRot = Mth.lerp(w, this.leftArm.xRot, -0.65F - breeze * 0.20F + swing * 0.35F);
            this.leftArm.zRot = -0.25F - breeze * 0.14F;
            this.body.yRot = breeze * 0.10F * w - swing * 0.30F;
        }

        // Keep second-layer overlays (sleeves, jacket, hat) tightly synced to animated limbs
        this.rightSleeve.copyFrom(this.rightArm);
        this.leftSleeve.copyFrom(this.leftArm);
        this.jacket.copyFrom(this.body);
        this.hat.copyFrom(this.head);
    }
}
