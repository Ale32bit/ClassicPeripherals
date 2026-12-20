package me.alexdevs.classicPeripherals.core.orbit;

@FunctionalInterface
public interface DeviceSupplier {
    OrbitDevice get(int deviceId, OrbitSystem machine);
}
