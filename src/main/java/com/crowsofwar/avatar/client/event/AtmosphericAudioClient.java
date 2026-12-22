package com.crowsofwar.avatar.client.event;

import com.crowsofwar.avatar.common.WorldCelestialEvents.CelestialEvent;
import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.crowsofwar.avatar.entity.mob.EntityCombustionMan;
import com.crowsofwar.avatar.entity.mob.EntityHama;
import com.crowsofwar.avatar.registry.AvatarSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Plays short, atmospheric musical stingers for major celestial events (Sozin's Comet, Solar Eclipse)
 * and canonical boss encounters (Azula, Hama, Combustion Man) with smart per-boss cooldowns
 * so audio feels cinematic without spamming or clashing with vanilla music.
 */
public final class AtmosphericAudioClient {
    public static final AtmosphericAudioClient INSTANCE = new AtmosphericAudioClient();

    private static final double BOSS_DETECT_RADIUS = 42.0;
    private static final long BOSS_STINGER_COOLDOWN_TICKS = 1800L; // 90s per boss entity
    private static final long GLOBAL_STINGER_COOLDOWN_TICKS = 220L; // 11s gap between any stingers

    private final Map<UUID, Long> bossCooldowns = new HashMap<>();
    private long lastGlobalPlayTick = -1000L;

    private AtmosphericAudioClient() {
    }

    public void onCelestialEventStart(CelestialEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        SoundEvent sound = null;
        if (event == CelestialEvent.SOZINS_COMET) {
            sound = AvatarSounds.EVENT_SOZIN_COMET.get();
        } else if (event == CelestialEvent.SOLAR_ECLIPSE) {
            sound = AvatarSounds.EVENT_SOLAR_ECLIPSE.get();
        }
        if (sound != null) {
            playStinger(mc, sound, 0.80F);
        }
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null || mc.player == null) {
            if (mc.level == null) {
                bossCooldowns.clear();
                lastGlobalPlayTick = -1000L;
            }
            return;
        }
        ClientLevel level = mc.level;
        long now = level.getGameTime();
        if (now % 20L != 0L) {
            return;
        }
        if (now - lastGlobalPlayTick < GLOBAL_STINGER_COOLDOWN_TICKS) {
            return;
        }

        Player player = mc.player;
        AABB box = player.getBoundingBox().inflate(BOSS_DETECT_RADIUS);

        for (Entity e : level.getEntities(player, box, Entity::isAlive)) {
            SoundEvent bossStinger = null;
            if (e instanceof EntityAzula) {
                bossStinger = AvatarSounds.BOSS_AZULA.get();
            } else if (e instanceof EntityHama) {
                bossStinger = AvatarSounds.BOSS_HAMA.get();
            } else if (e instanceof EntityCombustionMan) {
                bossStinger = AvatarSounds.BOSS_COMBUSTION_MAN.get();
            }
            if (bossStinger != null) {
                Long expiry = bossCooldowns.get(e.getUUID());
                if (expiry == null || now >= expiry) {
                    bossCooldowns.put(e.getUUID(), now + BOSS_STINGER_COOLDOWN_TICKS);
                    playStinger(mc, bossStinger, 0.72F);
                    if (bossCooldowns.size() > 64) {
                        bossCooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
                    }
                    return;
                }
            }
        }
    }

    private void playStinger(Minecraft mc, SoundEvent sound, float volume) {
        if (mc.level != null) {
            lastGlobalPlayTick = mc.level.getGameTime();
        }
        mc.getSoundManager().play(new SimpleSoundInstance(
                sound.getLocation(),
                SoundSource.AMBIENT,
                volume,
                1.0F,
                net.minecraft.util.RandomSource.create(),
                false,
                0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,
                0.0, 0.0, 0.0,
                true
        ));
    }
}
