package me.alexdevs.classicPeripherals.api;

import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import java.util.UUID;

public class SatelliteType<T extends Satellite> {
    private final Factory<T> factory;
    private final boolean canReceive;
    private final boolean supportsFirmware;
    public SatelliteType(Factory<T> factory, boolean canReceive, boolean supportsFirmware) {
        this.factory = factory;
        this.canReceive = canReceive;
        this.supportsFirmware = supportsFirmware;
    }

    public boolean canReceive() {
        return canReceive;
    }

    public boolean supportsFirmware() {
        return supportsFirmware;
    }

    @Override
    public String toString() {
        return "SatelliteType{" +
                "canReceive=" + canReceive +
                ", supportsFirmware=" + supportsFirmware +
                '}';
    }

    public ResourceLocation getId() {
        return ModRegistries.SATELLITES.getKey(this);
    }

    public Satellite build(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level) {
        return factory.create(network, uuid, position, level);
    }

    @FunctionalInterface
    public interface Factory<T extends Satellite> {
        T create(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level);
    }
}
