package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

public final class AvatarUiTextures {
    public static final ResourceLocation SKILLS_GUI = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/skillmenu.png");
    public static final ResourceLocation AVATAR_STATE_TAB = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/tab/avatar_state.png");
    public static final ResourceLocation ABILITY_LOCKED_SEAL = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/ability_locked_seal.png");
    public static final ResourceLocation GET_BENDING = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/getbending.png");
    public static final ResourceLocation RANDOM_DESTINY_ICON = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/random_destiny_icon.png");
    public static final ResourceLocation SHIELD_HEALTH = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/shield_health.png");
    public static final ResourceLocation STATUS_CONTROL_ICONS = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/status_controls.png");
    public static final ResourceLocation BISON_INVENTORY = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/bison_inventory.png");
    public static final ResourceLocation ICE = ResourceLocation.withDefaultNamespace("textures/block/ice.png");
    public static final ResourceLocation[] BLOCK_BREAK = createBlockBreakTextures();
    public static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/white.png");

    private static final Map<String, String> ABILITY_RADIAL_OVERRIDES = Map.ofEntries(
            Map.entry("water_redirect", "textures/radial/water_redirect.png"),
            Map.entry("bubble_blitz", "textures/radial/icon_bubbling_blitz.png"),
            Map.entry("frost_claws", "textures/radial/icon_ice_claws.png"),
            Map.entry("earth_spear", "textures/radial/icon_earth_pillar.png"),
            Map.entry("tectonic_blitz", "textures/radial/icon_earth_shockwave.png"),
            Map.entry("swirling_inferno", "textures/radial/icon_inferno_punch.png"),
            Map.entry("sand_geyser", "textures/radial/icon_sandstorm.png"),
            Map.entry("sand_gust", "textures/radial/icon_sand_prison.png"),
            Map.entry("tornado", "textures/radial/icon_air_burst.png")
    );

    private static final Set<String> AVAILABLE_PLAIN_CARDS = Set.of(
            "airblade", "air_bubble", "air_burst", "air_gust", "air_jump",
            "cleanse", "cloudburst", "earth_control", "earth_redirect", "earth_spikes",
            "explosion", "explosive_pillar", "fireball", "fire_redirect", "fire_shot", "flamethrower",
            "flame_glide", "flame_strike", "flow_control", "ice_burst", "ice_prison",
            "immolate", "lightning_arc", "lightning_raze", "lightning_redirect", "lightning_spear",
            "mine_blocks", "ravine", "restore", "sandstorm", "sand_prison",
            "slipstream", "wall", "water_arc", "water_blast", "water_skate", "water_whip", "wave",
            "lava_disk", "melt_ground", "lava_wall", "metal_cables", "metal_armor", "disarm",
            "flight", "spirit_projection", "blood_puppet",
            "blood_drain", "blood_burst", "suffocate", "spirit_sense",
            "energy_beam", "spirit_seal", "energy_restore"
    );

    private static final Map<String, ResourceLocation> ABILITY_TEXTURES = new HashMap<>();
    private static final Map<String, ResourceLocation> RADIAL_TEXTURES = new HashMap<>();
    private static final Map<String, ResourceLocation> ABILITY_CARDS_PLAIN = new HashMap<>();
    private static final Map<UUID, ResourceLocation> BENDING_BACKGROUNDS = new HashMap<>();
    private static final Map<UUID, ResourceLocation> BENDING_TABS = new HashMap<>();

    private AvatarUiTextures() {
    }

    public static ResourceLocation getAbilityTexture(Ability ability) {
        return ABILITY_TEXTURES.computeIfAbsent(ability.getName(), name -> {
            String path = ABILITY_RADIAL_OVERRIDES.getOrDefault(name, "textures/radial/icon_" + name + ".png");
            return ResourceLocation.fromNamespaceAndPath(Avatar.MODID, path);
        });
    }

    public static ResourceLocation getBendingRadialTexture(BendingStyle element) {
        return RADIAL_TEXTURES.computeIfAbsent(
                element.getName(),
                name -> ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/radial/" + name + "_segment.png")
        );
    }

    public static ResourceLocation getCardTexture(Ability ability) {
        return getPlainCardTexture(ability);
    }

    public static ResourceLocation getPlainCardTexture(Ability ability) {
        return ABILITY_CARDS_PLAIN.computeIfAbsent(ability.getName(), name -> {
            if (AVAILABLE_PLAIN_CARDS.contains(name)) {
                return ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/skillmenu/" + name + "_plain.png");
            }
            return getAbilityTexture(ability);
        });
    }

    public static ResourceLocation getBendingIconTexture(UUID bendingId, int totalLevel) {
        BendingStyle style = BendingStyles.get(bendingId);
        if (style == null) {
            return ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/icon/airbending.png");
        }
        List<Ability> abilities = style.getAllAbilities();
        int maxLevel = Math.max(1, abilities.size() * 4);
        int level = Math.min(3, (int) ((float) totalLevel / maxLevel * 4.0F));
        String suffix = level > 0 ? "_" + level : "";
        return ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/icon/" + style.getName() + suffix + ".png");
    }

    public static ResourceLocation getBendingTabTexture(UUID bendingId) {
        return BENDING_TABS.computeIfAbsent(bendingId, id -> {
            String name = BendingStyles.getName(id);
            return ResourceLocation.fromNamespaceAndPath(
                    Avatar.MODID,
                    "textures/gui/tab/" + (name != null ? name.toLowerCase() : "airbending") + ".png"
            );
        });
    }

    public static ResourceLocation getBendingBackgroundTexture(UUID bendingId) {
        return BENDING_BACKGROUNDS.computeIfAbsent(bendingId, id -> {
            String name = BendingStyles.getName(id);
            return ResourceLocation.fromNamespaceAndPath(
                    Avatar.MODID,
                    "textures/gui/background/" + (name != null ? name.toLowerCase() : "airbending") + ".png"
            );
        });
    }

    public static ResourceLocation getChiTexture(UUID bendingId) {
        BendingStyle style = BendingStyles.get(bendingId);
        String name = style != null ? style.getName().toLowerCase() : "airbending";
        return ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/chi/chi_" + name + ".png");
    }

    public static float getBendingBackgroundWidth(UUID bendingId) {
        return 1280.0F;
    }

    public static float getBendingBackgroundHeight(UUID bendingId) {
        return 720.0F;
    }

    private static ResourceLocation[] createBlockBreakTextures() {
        ResourceLocation[] arr = new ResourceLocation[10];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_" + i + ".png");
        }
        return arr;
    }
}
