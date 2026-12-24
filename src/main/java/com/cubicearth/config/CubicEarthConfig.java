package com.cubicearth.config;

import com.cubicearth.planet.PlanetDimensions;
import com.cubicearth.planet.PlanetSize;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * User configuration stored as {@code config/cubic-earth.json}.
 *
 * <p>Planet geometry ({@code planetSize}, {@code customDimensions}) is read only when a new world is
 * created; the chosen values are then stored in the world. The {@code boundary} section applies to
 * every world immediately.
 */
public final class CubicEarthConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("cubicearth/config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int MIN_BUFFER = 0;
    public static final int MAX_BUFFER = 64;
    public static final int MIN_WARNING_DISTANCE = 8;
    public static final int MAX_WARNING_DISTANCE = 1024;

    public int configVersion = 1;
    /** One of SMALL, MEDIUM, BIG, REALLY_BIG, ULTRA or CUSTOM. */
    public String planetSize = PlanetSize.MEDIUM.name();
    public Dimensions customDimensions = new Dimensions();
    public Boundary boundary = new Boundary();

    public static final class Dimensions {
        public int x = 4096;
        public int y = 4096;
        public int z = 4096;
    }

    public static final class Boundary {
        /** Turns the boundary enforcement on or off for all worlds that have a planet. */
        public boolean enabled = true;
        /** Blocks between the true face and the position entities are pushed back to. */
        public int buffer = 4;
        /** Distance from a face at which players start receiving edge warnings. */
        public int warningDistance = 48;
        /** Shows a faint particle wall on the nearby face. */
        public boolean showParticles = true;
    }

    public static CubicEarthConfig loadOrCreate(Path path) {
        boolean existed = Files.exists(path);
        CubicEarthConfig config = existed ? read(path) : null;
        if (config == null) {
            config = new CubicEarthConfig();
        }
        for (String warning : config.sanitize()) {
            LOGGER.warn("Invalid config value, using default: {}", warning);
        }
        if (!existed) {
            write(path, config);
        }
        return config;
    }

    private static CubicEarthConfig read(Path path) {
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            CubicEarthConfig config = GSON.fromJson(json, CubicEarthConfig.class);
            if (config == null) {
                LOGGER.error("{} is empty; using defaults", path);
            }
            return config;
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Could not read {}; using defaults for this session", path, e);
            return null;
        }
    }

    private static void write(Path path, CubicEarthConfig config) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("Could not write default config to {}", path, e);
        }
    }

    /** Replaces invalid values with defaults. Returns a description of every change made. */
    public java.util.List<String> sanitize() {
        java.util.List<String> changes = new java.util.ArrayList<>();
        if (PlanetSize.parse(planetSize).isEmpty()) {
            changes.add("planetSize '" + planetSize + "' is not SMALL, MEDIUM, BIG, REALLY_BIG, ULTRA or CUSTOM; using MEDIUM");
            planetSize = PlanetSize.MEDIUM.name();
        }
        if (customDimensions == null) {
            customDimensions = new Dimensions();
        }
        java.util.Optional<String> dimError = PlanetDimensions.validationError(
                customDimensions.x, customDimensions.y, customDimensions.z);
        if (dimError.isPresent()) {
            changes.add("customDimensions: " + dimError.get() + "; using 4096 x 4096 x 4096");
            customDimensions = new Dimensions();
        }
        if (boundary == null) {
            boundary = new Boundary();
        }
        if (boundary.buffer < MIN_BUFFER || boundary.buffer > MAX_BUFFER) {
            changes.add("boundary.buffer must be between " + MIN_BUFFER + " and " + MAX_BUFFER + "; using 4");
            boundary.buffer = 4;
        }
        if (boundary.warningDistance < MIN_WARNING_DISTANCE || boundary.warningDistance > MAX_WARNING_DISTANCE) {
            changes.add("boundary.warningDistance must be between " + MIN_WARNING_DISTANCE + " and "
                    + MAX_WARNING_DISTANCE + "; using 48");
            boundary.warningDistance = 48;
        }
        return changes;
    }

    /** The planet size chosen in the config. Only used when a new world is created. */
    public PlanetSize resolveSize() {
        return PlanetSize.parse(planetSize).orElse(PlanetSize.MEDIUM);
    }

    /** Dimensions for a new world: the preset cube, or the custom values for {@link PlanetSize#CUSTOM}. */
    public PlanetDimensions resolveDimensions() {
        PlanetSize size = resolveSize();
        if (size == PlanetSize.CUSTOM) {
            return new PlanetDimensions(customDimensions.x, customDimensions.y, customDimensions.z);
        }
        return PlanetDimensions.cube(size.span());
    }
}
