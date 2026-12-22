package com.crowsofwar.avatar.util;

import java.util.Objects;
import java.util.regex.Pattern;

public class SemanticVersion implements Comparable<SemanticVersion> {
    private static final Pattern VERSION_PATTERN = Pattern.compile(
            "^(?i)[0-9]+\\.[0-9]+\\.[0-9]+($|(-PRE)|(-ALPHA)|(-BETA)|(-RC)|(-RT))($|(\\.[0-9]+))$"
    );

    private final EnumVersionState versionState;
    private final int majorVersion;
    private final int minorVersion;
    private final int patchVersion;
    private final int preReleaseVersion;
    private final String versionString;

    public SemanticVersion(EnumVersionState versionState, int majorVersion, int minorVersion, int patchVersion, int preReleaseVersion) {
        Objects.requireNonNull(versionState);
        if (majorVersion < 0) {
            throw new IllegalArgumentException("Major version is less than zero");
        }
        if (minorVersion < 0) {
            throw new IllegalArgumentException("Minor version is less than zero");
        }
        if (patchVersion < 0) {
            throw new IllegalArgumentException("Patch version is less than zero");
        }
        if (preReleaseVersion < -1) {
            preReleaseVersion = -1;
        }

        this.versionState = versionState;
        this.majorVersion = majorVersion;
        this.minorVersion = minorVersion;
        this.patchVersion = patchVersion;
        this.preReleaseVersion = preReleaseVersion;
        this.versionString = this.buildVersionString();
    }

    public SemanticVersion(EnumVersionState versionState, int majorVersion, int minorVersion, int patchVersion) {
        this(versionState, majorVersion, minorVersion, patchVersion, -1);
    }

    public static SemanticVersion of(String versionString) {
        Objects.requireNonNull(versionString);
        String trimmedVersion = versionString.trim();
        if (!VERSION_PATTERN.matcher(trimmedVersion).matches()) {
            throw new IllegalArgumentException(String.format("The version string \"%s\" doesn't match the specification", trimmedVersion));
        }

        String[] parts = trimmedVersion.split("-");
        String[] mainVersion = parts[0].split("\\.");
        int majorVersion = Integer.parseInt(mainVersion[0]);
        int minorVersion = Integer.parseInt(mainVersion[1]);
        int patchVersion = Integer.parseInt(mainVersion[2]);
        EnumVersionState versionState = EnumVersionState.FULL;
        int preReleaseVersion = -1;

        if (parts.length > 1) {
            String[] parts2 = parts[1].split("\\.");
            String state = parts2[0].replaceAll("-", "");
            if (!state.equalsIgnoreCase("PRE")) {
                versionState = EnumVersionState.valueOf(state.toUpperCase());
            }
            if (parts2.length > 1) {
                preReleaseVersion = Integer.parseInt(parts2[1]);
            }
        }

        return new SemanticVersion(versionState, majorVersion, minorVersion, patchVersion, preReleaseVersion);
    }

    public EnumVersionState getVersionState() {
        return this.versionState;
    }

    public int getMajorVersion() {
        return this.majorVersion;
    }

    public int getMinorVersion() {
        return this.minorVersion;
    }

    public int getPatchVersion() {
        return this.patchVersion;
    }

    public int getPreReleaseVersion() {
        return this.preReleaseVersion;
    }

    public boolean isPreRelease() {
        return this.preReleaseVersion >= 0;
    }

    @Override
    public int compareTo(SemanticVersion comparable) {
        int stateComp = this.versionState.compareTo(comparable.versionState);
        int majorComp = Integer.compare(this.majorVersion, comparable.majorVersion);
        int minorComp = Integer.compare(this.minorVersion, comparable.minorVersion);
        int patchComp = Integer.compare(this.patchVersion, comparable.patchVersion);
        int preReleaseComp = Integer.compare(this.preReleaseVersion, comparable.preReleaseVersion);
        if (this.preReleaseVersion < 0 || comparable.preReleaseVersion < 0) {
            preReleaseComp = -preReleaseComp;
        }

        return stateComp == 0
                ? (majorComp == 0 ? (minorComp == 0 ? (patchComp == 0 ? preReleaseComp : patchComp) : minorComp) : majorComp)
                : stateComp;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.majorVersion, this.minorVersion, this.patchVersion, this.preReleaseVersion, this.versionState);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SemanticVersion other)) {
            return false;
        }
        return this.majorVersion == other.majorVersion
                && this.minorVersion == other.minorVersion
                && this.patchVersion == other.patchVersion
                && this.preReleaseVersion == other.preReleaseVersion
                && this.versionState == other.versionState;
    }

    private String buildVersionString() {
        return String.format(
                "%d.%d.%d%s%s",
                this.majorVersion,
                this.minorVersion,
                this.patchVersion,
                this.versionState == EnumVersionState.FULL ? "" : String.format("-%s", this.versionState.toString().toLowerCase()),
                this.preReleaseVersion >= 0
                        ? String.format("%s.%d", this.versionState == EnumVersionState.FULL ? "-pre" : "", this.preReleaseVersion)
                        : ""
        );
    }

    @Override
    public String toString() {
        return this.versionString;
    }

    public enum EnumVersionState {
        ALPHA,
        BETA,
        RC,
        RT,
        FULL
    }
}
