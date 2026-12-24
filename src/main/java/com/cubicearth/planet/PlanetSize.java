package com.cubicearth.planet;

import java.util.Locale;
import java.util.Optional;

/**
 * The selectable planet sizes. Preset sizes are perfect cubes; {@link #CUSTOM} takes its
 * dimensions from the {@code customDimensions} section of the configuration file.
 */
public enum PlanetSize {
    SMALL("Small", 2048,
            "A compact planet. Good for quick exploration and short trips between faces."),
    MEDIUM("Medium", 4096,
            "A balanced planet and the recommended default for most play sessions."),
    BIG("Big", 8192,
            "A large planet with long journeys between the faces."),
    REALLY_BIG("Really Big", 16384,
            "A very large planet. Expect long expeditions across the surface."),
    ULTRA("Ultra", 32768,
            "The maximum planet size. Crossing it on foot takes well over an hour."),
    CUSTOM("Custom", 0,
            "Uses the customDimensions values from the configuration file.");

    /** Approximate sprinting speed of a player on flat ground, in blocks per second. */
    public static final double SPRINT_SPEED_BLOCKS_PER_SECOND = 5.6;

    private final String displayName;
    private final int span;
    private final String description;

    PlanetSize(String displayName, int span, String description) {
        this.displayName = displayName;
        this.span = span;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    /** Edge length of the cube in blocks, or 0 for {@link #CUSTOM}. */
    public int span() {
        return span;
    }

    public String description() {
        return description;
    }

    /** Human-readable estimate of how long it takes to cross the planet edge to edge while sprinting. */
    public String crossingTimeEstimate() {
        if (span == 0) {
            return "depends on custom dimensions";
        }
        double minutes = span / SPRINT_SPEED_BLOCKS_PER_SECOND / 60.0;
        return String.format(Locale.ROOT, "about %.0f min sprinting edge to edge", minutes);
    }

    /** Parses a configuration value such as {@code "MEDIUM"}, {@code "really big"} or {@code "REALLY_BIG"}. */
    public static Optional<PlanetSize> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String key = raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        for (PlanetSize size : values()) {
            if (size.name().equals(key)) {
                return Optional.of(size);
            }
        }
        return Optional.empty();
    }
}
