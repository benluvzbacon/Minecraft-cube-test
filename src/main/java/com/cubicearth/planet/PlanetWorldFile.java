package com.cubicearth.planet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Geometry stored inside each world folder ({@code cubicearth-planet.json}).
 *
 * <p>The file is written once when a world is first loaded and is never overwritten by later
 * configuration changes, so a world keeps its size across restarts.
 */
public final class PlanetWorldFile {
    public static final String FILE_NAME = "cubicearth-planet.json";
    public static final int FORMAT_VERSION = 1;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public int formatVersion = FORMAT_VERSION;
    /** Name of a {@link PlanetSize} constant. */
    public String size = PlanetSize.MEDIUM.name();
    public int sizeX;
    public int sizeY;
    public int sizeZ;
    /** True for worlds that already existed before the mod was installed; they are left unbounded. */
    public boolean legacyWorld;

    public PlanetWorldFile() {
        // Required by Gson.
    }

    public static PlanetWorldFile forNewWorld(PlanetSize size, PlanetDimensions dims) {
        PlanetWorldFile file = new PlanetWorldFile();
        file.size = size.name();
        file.sizeX = dims.x();
        file.sizeY = dims.y();
        file.sizeZ = dims.z();
        file.legacyWorld = false;
        return file;
    }

    public static PlanetWorldFile legacy() {
        PlanetWorldFile file = new PlanetWorldFile();
        file.size = "NONE";
        file.legacyWorld = true;
        return file;
    }

    public PlanetDimensions dimensions() {
        return new PlanetDimensions(sizeX, sizeY, sizeZ);
    }

    /** The size enum, or {@link PlanetSize#CUSTOM} when the stored name is unknown. */
    public PlanetSize planetSize() {
        return PlanetSize.parse(size).orElse(PlanetSize.CUSTOM);
    }

    public static PlanetWorldFile read(Path path) throws IOException {
        String json = Files.readString(path, StandardCharsets.UTF_8);
        PlanetWorldFile file;
        try {
            file = GSON.fromJson(json, PlanetWorldFile.class);
        } catch (JsonParseException e) {
            throw new IOException("Corrupt " + FILE_NAME + ": " + e.getMessage(), e);
        }
        if (file == null) {
            throw new IOException("Empty " + FILE_NAME);
        }
        if (file.formatVersion > FORMAT_VERSION) {
            throw new IOException(FILE_NAME + " was written by a newer version of Cubic Earth (format "
                    + file.formatVersion + ")");
        }
        return file;
    }

    /** Writes the file atomically: a temporary file is written first and then moved into place. */
    public void write(Path path) throws IOException {
        Path temp = path.resolveSibling(FILE_NAME + ".tmp");
        Files.writeString(temp, GSON.toJson(this), StandardCharsets.UTF_8);
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
