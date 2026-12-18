package me.alexdevs.classicPeripherals.peripherals.satellite.satellites;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.core.riscv.Serializer;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.bouncycastle.util.encoders.Base64;

import java.util.UUID;

public class CpuSatellite extends Satellite {
    protected Machine machine;
    protected long timeTaken;

    private int restartTime = 0;

    public CpuSatellite(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level) {
        super(ModRegistry.Satellites.CPU.get(), network, uuid, position, level);
    }

    @Override
    public void tick(ServerLevel level) {
        if (machine == null && !loadMachine()) {
            return;
        }

        if (machine.isHalted()) {
            if (restartTime > 0) {
                restartTime--;
                return;
            }

            restart();
        }

        var startTime = System.nanoTime();
        var ok = machine.run(ClassicPeripherals.CONFIG.satelliteCpuCycles / 20);
        var endTime = System.nanoTime();
        timeTaken = endTime - startTime;
        if (!ok) {
            restartTime = 100; // 5 seconds
        }
    }

    @Override
    public void saveState() {
        if (machine != null) {
            set(ModRegistry.DataComponents.CPU_STATE.get(), Serializer.serialize(machine));
        }

        super.saveState();
    }

    @Override
    public Object[] getStatus() {
        if (machine.isHalted()) {
            var trap = machine.getTrap();
            return trap
                    .map(value -> new Object[]{false, value.cause.name, value.value})
                    .orElseGet(() -> new Object[]{false});
        }

        return new Object[]{!machine.isHalted()};
    }

    @Override
    public void restart() {
        machine = createMachine();
    }

    private Machine createMachine() {
        var firmware = getOrDefault(ModRegistry.DataComponents.FIRMWARE.get(), "");
        var machine = new Machine();
        machine.loadFirmware(Base64.decode(firmware));
        return machine;
    }

    private boolean loadMachine() {
        if (has(ModRegistry.DataComponents.CPU_STATE.get())) {
            var state = get(ModRegistry.DataComponents.CPU_STATE.get());
            if (state != null) {
                machine = Serializer.deserialize(state);
            }
        }

        if (machine == null) {
            machine = createMachine();
        }

        return true;
    }
}
