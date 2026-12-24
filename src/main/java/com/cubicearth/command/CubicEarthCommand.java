package com.cubicearth.command;

import com.cubicearth.planet.PlanetBounds;
import com.cubicearth.planet.PlanetBounds.Face;
import com.cubicearth.planet.PlanetManager;
import com.cubicearth.planet.PlanetWorldFile;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Locale;

/** {@code /cubicearth} - shows the planet size, bounds and the caller's distance to each face. */
public final class CubicEarthCommand {
    private CubicEarthCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("cubicearth")
                .executes(context -> showInfo(context.getSource())));
    }

    private static int showInfo(ServerCommandSource source) {
        PlanetManager.ActivePlanet active = PlanetManager.current();
        if (active == null) {
            source.sendFeedback(() -> Text.literal("Cubic Earth: no planet is loaded."), false);
            return 0;
        }
        PlanetWorldFile file = active.file();
        if (file.legacyWorld || !active.enforced()) {
            source.sendFeedback(() -> Text.literal(
                    "Cubic Earth: this world was created before the mod was installed, so it has no planet boundary."),
                    false);
            return 1;
        }

        PlanetBounds bounds = active.bounds();
        String sizeName = file.planetSize().displayName();
        String dimensions = file.dimensions().describe();
        source.sendFeedback(() -> Text.literal("Cubic Earth planet: " + sizeName + " (" + dimensions + ")"), false);
        source.sendFeedback(() -> Text.literal("Bounds: " + bounds.describe()), false);

        ServerPlayerEntity player = source.getPlayer();
        if (player != null) {
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            StringBuilder line = new StringBuilder("Distance to each face:");
            for (Face face : Face.values()) {
                double distance = bounds.distanceToFace(face, x, y, z);
                line.append(String.format(Locale.ROOT, " %s %.0f,", face.label(), distance));
            }
            String text = line.substring(0, line.length() - 1);
            source.sendFeedback(() -> Text.literal(text), false);
        }
        return 1;
    }
}
