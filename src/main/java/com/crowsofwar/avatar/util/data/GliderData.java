package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.AvatarLog;
import com.crowsofwar.avatar.registry.AvatarAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.LivingEntity;

public class GliderData {
    public static final Codec<GliderData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("isPlayerGliding", false).forGetter(GliderData::isGlidingRaw),
            Codec.BOOL.optionalFieldOf("isGliderDeployed", false).forGetter(GliderData::isGliderDeployed)
    ).apply(instance, GliderData::new));

    private boolean isPlayerGliding;
    private boolean isGliderDeployed;

    public GliderData() {
        this(false, false);
    }

    public GliderData(boolean isPlayerGliding, boolean isGliderDeployed) {
        this.isGliderDeployed = isGliderDeployed;
        this.isPlayerGliding = isGliderDeployed && isPlayerGliding;
    }

    public static GliderData get(LivingEntity entity) {
        return entity.getData(AvatarAttachments.GLIDER_DATA);
    }

    private boolean isGlidingRaw() {
        return this.isPlayerGliding;
    }

    public boolean isPlayerGliding() {
        return this.isGliderDeployed && this.isPlayerGliding;
    }

    public void setPlayerGliding(boolean gliding) {
        if (!this.isGliderDeployed && gliding) {
            AvatarLog.error("Can't set an entity to be gliding without a deployed glider!");
            return;
        }
        this.isPlayerGliding = gliding;
    }

    public boolean isGliderDeployed() {
        return this.isGliderDeployed;
    }

    public void setGliderDeployed(boolean deployed) {
        if (this.isPlayerGliding && deployed) {
            AvatarLog.error("Entity is already gliding, deploying now is not needed.");
        } else {
            this.isGliderDeployed = deployed;
        }
        if (!deployed) {
            this.isPlayerGliding = false;
        }
    }

    public void reset() {
        this.isPlayerGliding = false;
        this.isGliderDeployed = false;
    }

    public GliderData copy() {
        return new GliderData(this.isPlayerGliding, this.isGliderDeployed);
    }
}
