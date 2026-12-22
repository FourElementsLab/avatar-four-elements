package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.AvatarLog;
import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.AbilityModifiers;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.bending.bending.air.AbilityAirBubble;
import com.crowsofwar.avatar.bending.bending.air.AbilityAirBurst;
import com.crowsofwar.avatar.bending.bending.air.AbilityAirGust;
import com.crowsofwar.avatar.bending.bending.air.AbilityAirJump;
import com.crowsofwar.avatar.bending.bending.air.AbilityAirblade;
import com.crowsofwar.avatar.bending.bending.air.AbilityCloudBurst;
import com.crowsofwar.avatar.bending.bending.air.AbilitySlipstream;
import com.crowsofwar.avatar.bending.bending.blood.AbilityBloodBurst;
import com.crowsofwar.avatar.bending.bending.blood.AbilityBloodDrain;
import com.crowsofwar.avatar.bending.bending.blood.AbilityBloodPuppet;
import com.crowsofwar.avatar.bending.bending.blood.Bloodbending;
import com.crowsofwar.avatar.bending.bending.spirit.AbilityFlight;
import com.crowsofwar.avatar.bending.bending.spirit.AbilitySpiritProjection;
import com.crowsofwar.avatar.bending.bending.spirit.AbilitySpiritSense;
import com.crowsofwar.avatar.bending.bending.spirit.AbilitySuffocate;
import com.crowsofwar.avatar.bending.bending.energy.AbilityEnergyBeam;
import com.crowsofwar.avatar.bending.bending.energy.AbilityEnergyRestore;
import com.crowsofwar.avatar.bending.bending.energy.AbilitySpiritSeal;
import com.crowsofwar.avatar.bending.bending.energy.Energybending;
import com.crowsofwar.avatar.bending.bending.spirit.Spiritbending;
import com.crowsofwar.avatar.bending.bending.air.Airbending;
import com.crowsofwar.avatar.bending.bending.combustion.AbilityExplosion;
import com.crowsofwar.avatar.bending.bending.combustion.AbilityExplosivePillar;
import com.crowsofwar.avatar.bending.bending.combustion.Combustionbending;
import com.crowsofwar.avatar.bending.bending.earth.AbilityEarthControl;
import com.crowsofwar.avatar.bending.bending.earth.AbilityEarthRedirect;
import com.crowsofwar.avatar.bending.bending.earth.AbilityEarthspikes;
import com.crowsofwar.avatar.bending.bending.earth.AbilityMining;
import com.crowsofwar.avatar.bending.bending.earth.AbilityRavine;
import com.crowsofwar.avatar.bending.bending.earth.AbilityRestore;
import com.crowsofwar.avatar.bending.bending.earth.AbilityWall;
import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.bending.bending.fire.AbilityFireRedirect;
import com.crowsofwar.avatar.bending.bending.fire.AbilityFireShot;
import com.crowsofwar.avatar.bending.bending.fire.AbilityFireball;
import com.crowsofwar.avatar.bending.bending.fire.AbilityFlameGlide;
import com.crowsofwar.avatar.bending.bending.fire.AbilityFlameStrike;
import com.crowsofwar.avatar.bending.bending.fire.AbilityFlamethrower;
import com.crowsofwar.avatar.bending.bending.fire.AbilityImmolate;
import com.crowsofwar.avatar.bending.bending.fire.Firebending;
import com.crowsofwar.avatar.bending.bending.ice.AbilityIceBurst;
import com.crowsofwar.avatar.bending.bending.ice.AbilityIcePrison;
import com.crowsofwar.avatar.bending.bending.ice.Icebending;
import com.crowsofwar.avatar.bending.bending.lava.AbilityLavaDisk;
import com.crowsofwar.avatar.bending.bending.lava.AbilityLavaWall;
import com.crowsofwar.avatar.bending.bending.lava.AbilityMeltGround;
import com.crowsofwar.avatar.bending.bending.lava.Lavabending;
import com.crowsofwar.avatar.bending.bending.metal.AbilityDisarm;
import com.crowsofwar.avatar.bending.bending.metal.AbilityMetalArmor;
import com.crowsofwar.avatar.bending.bending.metal.AbilityMetalCables;
import com.crowsofwar.avatar.bending.bending.metal.Metalbending;
import com.crowsofwar.avatar.bending.bending.lightning.AbilityLightningArc;
import com.crowsofwar.avatar.bending.bending.lightning.AbilityLightningRaze;
import com.crowsofwar.avatar.bending.bending.lightning.AbilityLightningRedirect;
import com.crowsofwar.avatar.bending.bending.lightning.AbilityLightningSpear;
import com.crowsofwar.avatar.bending.bending.lightning.Lightningbending;
import com.crowsofwar.avatar.bending.bending.sand.AbilitySandPrison;
import com.crowsofwar.avatar.bending.bending.sand.AbilitySandstorm;
import com.crowsofwar.avatar.bending.bending.sand.Sandbending;
import com.crowsofwar.avatar.bending.bending.water.AbilityCleanse;
import com.crowsofwar.avatar.bending.bending.water.AbilityCreateWave;
import com.crowsofwar.avatar.bending.bending.water.AbilityFlowControl;
import com.crowsofwar.avatar.bending.bending.water.AbilityWaterArc;
import com.crowsofwar.avatar.bending.bending.water.AbilityWaterBlast;
import com.crowsofwar.avatar.bending.bending.water.AbilityWaterSkate;
import com.crowsofwar.avatar.bending.bending.water.AbilityWaterWhip;
import com.crowsofwar.avatar.bending.bending.water.Waterbending;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;

public final class AvatarBendingRegistry {
    private AvatarBendingRegistry() {
    }

    public static void init() {
        StatusControlController.init();
        TickHandlerController.init();
        AbilityModifiers.init();

        registerAbilities();
        Abilities.all().forEach(Ability::init);
        registerBendingStyles();
        Abilities.all().forEach(Ability::postInit);

        AvatarLog.info("Registered " + BendingStyles.all().size() + " bending styles and " + Abilities.all().size() + " abilities");
    }

    private static void registerAbilities() {
        // Matches original Avatar Mod 2 v1.6.2 AvatarMod.registerAbilities() (36 abilities)
        // Air (7)
        Abilities.register(new AbilityAirGust());
        Abilities.register(new AbilityAirJump());
        Abilities.register(new AbilityAirblade());
        Abilities.register(new AbilityCloudBurst());
        Abilities.register(new AbilityAirBubble());
        Abilities.register(new AbilityAirBurst());
        Abilities.register(new AbilitySlipstream());

        // Fire (7)
        Abilities.register(new AbilityFireShot());
        Abilities.register(new AbilityFlameStrike());
        Abilities.register(new AbilityFlamethrower());
        Abilities.register(new AbilityFireball());
        Abilities.register(new AbilityFireRedirect());
        Abilities.register(new AbilityFlameGlide());
        Abilities.register(new AbilityImmolate());

        // Water (6)
        Abilities.register(new AbilityFlowControl());
        Abilities.register(new AbilityWaterArc());
        Abilities.register(new AbilityCreateWave());
        Abilities.register(new AbilityWaterSkate());
        Abilities.register(new AbilityWaterBlast());
        Abilities.register(new AbilityWaterWhip());
        Abilities.register(new AbilityCleanse());

        // Earth (7)
        Abilities.register(new AbilityEarthControl());
        Abilities.register(new AbilityMining());
        Abilities.register(new AbilityRavine());
        Abilities.register(new AbilityWall());
        Abilities.register(new AbilityEarthRedirect());
        Abilities.register(new AbilityEarthspikes());
        Abilities.register(new AbilityRestore());

        // Ice (2)
        Abilities.register(new AbilityIceBurst());
        Abilities.register(new AbilityIcePrison());

        // Sand (2)
        Abilities.register(new AbilitySandPrison());
        Abilities.register(new AbilitySandstorm());

        // Lightning (4)
        Abilities.register(new AbilityLightningSpear());
        Abilities.register(new AbilityLightningArc());
        Abilities.register(new AbilityLightningRedirect());
        Abilities.register(new AbilityLightningRaze());

        // Combustion (2)
        Abilities.register(new AbilityExplosion());
        Abilities.register(new AbilityExplosivePillar());

        // Lava
        Abilities.register(new AbilityLavaDisk());
        Abilities.register(new AbilityMeltGround());
        Abilities.register(new AbilityLavaWall());

        // Metal
        Abilities.register(new AbilityMetalCables());
        Abilities.register(new AbilityMetalArmor());
        Abilities.register(new AbilityDisarm());

        // Blood
        Abilities.register(new AbilityBloodPuppet());
        Abilities.register(new AbilityBloodDrain());
        Abilities.register(new AbilityBloodBurst());

        // Spirit / Astral
        Abilities.register(new AbilityFlight());
        Abilities.register(new AbilitySpiritProjection());
        Abilities.register(new AbilitySuffocate());
        Abilities.register(new AbilitySpiritSense());
        Abilities.register(new AbilityEnergyBeam());
        Abilities.register(new AbilitySpiritSeal());
        Abilities.register(new AbilityEnergyRestore());
    }

    private static void registerBendingStyles() {
        BendingStyles.register(new Airbending());
        BendingStyles.register(new Firebending());
        BendingStyles.register(new Waterbending());
        BendingStyles.register(new Earthbending());
        BendingStyles.register(new Icebending());
        BendingStyles.register(new Sandbending());
        BendingStyles.register(new Lightningbending());
        BendingStyles.register(new Combustionbending());
        BendingStyles.register(new Lavabending());
        BendingStyles.register(new Metalbending());
        BendingStyles.register(new Bloodbending());
        BendingStyles.register(new Spiritbending());
        BendingStyles.register(new Energybending());
        // Plantbending reserved for v3.1

        // Plantbending (3)
    }
}
