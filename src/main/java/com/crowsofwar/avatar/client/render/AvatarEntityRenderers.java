package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.client.render.iceprison.RenderIcePrison;
import com.crowsofwar.avatar.registry.AvatarBlockEntities;
import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.registry.AvatarEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Registers EntityRenderers for all 38 EntityTypes and TempBlockEntity's BlockEntityRenderer.
 */
public final class AvatarEntityRenderers {
    private AvatarEntityRenderers() {
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // BlockEntityRenderer
        event.registerBlockEntityRenderer(AvatarBlockEntities.TEMP_BLOCK.get(), RenderTempBlock::new);

        // Projectiles & bending effects (32)
        event.registerEntityRenderer(AvatarEntities.FLOATING_BLOCK.get(), RenderFloatingBlock::new);
        event.registerEntityRenderer(AvatarEntities.WATER_ARC.get(), RenderWaterArc::new);
        event.registerEntityRenderer(AvatarEntities.AIR_GUST.get(), RenderAirGust::new);
        event.registerEntityRenderer(AvatarEntities.RAVINE.get(), RenderNothing::new);
        event.registerEntityRenderer(AvatarEntities.FLAMES.get(), RenderFlames::new);
        event.registerEntityRenderer(AvatarEntities.WAVE.get(), RenderWave::new);
        event.registerEntityRenderer(AvatarEntities.WATER_BUBBLE.get(), RenderWaterBubble::new);
        event.registerEntityRenderer(AvatarEntities.WALL.get(), RenderNothing::new);
        event.registerEntityRenderer(AvatarEntities.WALL_SEGMENT.get(), RenderWallSegment::new);
        event.registerEntityRenderer(AvatarEntities.FIREBALL.get(), RenderFireball::new);
        event.registerEntityRenderer(AvatarEntities.AIRBLADE.get(), RenderAirBlade::new);
        event.registerEntityRenderer(AvatarEntities.AIR_BUBBLE.get(), RenderAirBubble::new);
        event.registerEntityRenderer(AvatarEntities.TORNADO.get(), RenderNothing::new);
        event.registerEntityRenderer(AvatarEntities.AVATAR_ITEM.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(AvatarEntities.ICE_SHIELD.get(), RenderIceShield::new);
        event.registerEntityRenderer(AvatarEntities.ICE_SHARD.get(), RenderIceShard::new);
        event.registerEntityRenderer(AvatarEntities.ICE_PRISON.get(), RenderIcePrison::new);
        event.registerEntityRenderer(AvatarEntities.SAND_PRISON.get(), RenderSandPrison::new);
        event.registerEntityRenderer(AvatarEntities.LIGHTNING_ARC.get(), RenderLightningArc::new);
        event.registerEntityRenderer(AvatarEntities.CLOUDBURST.get(), RenderCloudburst::new);
        event.registerEntityRenderer(AvatarEntities.EARTHSPIKE.get(), RenderEarthspikes::new);
        event.registerEntityRenderer(AvatarEntities.LIGHTNING_SPEAR.get(), RenderLightningSpear::new);
        event.registerEntityRenderer(AvatarEntities.EARTHSPIKE_SPAWNER.get(), RenderEarthspikeSpawner::new);
        event.registerEntityRenderer(AvatarEntities.WATER_CANNON.get(), RenderWaterCannon::new);
        event.registerEntityRenderer(AvatarEntities.SANDSTORM.get(), RenderSandstorm::new);
        event.registerEntityRenderer(AvatarEntities.EXPLOSION_SPAWNER.get(), RenderNothing::new);
        event.registerEntityRenderer(AvatarEntities.LIGHTNING_SPAWNER.get(), RenderLightningSpawner::new);
        event.registerEntityRenderer(AvatarEntities.AVATAR_LIGHTNING.get(), RenderAvatarLightning::new);
        event.registerEntityRenderer(AvatarEntities.ARC.get(), RenderArc::new);
        event.registerEntityRenderer(AvatarEntities.SHOCKWAVE.get(), RenderShockwave::new);
        event.registerEntityRenderer(AvatarEntities.LIGHT_ORB.get(), RenderLightOrb::new);
        event.registerEntityRenderer(AvatarEntities.LIGHT_CYLINDER.get(), RenderLightCylinder::new);
        event.registerEntityRenderer(AvatarEntities.LAVA_DISK.get(), RenderLavaDisk::new);
        event.registerEntityRenderer(AvatarEntities.METAL_CABLE.get(), RenderMetalCable::new);
        event.registerEntityRenderer(AvatarEntities.WATER_WHIP.get(), RenderWaterWhip::new);
        event.registerEntityRenderer(AvatarEntities.VINE_WHIP.get(), RenderVineWhip::new);

        // Mobs (6)
        event.registerEntityRenderer(AvatarEntities.FIREBENDER.get(), ctx -> new RenderHumanBender<>(ctx, "firebender", 1));
        event.registerEntityRenderer(AvatarEntities.AIRBENDER.get(), ctx -> new RenderHumanBender<>(ctx, "airbender", 7));
        event.registerEntityRenderer(AvatarEntities.WATERBENDER.get(), ctx -> new RenderHumanBender<>(ctx, "waterbender", 1));
        event.registerEntityRenderer(AvatarEntities.EARTHBENDER.get(), ctx -> new RenderHumanBender<>(ctx, ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/mob/earthbender.png")));
        event.registerEntityRenderer(AvatarEntities.SKY_BISON.get(), RenderSkyBison::new);
        event.registerEntityRenderer(AvatarEntities.OTTER_PENGUIN.get(), RenderOtterPenguin::new);
        event.registerEntityRenderer(AvatarEntities.OSTRICH_HORSE.get(), RenderOstrichHorse::new);
        event.registerEntityRenderer(AvatarEntities.SPIRIT_BODY.get(), RenderSpiritBody::new);
        event.registerEntityRenderer(AvatarEntities.COMBUSTION_MAN.get(), RenderCombustionMan::new);
        event.registerEntityRenderer(AvatarEntities.AZULA.get(), RenderAzula::new);
        event.registerEntityRenderer(AvatarEntities.HAMA.get(), RenderHama::new);
    }
}
