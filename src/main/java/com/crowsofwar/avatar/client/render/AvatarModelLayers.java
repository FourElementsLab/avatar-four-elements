package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.render.iceprison.ModelIcePrison1;
import com.crowsofwar.avatar.client.render.iceprison.ModelIcePrison2;
import com.crowsofwar.avatar.client.render.iceprison.ModelIcePrison3;
import com.crowsofwar.avatar.client.render.iceprison.ModelIcePrison4;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorse;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorseChain;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorsePlate;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorseWild;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorseWoven;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class AvatarModelLayers {
    public static final ModelLayerLocation AIR_BLADE = layer("air_blade");
    public static final ModelLayerLocation BISON_ARMOR = layer("bison_armor");
    public static final ModelLayerLocation BISON_SADDLE = layer("bison_saddle");
    public static final ModelLayerLocation EARTHSPIKES = layer("earthspikes");
    public static final ModelLayerLocation FLYING_BISON = layer("flying_bison");
    public static final ModelLayerLocation ICE_SHARD = layer("ice_shard");
    public static final ModelLayerLocation ICE_SHIELD = layer("ice_shield");
    public static final ModelLayerLocation LIGHTNING_SPEAR = layer("lightning_spear");
    public static final ModelLayerLocation LION_TURTLE_SPIRIT = layer("lion_turtle_spirit");
    public static final ModelLayerLocation OTTER_PENGUIN = layer("otter_penguin");
    public static final ModelLayerLocation SAND_PRISON = layer("sand_prison");
    public static final ModelLayerLocation SANDSTORM = layer("sandstorm");
    public static final ModelLayerLocation WAVE = layer("wave");

    public static final ModelLayerLocation ICE_PRISON_1 = layer("ice_prison_1");
    public static final ModelLayerLocation ICE_PRISON_2 = layer("ice_prison_2");
    public static final ModelLayerLocation ICE_PRISON_3 = layer("ice_prison_3");
    public static final ModelLayerLocation ICE_PRISON_4 = layer("ice_prison_4");

    public static final ModelLayerLocation OSTRICH_HORSE = layer("ostrich_horse");
    public static final ModelLayerLocation OSTRICH_HORSE_WILD = layer("ostrich_horse_wild");
    public static final ModelLayerLocation OSTRICH_HORSE_WOVEN = layer("ostrich_horse_woven");
    public static final ModelLayerLocation OSTRICH_HORSE_CHAIN = layer("ostrich_horse_chain");
    public static final ModelLayerLocation OSTRICH_HORSE_PLATE = layer("ostrich_horse_plate");

    private AvatarModelLayers() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, name), "main");
    }

    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(AIR_BLADE, ModelAirBlade::createBodyLayer);
        event.registerLayerDefinition(BISON_ARMOR, ModelFlyingBison::createArmorLayer);
        event.registerLayerDefinition(BISON_SADDLE, ModelBisonSaddle::createBodyLayer);
        event.registerLayerDefinition(EARTHSPIKES, ModelEarthspikes::createBodyLayer);
        event.registerLayerDefinition(FLYING_BISON, ModelFlyingBison::createBodyLayer);
        event.registerLayerDefinition(ICE_SHARD, ModelIceShard::createBodyLayer);
        event.registerLayerDefinition(ICE_SHIELD, ModelIceShield::createBodyLayer);
        event.registerLayerDefinition(LIGHTNING_SPEAR, ModelLightningSpear::createBodyLayer);
        event.registerLayerDefinition(LION_TURTLE_SPIRIT, ModelLionTurtleSpirit::createBodyLayer);
        event.registerLayerDefinition(OTTER_PENGUIN, ModelOtterPenguin::createBodyLayer);
        event.registerLayerDefinition(SAND_PRISON, ModelSandPrison::createBodyLayer);
        event.registerLayerDefinition(SANDSTORM, ModelSandstorm::createBodyLayer);
        event.registerLayerDefinition(WAVE, ModelWave::createBodyLayer);

        event.registerLayerDefinition(ICE_PRISON_1, ModelIcePrison1::createBodyLayer);
        event.registerLayerDefinition(ICE_PRISON_2, ModelIcePrison2::createBodyLayer);
        event.registerLayerDefinition(ICE_PRISON_3, ModelIcePrison3::createBodyLayer);
        event.registerLayerDefinition(ICE_PRISON_4, ModelIcePrison4::createBodyLayer);

        event.registerLayerDefinition(OSTRICH_HORSE, ModelOstrichHorse::createBodyLayer);
        event.registerLayerDefinition(OSTRICH_HORSE_WILD, ModelOstrichHorseWild::createBodyLayer);
        event.registerLayerDefinition(OSTRICH_HORSE_WOVEN, ModelOstrichHorseWoven::createBodyLayer);
        event.registerLayerDefinition(OSTRICH_HORSE_CHAIN, ModelOstrichHorseChain::createBodyLayer);
        event.registerLayerDefinition(OSTRICH_HORSE_PLATE, ModelOstrichHorsePlate::createBodyLayer);
    }
}
