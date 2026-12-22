package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

public final class AvatarSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, Avatar.MODID);

    // Atmospheric event & boss musical stingers
    public static final DeferredHolder<SoundEvent, SoundEvent> EVENT_SOZIN_COMET = registerSound("event_sozin_comet");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVENT_SOLAR_ECLIPSE = registerSound("event_solar_eclipse");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVENT_AGNI_KAI = registerSound("event_agni_kai");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_AZULA = registerSound("boss_azula");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_HAMA = registerSound("boss_hama");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_COMBUSTION_MAN = registerSound("boss_combustion_man");

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> SPIRIT_VOICES = new HashMap<>();

    private static final String[] SPIRIT_CLIP_BASES = new String[] {
            "spirit_stage1_roku",
            "spirit_stage1_aang",
            "spirit_stage2_altar",
            "spirit_stage3_aang",
            "spirit_stage3_korra",
            "spirit_stage3_kyoshi",
            "spirit_stage3_roku",
            "spirit_stage4_shattered"
    };

    static {
        for (String base : SPIRIT_CLIP_BASES) {
            registerSpiritVoice(base);
            registerSpiritVoice(base + "_uk");
            registerSpiritVoice(base + "_ru");
            registerSpiritVoice(base + "_es");
            registerSpiritVoice(base + "_fr");
            registerSpiritVoice(base + "_pl");
            registerSpiritVoice(base + "_pt");
        }
    }

    private AvatarSounds() {
    }

    private static void registerSpiritVoice(String name) {
        SPIRIT_VOICES.put(name, registerSound(name));
    }

    @Nullable
    public static SoundEvent getLocalizedSpiritVoice(String clipBase, @Nullable String languageCode) {
        if (clipBase == null || clipBase.isEmpty()) {
            return null;
        }
        String suffix = "";
        if (languageCode != null) {
            String lower = languageCode.toLowerCase(java.util.Locale.ROOT);
            if (lower.startsWith("uk")) {
                suffix = "_uk";
            } else if (lower.startsWith("ru")) {
                suffix = "_ru";
            } else if (lower.startsWith("es")) {
                suffix = "_es";
            } else if (lower.startsWith("fr")) {
                suffix = "_fr";
            } else if (lower.startsWith("pl")) {
                suffix = "_pl";
            } else if (lower.startsWith("pt")) {
                suffix = "_pt";
            }
        }
        DeferredHolder<SoundEvent, SoundEvent> holder = SPIRIT_VOICES.get(clipBase + suffix);
        if (holder == null) {
            holder = SPIRIT_VOICES.get(clipBase);
        }
        return holder != null ? holder.get() : null;
    }

    public static DeferredHolder<SoundEvent, SoundEvent> registerSound(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
