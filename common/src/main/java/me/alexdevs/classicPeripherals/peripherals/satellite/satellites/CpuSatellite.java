package me.alexdevs.classicPeripherals.peripherals.satellite.satellites;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.UUID;

public class CpuSatellite extends Satellite {
    protected Machine machine = null;

    public CpuSatellite(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level) {
        super(ModRegistry.Satellites.CPU.get(), network, uuid, position, level);
    }

    @Override
    public void tick(ServerLevel level) {
        if (machine != null) {
            machine.run(ClassicPeripherals.CONFIG.satelliteCpuCycles / 20);
        } else {
            loadCpu();
        }
    }
    public void loadCpu() {
        if (machine == null) {
            machine = new Machine();
        }
    }
}
