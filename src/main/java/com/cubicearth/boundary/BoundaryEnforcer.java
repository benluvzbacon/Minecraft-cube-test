package com.cubicearth.boundary;

import com.cubicearth.CubicEarth;
import com.cubicearth.config.CubicEarthConfig;
import com.cubicearth.planet.PlanetBounds;
import com.cubicearth.planet.PlanetBounds.Face;
import com.cubicearth.planet.PlanetManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Keeps every entity in the Overworld inside the planet cube.
 *
 * <p>Runs once per tick for each world. Only the Overworld is bounded; the Nether and End keep
 * vanilla behaviour.
 *
 * <ul>
 *   <li>Players are teleported back inside the buffer and their velocity is cleared.</li>
 *   <li>Projectiles that leave the cube are discarded, since they cannot be meaningfully repositioned.</li>
 *   <li>Other entities are moved back to the nearest interior position and stop moving outward.</li>
 * </ul>
 */
public final class BoundaryEnforcer {
    static final int ACTIONBAR_INTERVAL_TICKS = 20;
    static final int PARTICLE_INTERVAL_TICKS = 6;
    private static final double PARTICLE_SPREAD = 24.0;
    private static final Vector3f WALL_COLOR = new Vector3f(0.35f, 0.85f, 1.0f);

    private BoundaryEnforcer() {
    }

    public static void onWorldTick(ServerWorld world) {
        PlanetManager.ActivePlanet active = PlanetManager.current();
        if (active == null || !active.enforced()) {
            return;
        }
        if (!World.OVERWORLD.equals(world.getRegistryKey())) {
            return;
        }
        CubicEarthConfig.Boundary settings = CubicEarth.config().boundary;
        if (!settings.enabled) {
            return;
        }

        PlanetBounds bounds = active.bounds();
        double buffer = settings.buffer;
        long time = world.getTime();

        for (Entity entity : world.iterateEntities()) {
            if (entity.isRemoved()) {
                continue;
            }
            double x = entity.getX();
            double y = entity.getY();
            double z = entity.getZ();
            if (!bounds.contains(x, y, z)) {
                enforce(world, entity, bounds, buffer, x, y, z);
            }
            if (entity instanceof ServerPlayerEntity player && !player.isRemoved()) {
                warnPlayer(world, player, bounds, settings, time);
            }
        }
    }

    private static void enforce(ServerWorld world, Entity entity, PlanetBounds bounds, double buffer,
                                double x, double y, double z) {
        if (entity instanceof ProjectileEntity) {
            entity.discard();
            return;
        }
        double nx = PlanetBounds.clamp(x, bounds.minX() + buffer, bounds.maxX() - buffer);
        double ny = PlanetBounds.clamp(y, bounds.minY() + buffer, bounds.maxY() - buffer);
        double nz = PlanetBounds.clamp(z, bounds.minZ() + buffer, bounds.maxZ() - buffer);
        if (entity instanceof ServerPlayerEntity player) {
            player.teleport(world, nx, ny, nz, player.getYaw(), player.getPitch());
        } else {
            entity.setPosition(nx, ny, nz);
        }
        entity.setVelocity(0.0, 0.0, 0.0);
    }

    private static void warnPlayer(ServerWorld world, ServerPlayerEntity player, PlanetBounds bounds,
                                   CubicEarthConfig.Boundary settings, long time) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        Face face = bounds.nearestFace(x, y, z);
        double distance = Math.max(0.0, bounds.distanceToFace(face, x, y, z));
        if (distance > settings.warningDistance) {
            return;
        }

        if (time % ACTIONBAR_INTERVAL_TICKS == 0) {
            player.sendMessage(Text.literal(String.format(Locale.ROOT,
                    "Planet edge: %d blocks to the %s face", (int) Math.floor(distance), face.label())), true);
        }
        if (settings.showParticles && time % PARTICLE_INTERVAL_TICKS == 0) {
            spawnWallParticles(world, bounds, face, x, y, z);
        }
    }

    private static void spawnWallParticles(ServerWorld world, PlanetBounds bounds, Face face,
                                           double px, double py, double pz) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double x = PlanetBounds.clamp(px + (random.nextDouble() * 2.0 - 1.0) * PARTICLE_SPREAD,
                bounds.minX(), bounds.maxX());
        double y = PlanetBounds.clamp(py + (random.nextDouble() * 2.0 - 1.0) * PARTICLE_SPREAD,
                bounds.minY(), bounds.maxY());
        double z = PlanetBounds.clamp(pz + (random.nextDouble() * 2.0 - 1.0) * PARTICLE_SPREAD,
                bounds.minZ(), bounds.maxZ());
        switch (face) {
            case WEST, EAST -> x = bounds.faceCoordinate(face);
            case NORTH, SOUTH -> z = bounds.faceCoordinate(face);
            case BOTTOM, TOP -> y = bounds.faceCoordinate(face);
        }
        world.spawnParticles(new DustParticleEffect(WALL_COLOR, 1.0f), x, y, z, 2, 0.2, 0.2, 0.2, 0.0);
    }
}
