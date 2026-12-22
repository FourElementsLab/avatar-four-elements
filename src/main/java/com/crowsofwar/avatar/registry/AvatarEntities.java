package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.AvatarEntityItem;
import com.crowsofwar.avatar.entity.EntityAirBubble;
import com.crowsofwar.avatar.entity.EntityAirGust;
import com.crowsofwar.avatar.entity.EntityAirblade;
import com.crowsofwar.avatar.entity.EntityArc;
import com.crowsofwar.avatar.entity.EntityAvatarLightning;
import com.crowsofwar.avatar.entity.EntityCloudBall;
import com.crowsofwar.avatar.entity.EntityEarthspike;
import com.crowsofwar.avatar.entity.EntityEarthspikeSpawner;
import com.crowsofwar.avatar.entity.EntityExplosionSpawner;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.EntityFlames;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.EntityIcePrison;
import com.crowsofwar.avatar.entity.EntityIceShard;
import com.crowsofwar.avatar.entity.EntityIceShield;
import com.crowsofwar.avatar.entity.EntityLightCylinder;
import com.crowsofwar.avatar.entity.EntityLavaDisk;
import com.crowsofwar.avatar.entity.EntityLightOrb;
import com.crowsofwar.avatar.entity.EntityMetalCable;
import com.crowsofwar.avatar.entity.EntityVineWhip;
import com.crowsofwar.avatar.entity.EntityWaterWhip;
import com.crowsofwar.avatar.entity.EntityLightningArc;
import com.crowsofwar.avatar.entity.EntityLightningSpawner;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.entity.EntityRavine;
import com.crowsofwar.avatar.entity.EntitySandPrison;
import com.crowsofwar.avatar.entity.EntitySandstorm;
import com.crowsofwar.avatar.entity.EntityShield;
import com.crowsofwar.avatar.entity.EntityShockwave;
import com.crowsofwar.avatar.entity.EntityTornado;
import com.crowsofwar.avatar.entity.EntityWall;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.crowsofwar.avatar.entity.EntityWaterBubble;
import com.crowsofwar.avatar.entity.EntityWaterCannon;
import com.crowsofwar.avatar.entity.EntityWave;
import com.crowsofwar.avatar.entity.mob.EntityAirbender;
import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.crowsofwar.avatar.entity.mob.EntityCombustionMan;
import com.crowsofwar.avatar.entity.mob.EntityHama;
import com.crowsofwar.avatar.entity.mob.EntityEarthbender;
import com.crowsofwar.avatar.entity.mob.EntityFirebender;
import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import com.crowsofwar.avatar.entity.mob.EntityOstrichHorse;
import com.crowsofwar.avatar.entity.mob.EntityOtterPenguin;
import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.entity.mob.EntitySpiritBody;
import com.crowsofwar.avatar.entity.mob.EntityWaterbender;
import com.crowsofwar.avatar.util.BisonLeftClickHandler;
import com.crowsofwar.avatar.util.IceActionCanceller;
import com.crowsofwar.avatar.util.ShieldAbsorptionHandler;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Avatar.MODID);

    // Projectiles & bending effects
    public static final Supplier<EntityType<EntityFloatingBlock>> FLOATING_BLOCK = ENTITY_TYPES.register(
            "floating_block",
            () -> EntityType.Builder.of(EntityFloatingBlock::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F).clientTrackingRange(8).updateInterval(3).build("floating_block")
    );
    public static final Supplier<EntityType<EntityWaterArc>> WATER_ARC = ENTITY_TYPES.register(
            "water_arc",
            () -> EntityType.Builder.of(EntityWaterArc::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(3).build("water_arc")
    );
    public static final Supplier<EntityType<EntityAirGust>> AIR_GUST = ENTITY_TYPES.register(
            "air_gust",
            () -> EntityType.Builder.of(EntityAirGust::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(8).updateInterval(3).build("air_gust")
    );
    public static final Supplier<EntityType<EntityRavine>> RAVINE = ENTITY_TYPES.register(
            "ravine",
            () -> EntityType.Builder.of(EntityRavine::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).updateInterval(3).build("ravine")
    );
    public static final Supplier<EntityType<EntityFlames>> FLAMES = ENTITY_TYPES.register(
            "flames",
            () -> EntityType.Builder.of(EntityFlames::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("flames")
    );
    public static final Supplier<EntityType<EntityWave>> WAVE = ENTITY_TYPES.register(
            "wave",
            () -> EntityType.Builder.of(EntityWave::new, MobCategory.MISC)
                    .sized(2.0F, 1.5F).clientTrackingRange(8).updateInterval(3).build("wave")
    );
    public static final Supplier<EntityType<EntityWaterBubble>> WATER_BUBBLE = ENTITY_TYPES.register(
            "water_bubble",
            () -> EntityType.Builder.of(EntityWaterBubble::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).updateInterval(3).build("water_bubble")
    );
    public static final Supplier<EntityType<EntityWall>> WALL = ENTITY_TYPES.register(
            "wall",
            () -> EntityType.Builder.of(EntityWall::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("wall")
    );
    public static final Supplier<EntityType<EntityWallSegment>> WALL_SEGMENT = ENTITY_TYPES.register(
            "wall_segment",
            () -> EntityType.Builder.of(EntityWallSegment::new, MobCategory.MISC)
                    .sized(1.0F, 3.0F).clientTrackingRange(8).updateInterval(3).build("wall_segment")
    );
    public static final Supplier<EntityType<EntityFireball>> FIREBALL = ENTITY_TYPES.register(
            "fireball",
            () -> EntityType.Builder.of(EntityFireball::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(8).updateInterval(3).build("fireball")
    );
    public static final Supplier<EntityType<EntityAirblade>> AIRBLADE = ENTITY_TYPES.register(
            "airblade",
            () -> EntityType.Builder.of(EntityAirblade::new, MobCategory.MISC)
                    .sized(1.2F, 0.4F).clientTrackingRange(8).updateInterval(3).build("airblade")
    );
    public static final Supplier<EntityType<EntityAirBubble>> AIR_BUBBLE = ENTITY_TYPES.register(
            "air_bubble",
            () -> EntityType.Builder.of(EntityAirBubble::new, MobCategory.MISC)
                    .sized(2.5F, 2.5F).clientTrackingRange(16).updateInterval(3).build("air_bubble")
    );
    public static final Supplier<EntityType<EntityTornado>> TORNADO = ENTITY_TYPES.register(
            "tornado",
            () -> EntityType.Builder.of(EntityTornado::new, MobCategory.MISC)
                    .sized(1.5F, 3.5F).clientTrackingRange(8).updateInterval(3).build("tornado")
    );
    public static final Supplier<EntityType<AvatarEntityItem>> AVATAR_ITEM = ENTITY_TYPES.register(
            "avatar_item",
            () -> EntityType.Builder.<AvatarEntityItem>of(AvatarEntityItem::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(20).build("avatar_item")
    );
    public static final Supplier<EntityType<EntityIceShield>> ICE_SHIELD = ENTITY_TYPES.register(
            "ice_shield",
            () -> EntityType.Builder.of(EntityIceShield::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F).clientTrackingRange(8).updateInterval(3).build("ice_shield")
    );
    public static final Supplier<EntityType<EntityIceShard>> ICE_SHARD = ENTITY_TYPES.register(
            "ice_shard",
            () -> EntityType.Builder.of(EntityIceShard::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(3).build("ice_shard")
    );
    public static final Supplier<EntityType<EntityIcePrison>> ICE_PRISON = ENTITY_TYPES.register(
            "ice_prison",
            () -> EntityType.Builder.of(EntityIcePrison::new, MobCategory.MISC)
                    .sized(1.6F, 2.2F).clientTrackingRange(8).updateInterval(3).build("ice_prison")
    );
    public static final Supplier<EntityType<EntitySandPrison>> SAND_PRISON = ENTITY_TYPES.register(
            "sand_prison",
            () -> EntityType.Builder.of(EntitySandPrison::new, MobCategory.MISC)
                    .sized(1.6F, 2.0F).clientTrackingRange(8).updateInterval(3).build("sand_prison")
    );
    public static final Supplier<EntityType<EntityLightningArc>> LIGHTNING_ARC = ENTITY_TYPES.register(
            "lightning_arc",
            () -> EntityType.Builder.of(EntityLightningArc::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("lightning_arc")
    );
    public static final Supplier<EntityType<EntityCloudBall>> CLOUDBURST = ENTITY_TYPES.register(
            "cloudburst",
            () -> EntityType.Builder.of(EntityCloudBall::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(8).updateInterval(3).build("cloudburst")
    );
    public static final Supplier<EntityType<EntityEarthspike>> EARTHSPIKE = ENTITY_TYPES.register(
            "earthspike",
            () -> EntityType.Builder.of(EntityEarthspike::new, MobCategory.MISC)
                    .sized(1.0F, 2.0F).clientTrackingRange(8).updateInterval(3).build("earthspike")
    );
    public static final Supplier<EntityType<EntityLightningSpear>> LIGHTNING_SPEAR = ENTITY_TYPES.register(
            "lightning_spear",
            () -> EntityType.Builder.of(EntityLightningSpear::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(3).build("lightning_spear")
    );
    public static final Supplier<EntityType<EntityEarthspikeSpawner>> EARTHSPIKE_SPAWNER = ENTITY_TYPES.register(
            "earthspike_spawner",
            () -> EntityType.Builder.of(EntityEarthspikeSpawner::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("earthspike_spawner")
    );
    public static final Supplier<EntityType<EntityWaterCannon>> WATER_CANNON = ENTITY_TYPES.register(
            "water_cannon",
            () -> EntityType.Builder.of(EntityWaterCannon::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(8).updateInterval(3).build("water_cannon")
    );
    public static final Supplier<EntityType<EntitySandstorm>> SANDSTORM = ENTITY_TYPES.register(
            "sandstorm",
            () -> EntityType.Builder.of(EntitySandstorm::new, MobCategory.MISC)
                    .sized(2.0F, 4.0F).clientTrackingRange(8).updateInterval(3).build("sandstorm")
    );
    public static final Supplier<EntityType<EntityExplosionSpawner>> EXPLOSION_SPAWNER = ENTITY_TYPES.register(
            "explosion_spawner",
            () -> EntityType.Builder.of(EntityExplosionSpawner::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("explosion_spawner")
    );
    public static final Supplier<EntityType<EntityLightningSpawner>> LIGHTNING_SPAWNER = ENTITY_TYPES.register(
            "lightning_spawner",
            () -> EntityType.Builder.of(EntityLightningSpawner::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("lightning_spawner")
    );
    public static final Supplier<EntityType<EntityAvatarLightning>> AVATAR_LIGHTNING = ENTITY_TYPES.register(
            "avatar_lightning",
            () -> EntityType.Builder.of(EntityAvatarLightning::new, MobCategory.MISC)
                    .sized(0.8F, 4.0F).clientTrackingRange(8).updateInterval(3).build("avatar_lightning")
    );
    public static final Supplier<EntityType<EntityArc>> ARC = ENTITY_TYPES.register(
            "arc",
            () -> EntityType.Builder.of(EntityArc::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("arc")
    );
    public static final Supplier<EntityType<EntityShockwave>> SHOCKWAVE = ENTITY_TYPES.register(
            "shockwave",
            () -> EntityType.Builder.of(EntityShockwave::new, MobCategory.MISC)
                    .sized(2.0F, 0.5F).clientTrackingRange(8).updateInterval(3).build("shockwave")
    );
    public static final Supplier<EntityType<EntityLightOrb>> LIGHT_ORB = ENTITY_TYPES.register(
            "light_orb",
            () -> EntityType.Builder.of(EntityLightOrb::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3).build("light_orb")
    );
    public static final Supplier<EntityType<EntityLightCylinder>> LIGHT_CYLINDER = ENTITY_TYPES.register(
            "light_cylinder",
            () -> EntityType.Builder.of(EntityLightCylinder::new, MobCategory.MISC)
                    .sized(1.0F, 2.0F).clientTrackingRange(8).updateInterval(3).build("light_cylinder")
    );

    public static final Supplier<EntityType<EntityLavaDisk>> LAVA_DISK = ENTITY_TYPES.register(
            "lava_disk",
            () -> EntityType.Builder.of(EntityLavaDisk::new, MobCategory.MISC)
                    .sized(1.2F, 0.35F).clientTrackingRange(8).updateInterval(1).build("lava_disk")
    );
    public static final Supplier<EntityType<EntityMetalCable>> METAL_CABLE = ENTITY_TYPES.register(
            "metal_cable",
            () -> EntityType.Builder.of(EntityMetalCable::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F).clientTrackingRange(8).updateInterval(1).build("metal_cable")
    );
    public static final Supplier<EntityType<EntityWaterWhip>> WATER_WHIP = ENTITY_TYPES.register(
            "water_whip",
            () -> EntityType.Builder.of(EntityWaterWhip::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(1).build("water_whip")
    );
    public static final Supplier<EntityType<EntityVineWhip>> VINE_WHIP = ENTITY_TYPES.register(
            "vine_whip",
            () -> EntityType.Builder.of(EntityVineWhip::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F).clientTrackingRange(8).updateInterval(1).build("vine_whip")
    );

    // Mobs
    public static final Supplier<EntityType<EntityFirebender>> FIREBENDER = ENTITY_TYPES.register(
            "firebender",
            () -> EntityType.Builder.of(EntityFirebender::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("firebender")
    );
    public static final Supplier<EntityType<EntityAirbender>> AIRBENDER = ENTITY_TYPES.register(
            "airbender",
            () -> EntityType.Builder.of(EntityAirbender::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("airbender")
    );
    public static final Supplier<EntityType<EntityWaterbender>> WATERBENDER = ENTITY_TYPES.register(
            "waterbender",
            () -> EntityType.Builder.of(EntityWaterbender::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("waterbender")
    );
    public static final Supplier<EntityType<EntityEarthbender>> EARTHBENDER = ENTITY_TYPES.register(
            "earthbender",
            () -> EntityType.Builder.of(EntityEarthbender::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("earthbender")
    );
    public static final Supplier<EntityType<EntitySkyBison>> SKY_BISON = ENTITY_TYPES.register(
            "sky_bison",
            () -> EntityType.Builder.of(EntitySkyBison::new, MobCategory.CREATURE)
                    .sized(3.2F, 3.05F).clientTrackingRange(10).build("sky_bison")
    );
    public static final Supplier<EntityType<EntityOtterPenguin>> OTTER_PENGUIN = ENTITY_TYPES.register(
            "otter_penguin",
            () -> EntityType.Builder.of(EntityOtterPenguin::new, MobCategory.CREATURE)
                    .sized(0.7F, 1.6F).clientTrackingRange(8).build("otter_penguin")
    );
    public static final Supplier<EntityType<EntityOstrichHorse>> OSTRICH_HORSE = ENTITY_TYPES.register(
            "ostrich_horse",
            () -> EntityType.Builder.of(EntityOstrichHorse::new, MobCategory.CREATURE)
                    .sized(1.0F, 2.0F).clientTrackingRange(8).build("ostrich_horse")
    );
    public static final Supplier<EntityType<EntitySpiritBody>> SPIRIT_BODY = ENTITY_TYPES.register(
            "spirit_body",
            () -> EntityType.Builder.of(EntitySpiritBody::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).build("spirit_body")
    );
    public static final Supplier<EntityType<EntityCombustionMan>> COMBUSTION_MAN = ENTITY_TYPES.register(
            "combustion_man",
            () -> EntityType.Builder.of(EntityCombustionMan::new, MobCategory.MONSTER)
                    .sized(0.75F, 2.2F).clientTrackingRange(10).build("combustion_man")
    );
    public static final Supplier<EntityType<EntityAzula>> AZULA = ENTITY_TYPES.register(
            "azula",
            () -> EntityType.Builder.of(EntityAzula::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).build("azula")
    );
    public static final Supplier<EntityType<EntityHama>> HAMA = ENTITY_TYPES.register(
            "hama",
            () -> EntityType.Builder.of(EntityHama::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.75F).clientTrackingRange(10).build("hama")
    );

    private AvatarEntities() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(AvatarEntities::registerAttributes);
        modEventBus.addListener(AvatarEntities::registerSpawnPlacements);
        wireEntityEventHooks();
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(FIREBENDER.get(), EntityFirebender.createAttributes().build());
        event.put(AIRBENDER.get(), EntityAirbender.createAttributes().build());
        event.put(WATERBENDER.get(), EntityWaterbender.createAttributes().build());
        event.put(EARTHBENDER.get(), EntityEarthbender.createAttributes().build());
        event.put(SKY_BISON.get(), EntitySkyBison.createAttributes().build());
        event.put(OTTER_PENGUIN.get(), EntityOtterPenguin.createAttributes().build());
        event.put(OSTRICH_HORSE.get(), EntityOstrichHorse.createAttributes().build());
        event.put(SPIRIT_BODY.get(), EntitySpiritBody.createAttributes().build());
        event.put(COMBUSTION_MAN.get(), EntityCombustionMan.createAttributes().build());
        event.put(AZULA.get(), EntityAzula.createAttributes().build());
        event.put(HAMA.get(), EntityHama.createAttributes().build());
    }


    private static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(FIREBENDER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityHumanBender::checkBenderSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(AIRBENDER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityHumanBender::checkBenderSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(WATERBENDER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityHumanBender::checkBenderSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EARTHBENDER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityHumanBender::checkBenderSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(COMBUSTION_MAN.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityCombustionMan::checkCombustionManSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(AZULA.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityAzula::checkAzulaSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(HAMA.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityHama::checkHamaSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void wireEntityEventHooks() {
        ShieldAbsorptionHandler.setShieldAbsorber((attacked, hit) -> {
            EntityShield shield = AvatarEntity.lookupControlledEntity(attacked.level(), EntityShield.class, attacked);
            return shield != null && shield.hurt(hit.source(), hit.amount());
        });
        IceActionCanceller.setTrappedPredicate(EntityIcePrison::isImprisoned);
        BisonLeftClickHandler.setLeftClickInterceptor((target, ctx) -> {
            if (target instanceof EntitySkyBison bison) {
                if ("player".equals(ctx.source().getMsgId())) {
                    return bison.onLeftClick(ctx.attacker());
                }
                return ctx.attacker().getUUID().equals(bison.getOwnerUUID());
            }
            return false;
        });
    }
}
