package com.cubicearth.planet;

import com.cubicearth.CubicEarth;
import com.cubicearth.config.CubicEarthConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.WorldSavePath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Loads or creates the planet geometry for the world that is currently running.
 *
 * <p>Runs on the server thread. Worlds that already have region files when the mod first sees them
 * are marked as legacy and stay unbounded, so existing saves are never cut off unexpectedly.
 */
public final class PlanetManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("cubicearth/planet");

    /** The planet for the running server, or null when none is active. */
    public record ActivePlanet(PlanetWorldFile file, PlanetBounds bounds) {
        /** True when this world has a finite boundary. */
        public boolean enforced() {
            return bounds != null;
        }
    }

    private static volatile ActivePlanet active;

    private PlanetManager() {
    }

    public static ActivePlanet current() {
        return active;
    }

    public static void onServerStarted(MinecraftServer server) {
        active = null;
        Path worldRoot = server.getSavePath(WorldSavePath.ROOT);
        Path file = worldRoot.resolve(PlanetWorldFile.FILE_NAME);
        try {
            PlanetWorldFile data;
            if (Files.exists(file)) {
                data = PlanetWorldFile.read(file);
            } else {
                CubicEarthConfig config = CubicEarth.config();
                boolean legacy = hasExistingRegionData(worldRoot);
                data = legacy
                        ? PlanetWorldFile.legacy()
                        : PlanetWorldFile.forNewWorld(config.resolveSize(), config.resolveDimensions());
                data.write(file);
                if (legacy) {
                    LOGGER.info("Existing world detected; Cubic Earth boundary is not applied to it.");
                } else {
                    LOGGER.info("New planet created: {} ({})", data.planetSize().displayName(),
                            data.dimensions().describe());
                }
            }

            if (data.legacyWorld) {
                active = new ActivePlanet(data, null);
                return;
            }

            PlanetDimensions dims = data.dimensions();
            var error = PlanetDimensions.validationError(dims.x(), dims.y(), dims.z());
            if (error.isPresent()) {
                throw new IOException("Stored planet dimensions are invalid: " + error.get());
            }

            ServerWorld overworld = server.getOverworld();
            PlanetBounds bounds = PlanetBounds.of(dims, overworld.getBottomY(), overworld.getTopY());
            active = new ActivePlanet(data, bounds);
            LOGGER.info("Cubic Earth active: {} planet, bounds {}", data.planetSize().displayName(),
                    bounds.describe());
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Cubic Earth boundary is disabled for this session because planet data could not be loaded", e);
            active = null;
        }
    }

    public static void onServerStopping() {
        active = null;
    }

    /** Region files are only created once chunks have been generated and saved. */
    private static boolean hasExistingRegionData(Path worldRoot) throws IOException {
        Path region = worldRoot.resolve("region");
        if (!Files.isDirectory(region)) {
            return false;
        }
        try (Stream<Path> files = Files.list(region)) {
            return files.anyMatch(p -> p.getFileName().toString().endsWith(".mca"));
        }
    }
}
