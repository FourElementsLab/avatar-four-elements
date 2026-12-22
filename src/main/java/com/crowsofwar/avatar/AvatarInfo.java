package com.crowsofwar.avatar;

import com.crowsofwar.avatar.util.SemanticVersion;

public final class AvatarInfo {
    public static final String MOD_ID = Avatar.MODID;
    public static final String MOD_NAME = "Avatar: Four Elements";
    public static final String MC_VERSION = "1.21.1";
    public static final String VERSION = "3.2.0-beta";
    public static final String DOMAIN = MOD_ID + ":";
    public static final SemanticVersion SEMANTIC_VERSION = SemanticVersion.of(VERSION);
    public static final boolean IS_PREVIEW = SEMANTIC_VERSION.isPreRelease();
    public static boolean DEBUG = false;
    public static final boolean IS_DEVELOPMENT = IS_PREVIEW || DEBUG;

    private AvatarInfo() {
    }
}
