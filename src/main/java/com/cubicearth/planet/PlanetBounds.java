package com.cubicearth.planet;

import java.util.Locale;

/**
 * Axis-aligned box describing the playable cube in world coordinates.
 *
 * <p>The horizontal footprint is centred on the world origin, so the X and Z ranges are
 * symmetric around 0. The vertical range starts at the world's bottom build height. Vanilla
 * dimensions cannot be taller than the build limit, so the effective height is
 * {@code min(configured Y, world height)}.
 */
public record PlanetBounds(double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {

    /** The six faces of the cube. */
    public enum Face {
        WEST("west"),
        EAST("east"),
        NORTH("north"),
        SOUTH("south"),
        BOTTOM("bottom"),
        TOP("top");

        private final String label;

        Face(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public static PlanetBounds of(PlanetDimensions dims, int worldBottomY, int worldTopY) {
        if (worldTopY <= worldBottomY) {
            throw new IllegalArgumentException("World height is invalid: " + worldBottomY + ".." + worldTopY);
        }
        int effectiveHeight = Math.min(dims.y(), worldTopY - worldBottomY);
        double halfX = dims.x() / 2.0;
        double halfZ = dims.z() / 2.0;
        return new PlanetBounds(-halfX, halfX, worldBottomY, worldBottomY + effectiveHeight, -halfZ, halfZ);
    }

    public boolean contains(double x, double y, double z) {
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    /** Signed distance from the point to a face; negative means the point is beyond that face. */
    public double distanceToFace(Face face, double x, double y, double z) {
        return switch (face) {
            case WEST -> x - minX;
            case EAST -> maxX - x;
            case NORTH -> z - minZ;
            case SOUTH -> maxZ - z;
            case BOTTOM -> y - minY;
            case TOP -> maxY - y;
        };
    }

    /** The face closest to the given point. */
    public Face nearestFace(double x, double y, double z) {
        Face best = Face.WEST;
        double bestDistance = Double.MAX_VALUE;
        for (Face face : Face.values()) {
            double distance = distanceToFace(face, x, y, z);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = face;
            }
        }
        return best;
    }

    /** The coordinate value of the plane that forms the given face. */
    public double faceCoordinate(Face face) {
        return switch (face) {
            case WEST -> minX;
            case EAST -> maxX;
            case NORTH -> minZ;
            case SOUTH -> maxZ;
            case BOTTOM -> minY;
            case TOP -> maxY;
        };
    }

    /** Clamps a value into [lo, hi]. Requires lo <= hi. */
    public static double clamp(double value, double lo, double hi) {
        if (value < lo) {
            return lo;
        }
        if (value > hi) {
            return hi;
        }
        return value;
    }

    public String describe() {
        return String.format(Locale.ROOT, "X [%.0f, %.0f]  Y [%.0f, %.0f]  Z [%.0f, %.0f]",
                minX, maxX, minY, maxY, minZ, maxZ);
    }
}
