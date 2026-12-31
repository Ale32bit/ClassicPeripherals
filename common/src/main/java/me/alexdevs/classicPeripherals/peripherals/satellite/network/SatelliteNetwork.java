package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.utils.Point2i;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SatelliteNetwork {
    public static final int MAX_CHANNEL = 65535;
    public static final int MIN_CHANNEL = 0;

    private final ConcurrentHashMap<ServerLevel, Set<SatelliteDevice>> levels = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<ServerLevel, SatelliteNetworkStateManager> stateManagers = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<ServerLevel, ConcurrentHashMap<Point2i, Satellite>> satelliteMap = new ConcurrentHashMap<>();

    public void load(MinecraftServer server) {
        for (var level : server.getAllLevels()) {
            var state = getStateManager(level);
            var levelDevices = getDevices(level);

            var stateMap = state.getData();

            stateMap.forEach((pos, satelliteState) -> {
                var satellite = satelliteState.type().build(this, satelliteState.uuid(), satelliteState.pos(), level);
                satellite.setChannel(satelliteState.channel());
                levelDevices.add(satellite);
                getMap(level).put(Point2i.of(satelliteState.pos()), satellite);
            });
        }
    }

    public void saveStates(MinecraftServer server) {
        for (var level : server.getAllLevels()) {
            getLevelSatellites(level).forEach(Satellite::saveState);
        }
    }

    public void addSatellite(SatelliteDevice device) {
        var devices = getDevices(device.getLevel());
        devices.add(device);

        if (device instanceof Satellite sat) {
            var satelliteState = toSatelliteState(sat);
            getMap(device.getLevel()).put(Point2i.of(satelliteState.pos()), sat);
            var stateManager = getStateManager(device.getLevel());
            stateManager.getData().put(satelliteState.pos().atY(0), satelliteState);
            stateManager.setDirty();

            ClassicPeripherals.LOGGER.info("Created satellite {} {} at {}", sat.getType().getId(), sat.getUUID(), satelliteState.pos());
        }
    }

    public void removeSatellite(SatelliteDevice device) {
        var devices = getDevices(device.getLevel());
        devices.remove(device);

        if (device instanceof Satellite sat) {
            var satelliteState = toSatelliteState(sat);
            var map = getMap(device.getLevel());
            map.remove(Point2i.of(satelliteState.pos()));
            var stateManager = getStateManager(device.getLevel());
            stateManager.getData().remove(satelliteState.pos().atY(0));
            stateManager.setDirty();

            ClassicPeripherals.LOGGER.info("Removed satellite {} {} at {}", sat.getType().getId(), sat.getUUID(), satelliteState.pos());
        }
    }

    public Optional<Satellite> getSatellite(ServerLevel level, Point2i pos) {
        var sat = getMap(level).get(pos);
        return Optional.ofNullable(sat);
    }

    public Optional<Satellite> getSatellite(ServerLevel level, UUID id) {
        return getMap(level).values().stream()
                .filter(s -> s.getUUID().equals(id))
                .findFirst();
    }

    public boolean hasSatellite(ServerLevel level, Point2i pos) {
        return getSatellite(level, pos).isPresent();
    }

    public int countChunkSatellites(ServerLevel level, ChunkPos pos) {
        return getChunkSatellites(level, pos).size();
    }

    public List<Satellite> getChunkSatellites(ServerLevel level, ChunkPos pos) {
        var minX = pos.getMinBlockX();
        var minZ = pos.getMinBlockZ();
        var maxX = pos.getMaxBlockX();
        var maxZ = pos.getMaxBlockZ();

        var satellites = new ArrayList<Satellite>();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                var sat = getSatellite(level, new Point2i(x, z));
                sat.ifPresent(satellites::add);
            }
        }

        return satellites;
    }

    public List<Satellite> getSatellitesInRange(ServerLevel level, Point2i pos, int range) {
        var list = new ArrayList<Satellite>();
        for (int x = pos.x() - range; x <= pos.x() + range; x++) {
            for (int z = pos.z() - range; z <= pos.z() + range; z++) {
                var satellite = getSatellite(level, new Point2i(x, z));
                satellite.ifPresent(list::add);
            }
        }

        return list;
    }

    public List<Satellite> getLevelSatellites(ServerLevel level) {
        var map = getMap(level);
        return map.values().stream().toList();
    }

    public void tick(ServerLevel level) {
        var devices = getDevices(level);
        for (SatelliteDevice satellite : devices) {
            if (satellite.shouldTick()) {
                satellite.tick(level);
            }
        }
    }

    public void broadcast(SatelliteDevice source, MessageData data) {
        var channel = source.getChannel();
        var level = source.getLevel();
        var sourcePosition = source.getPosition();
        var sourceRange = source.getRange();
        var devices = getDevices(level);

        var flatSource = flatPosition(sourcePosition);

        if (data.traversed().contains(source)) {
            return;
        }

        data.traversed().add(source);
        data.hops().add(source);

        var receivers = devices.stream()
                .filter(receiver
                        -> receiver.getChannel() == channel // same channel
                        && !receiver.equals(source) // not source
                        && receiver.getDeviceType() == data.target()
                        && !data.traversed().contains(receiver)
                )
                .toList();


        for (var receiver : receivers) {
            var range = Math.max(sourceRange, receiver.getRange());
            if (flatSource.distanceToSqr(flatPosition(receiver.getPosition())) <= range * range) {
                data.traversed().add(receiver);
                receiver.onDataReceived(data);
            }
        }
    }

    private Set<SatelliteDevice> getDevices(@NotNull ServerLevel level) {
        return levels.computeIfAbsent(level, l -> Collections.newSetFromMap(new ConcurrentHashMap<>()));
    }

    private ConcurrentHashMap<Point2i, Satellite> getMap(ServerLevel level) {
        return satelliteMap.computeIfAbsent(level, l -> new ConcurrentHashMap<>());
    }

    private SatelliteNetworkStateManager getStateManager(ServerLevel level) {
        return stateManagers.computeIfAbsent(level, l -> SatelliteNetworkStateManager.getLevelState(level));
    }

    private SatelliteNetworkStateManager.SatelliteState toSatelliteState(Satellite satellite) {
        return new SatelliteNetworkStateManager.SatelliteState(
                satellite.getUUID(),
                satellite.getBlockPos(),
                satellite.getType(),
                satellite.getChannel()
        );
    }

    private static Vec2 flatPosition(Vec3 vec3) {
        return new Vec2((float) vec3.x(), (float) vec3.z());
    }
}
