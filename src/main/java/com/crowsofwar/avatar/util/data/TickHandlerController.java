package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.bending.bending.air.tickhandlers.AirBurstHandler;
import com.crowsofwar.avatar.bending.bending.air.tickhandlers.AirDodgeHandler;
import com.crowsofwar.avatar.bending.bending.air.tickhandlers.AirParticleSpawner;
import com.crowsofwar.avatar.bending.bending.air.tickhandlers.AirStatusControlHandler;
import com.crowsofwar.avatar.bending.bending.air.tickhandlers.ShootAirBurstHandler;
import com.crowsofwar.avatar.bending.bending.air.tickhandlers.SlipstreamAirWalkHandler;
import com.crowsofwar.avatar.bending.bending.blood.BloodBurstHandler;
import com.crowsofwar.avatar.bending.bending.blood.BloodPuppetHandler;
import com.crowsofwar.avatar.bending.bending.spirit.FlightHandler;
import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import com.crowsofwar.avatar.bending.bending.spirit.SuffocateHandler;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.bending.bending.air.tickhandlers.SmashGroundHandler;
import com.crowsofwar.avatar.bending.bending.air.tickhandlers.StaffGustCooldown;
import com.crowsofwar.avatar.bending.bending.earth.tickhandlers.EarthSpikeHandler;
import com.crowsofwar.avatar.bending.bending.earth.tickhandlers.RestoreParticleHandler;
import com.crowsofwar.avatar.bending.bending.fire.FireStatusControlHandler;
import com.crowsofwar.avatar.bending.bending.fire.tickhandlers.FireSmashGroundHandler;
import com.crowsofwar.avatar.bending.bending.fire.tickhandlers.FireSmashGroundHandlerBig;
import com.crowsofwar.avatar.bending.bending.fire.tickhandlers.FlameGlideHandler;
import com.crowsofwar.avatar.bending.bending.fire.tickhandlers.FlameStrikeHandler;
import com.crowsofwar.avatar.bending.bending.fire.tickhandlers.FlamethrowerUpdateTick;
import com.crowsofwar.avatar.bending.bending.fire.tickhandlers.ImmolateParticleHandler;
import com.crowsofwar.avatar.bending.bending.lightning.LightningCreateHandler;
import com.crowsofwar.avatar.bending.bending.lightning.LightningRedirectHandler;
import com.crowsofwar.avatar.bending.bending.water.tickhandlers.WaterArcComboHandler;
import com.crowsofwar.avatar.bending.bending.water.tickhandlers.WaterBurstHandler;
import com.crowsofwar.avatar.bending.bending.water.tickhandlers.WaterChargeHandler;
import com.crowsofwar.avatar.bending.bending.water.tickhandlers.WaterParticleSpawner;
import com.crowsofwar.avatar.bending.bending.water.tickhandlers.WaterSkateHandler;
import com.crowsofwar.avatar.bending.bending.water.tickhandlers.WaterSmashHandler;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

public final class TickHandlerController {
    private static final Map<Integer, TickHandler> ALL_HANDLERS = new HashMap<>();

    public static final TickHandler AIR_PARTICLE_SPAWNER = new AirParticleSpawner(0);
    public static final TickHandler FLAME_GLIDE_HANDLER = new FlameGlideHandler(1);
    public static final TickHandler FLAMETHROWER = new FlamethrowerUpdateTick(2);
    public static final TickHandler WATER_SKATE = new WaterSkateHandler(3);
    public static final TickHandler SMASH_GROUND = new SmashGroundHandler(5);
    public static final TickHandler LIGHTNING_CHARGE = new LightningCreateHandler(6);
    public static final TickHandler WATER_CHARGE = new WaterChargeHandler(7);
    public static final TickHandler LIGHTNING_REDIRECT = new LightningRedirectHandler(8);
    public static final TickHandler SMASH_GROUND_FIRE = new FireSmashGroundHandler(9);
    public static final TickHandler SMASH_GROUND_FIRE_BIG = new FireSmashGroundHandlerBig(10);
    public static final TickHandler SMASH_GROUND_WATER = new WaterSmashHandler(11);
    public static final TickHandler WATER_PARTICLE_SPAWNER = new WaterParticleSpawner(12);
    public static final TickHandler FLAME_STRIKE_HANDLER = new FlameStrikeHandler(13);
    public static final TickHandler AIR_DODGE_HANDLER = new AirDodgeHandler(14);
    public static final TickHandler AIRBURST_CHARGE_HANDLER = new AirBurstHandler(15);
    public static final TickHandler AIR_STATCTRL_HANDLER = new AirStatusControlHandler(16);
    public static final TickHandler FIRE_STATCTRL_HANDLER = new FireStatusControlHandler(17);
    public static final TickHandler WATER_ARC_COMBO_HANDLER = new WaterArcComboHandler(18);
    public static final TickHandler STAFF_GUST_HANDLER = new StaffGustCooldown(20);
    public static final TickHandler IMMOLATE_HANDLER = new ImmolateParticleHandler(21);
    public static final TickHandler RESTORE_PARTICLE_SPAWNER = new RestoreParticleHandler(22);
    public static final TickHandler SLIPSTREAM_WALK_HANDLER = new SlipstreamAirWalkHandler(23);
    public static final TickHandler RELEASE_EARTHSPIKE = new EarthSpikeHandler(24);
    public static final TickHandler SHOOT_AIRBURST = new ShootAirBurstHandler(25);
    public static final TickHandler WATER_BURST = new WaterBurstHandler(26);
    public static final TickHandler FLIGHT_HANDLER = new FlightHandler(27);
    public static final TickHandler SPIRIT_PROJECTION_HANDLER = new SpiritProjectionHandler(28);
    public static final TickHandler BLOOD_PUPPET_HANDLER = new BloodPuppetHandler(29);
    public static final TickHandler BLOOD_BURST_HANDLER = new BloodBurstHandler(30);
    public static final TickHandler SUFFOCATE_HANDLER = new SuffocateHandler(31);
    public static final TickHandler AVATAR_STATE_HANDLER = new AvatarStateHandler(32);

    private TickHandlerController() {
    }

    public static void init() {
        // Forces static initialization of all tick handlers
    }

    public static void register(int id, TickHandler handler) {
        ALL_HANDLERS.put(id, handler);
    }

    @Nullable
    public static TickHandler fromId(int id) {
        return ALL_HANDLERS.get(id);
    }

    public static Map<Integer, TickHandler> all() {
        return Collections.unmodifiableMap(ALL_HANDLERS);
    }
}
