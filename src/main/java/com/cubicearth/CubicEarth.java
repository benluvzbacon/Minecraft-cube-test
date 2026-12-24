package com.cubicearth;

import com.cubicearth.boundary.BoundaryEnforcer;
import com.cubicearth.command.CubicEarthCommand;
import com.cubicearth.config.CubicEarthConfig;
import com.cubicearth.planet.PlanetManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CubicEarth implements ModInitializer {
    public static final String MOD_ID = "cubicearth";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static volatile CubicEarthConfig config = new CubicEarthConfig();

    public static CubicEarthConfig config() {
        return config;
    }

    @Override
    public void onInitialize() {
        config = CubicEarthConfig.loadOrCreate(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"));

        ServerLifecycleEvents.SERVER_STARTED.register(PlanetManager::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> PlanetManager.onServerStopping());
        ServerTickEvents.END_WORLD_TICK.register(BoundaryEnforcer::onWorldTick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                CubicEarthCommand.register(dispatcher));

        LOGGER.info("Cubic Earth initialised");
    }
}
