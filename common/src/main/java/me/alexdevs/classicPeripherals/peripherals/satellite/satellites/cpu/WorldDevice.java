package me.alexdevs.classicPeripherals.peripherals.satellite.satellites.cpu;

import me.alexdevs.classicPeripherals.core.orbit.OrbitDevice;
import me.alexdevs.classicPeripherals.core.orbit.OrbitFunction;
import me.alexdevs.classicPeripherals.core.orbit.OrbitSystem;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.peripherals.satellite.satellites.CpuSatellite;

public class WorldDevice extends OrbitDevice {
    private final CpuSatellite satellite;
    public WorldDevice(CpuSatellite satellite, int deviceId, OrbitSystem machine) {
        super("world", deviceId, machine);
        this.satellite = satellite;
    }

    @OrbitFunction(1)
    private int getWorldTime(Machine machine, int[] args) {
        return (int)satellite.getLevel().getDayTime();
    }

    @OrbitFunction(2)
    private int getX(Machine machine, int[] args) {
        return satellite.getBlockPos().getX();
    }

    @OrbitFunction(3)
    private int getY(Machine machine, int[] args) {
        return satellite.getBlockPos().getY();
    }

    @OrbitFunction(4)
    private int getZ(Machine machine, int[] args) {
        return satellite.getBlockPos().getZ();
    }
}
