package com.crowsofwar.avatar;

import org.slf4j.Logger;

public final class AvatarLog {
    private static Logger log = Avatar.LOGGER;

    private AvatarLog() {
    }

    static void setLogger(Logger logger) {
        log = logger;
    }

    public static void debug(String message) {
        if (AvatarInfo.IS_DEVELOPMENT) {
            log.debug("[Debug] {}", message);
        }
    }

    public static void info(String message) {
        log.info("[Info] {}", message);
    }

    public static void error(String message) {
        log.error("[Error] {}", message);
    }

    public static void error(String message, Throwable throwable) {
        log.error("[Error] {}", message, throwable);
    }

    @Deprecated
    public static void warn(String message) {
        warn(WarningType.UNKNOWN, message);
    }

    public static void warn(WarningType type, String message) {
        log.warn("[Warn/{}] {}", type, message);
        if (type == WarningType.INVALID_CODE) {
            Thread.dumpStack();
        }
    }

    public static void warn(WarningType type, String message, Throwable throwable) {
        log.warn("[Warn/{}] {}", type, message, throwable);
        if (type == WarningType.INVALID_CODE) {
            Thread.dumpStack();
        }
    }

    public static void warnHacking(String username, String message) {
        warn(WarningType.BAD_CLIENT_PACKET, "Player " + username + ": Unexpected data, " + message);
    }

    public enum WarningType {
        UNKNOWN,
        INVALID_SAVE,
        INVALID_CODE,
        BAD_CLIENT_PACKET,
        WEIRD_PACKET,
        CONFIGURATION
    }
}
