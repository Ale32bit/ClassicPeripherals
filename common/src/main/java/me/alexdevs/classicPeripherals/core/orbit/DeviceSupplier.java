package me.alexdevs.classicPeripherals.core.orbit;

@FunctionalInterface
public interface DeviceSupplier <T extends OrbitDevice> {
    T get(int deviceId, OrbitSystem machine);
}
