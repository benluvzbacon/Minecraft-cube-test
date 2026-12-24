package com.cubicearth.planet;

import java.util.Locale;
import java.util.Optional;

/**
 * Full width (X), height (Y) and length (Z) of a planet in blocks.
 *
 * <p>Horizontal axes must lie in [{@link #MIN_HORIZONTAL}, {@link #MAX_HORIZONTAL}] and vertical in
 * [{@link #MIN_VERTICAL}, {@link #MAX_VERTICAL}]. Every axis must be a multiple of {@link #STEP} so the
 * boundaries always fall on chunk edges.
 */
public record PlanetDimensions(int x, int y, int z) {
    public static final int MIN_HORIZONTAL = 256;
    public static final int MAX_HORIZONTAL = 32768;
    public static final int MIN_VERTICAL = 64;
    public static final int MAX_VERTICAL = 32768;
    public static final int STEP = 16;

    public static PlanetDimensions cube(int span) {
        return new PlanetDimensions(span, span, span);
    }

    /** Returns the first problem with the given dimensions, or empty if they are valid. */
    public static Optional<String> validationError(int x, int y, int z) {
        Optional<String> error = checkAxis("X", x, MIN_HORIZONTAL, MAX_HORIZONTAL);
        if (error.isPresent()) {
            return error;
        }
        error = checkAxis("Y", y, MIN_VERTICAL, MAX_VERTICAL);
        if (error.isPresent()) {
            return error;
        }
        return checkAxis("Z", z, MIN_HORIZONTAL, MAX_HORIZONTAL);
    }

    private static Optional<String> checkAxis(String name, int value, int min, int max) {
        if (value < min || value > max) {
            return Optional.of(String.format(Locale.ROOT, "%s must be between %d and %d (got %d)",
                    name, min, max, value));
        }
        if (value % STEP != 0) {
            return Optional.of(String.format(Locale.ROOT, "%s must be a multiple of %d (got %d)",
                    name, STEP, value));
        }
        return Optional.empty();
    }

    public String describe() {
        return String.format(Locale.ROOT, "%,d x %,d x %,d blocks", x, y, z);
    }
}
