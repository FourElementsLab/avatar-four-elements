package com.crowsofwar.avatar.bending.bending;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

public final class BendingStyles {
    private static final List<BendingStyle> STYLES = new ArrayList<>();
    private static final Map<UUID, BendingStyle> BY_ID = new HashMap<>();
    private static final Map<String, BendingStyle> BY_NAME = new HashMap<>();
    private static final Map<UUID, Byte> NETWORK_ID_BY_STYLE = new HashMap<>();
    private static final Map<Byte, UUID> STYLE_BY_NETWORK_ID = new HashMap<>();
    private static byte nextNetworkId = 1;

    private BendingStyles() {
    }

    public static void register(BendingStyle style) {
        if (BY_ID.containsKey(style.getId())) {
            return;
        }
        STYLES.add(style);
        BY_ID.put(style.getId(), style);
        BY_NAME.put(style.getName().toLowerCase(), style);
        byte netId = nextNetworkId++;
        NETWORK_ID_BY_STYLE.put(style.getId(), netId);
        STYLE_BY_NETWORK_ID.put(netId, style.getId());
        style.registerAbilities();
    }

    @Nullable
    public static BendingStyle get(@Nullable UUID id) {
        return id == null ? null : BY_ID.get(id);
    }

    @Nullable
    public static BendingStyle get(String name) {
        return name == null ? null : BY_NAME.get(name.toLowerCase());
    }

    @Nullable
    public static BendingStyle get(byte networkId) {
        return get(STYLE_BY_NETWORK_ID.get(networkId));
    }

    public static boolean has(UUID id) {
        return BY_ID.containsKey(id);
    }

    @Nullable
    public static String getName(UUID id) {
        BendingStyle style = get(id);
        return style != null ? style.getName() : null;
    }

    public static byte getNetworkId(UUID id) {
        return NETWORK_ID_BY_STYLE.getOrDefault(id, (byte) 0);
    }

    public static List<BendingStyle> all() {
        return Collections.unmodifiableList(STYLES);
    }

    public static List<UUID> allIds() {
        return STYLES.stream().map(BendingStyle::getId).toList();
    }

    public static List<UUID> allMainIds() {
        return STYLES.stream().filter(BendingStyle::isParentBending).map(BendingStyle::getId).toList();
    }
}
