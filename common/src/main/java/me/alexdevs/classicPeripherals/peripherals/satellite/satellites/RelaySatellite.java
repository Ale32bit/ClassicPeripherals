package me.alexdevs.classicPeripherals.peripherals.satellite.satellites;

import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.UUID;

public class RelaySatellite extends Satellite {
    public RelaySatellite(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level) {
        super(ModRegistry.Satellites.RELAY, network, uuid, position, level);
    }

    @Override
    public void tick(ServerLevel level) {
        while (!dataQueue.isEmpty()) {
            var data = dataQueue.poll();
            broadcast(data);
        }
    }

    @Override
    public double getTickTime() {
        return 0d;
    }
}
