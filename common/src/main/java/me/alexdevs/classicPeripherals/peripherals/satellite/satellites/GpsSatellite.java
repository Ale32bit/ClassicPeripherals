package me.alexdevs.classicPeripherals.peripherals.satellite.satellites;

import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.MessageData;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.UUID;

public class GpsSatellite extends Satellite {
    public GpsSatellite(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level) {
        super(ModRegistry.Satellites.GPS, network, uuid, position, level);
    }

    @Override
    public void tick(ServerLevel level) {
        var gameTime = level.getGameTime();
        // every 20 ticks (1 second) broadcast GPS coordinates of the satellite.
        if (gameTime % 20 == 0) {
            broadcast(new MessageData(this, serializeBlockPos(), SatelliteDeviceType.DISH));
        }
    }

    private String serializeBlockPos() {
        return String.format("%d;%d;%d", position.getX(), position.getY(), position.getZ());
    }

    @Override
    public double getTickTime() {
        return 0d;
    }
}
