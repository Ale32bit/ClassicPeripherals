package me.alexdevs.classicPeripherals.peripherals.satellite.satellites;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.core.Crypto;
import me.alexdevs.classicPeripherals.core.orbit.OrbitSystem;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.MessageData;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import me.alexdevs.classicPeripherals.peripherals.satellite.satellites.cpu.CpuSatelliteDevice;
import me.alexdevs.classicPeripherals.peripherals.satellite.satellites.cpu.WorldDevice;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Queue;
import java.util.UUID;

public class CpuSatellite extends Satellite {
    protected OrbitSystem machine;
    private int restartTime = 0;

    public CpuSatellite(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level) {
        super(ModRegistry.Satellites.CPU, network, uuid, position, level);

        if (loadMachine()) {
            var timer = get(ModRegistry.DataComponents.TIMER.get());
            if (timer != null) {
                machine.getSystemDevice().setTimer(timer);
            }
        }
    }

    @Override
    public void update(ServerLevel level) {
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

        var ok = machine.run(ClassicPeripherals.CONFIG.satelliteCpuCycles / 20);
        if (!ok) {
            restartTime = 100; // 5 seconds
        }
    }

    @Override
    public void saveState() {
        if (machine != null) {
            set(ModRegistry.DataComponents.CPU_STATE.get(), machine.serialize());
        }

        set(ModRegistry.DataComponents.TIMER.get(), machine.getSystemDevice().getTimer());

        super.saveState();
    }

    @Override
    public Object[] getStatus() {
        if (machine == null) {
            return new Object[]{false};
        }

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
        addDevices();
    }

    @Override
    public void onDataReceived(MessageData data) {
        super.onDataReceived(data);
        if (machine != null) {
            machine.wakeUp(machine.findDevice("satellite"));
        }
    }

    public Queue<MessageData> getDataQueue() {
        return dataQueue;
    }

    public OrbitSystem getMachine() {
        return machine;
    }

    private OrbitSystem createMachine() {
        var firmware = getOrDefault(ModRegistry.DataComponents.FIRMWARE.get(), "");
        var machine = new OrbitSystem();
        machine.loadFirmware(Crypto.decodeBase64Buffer(firmware));
        return machine;
    }

    private boolean loadMachine() {
        if (has(ModRegistry.DataComponents.CPU_STATE.get())) {
            var state = get(ModRegistry.DataComponents.CPU_STATE.get());
            if (state != null) {
                machine = new OrbitSystem();
                machine.apply(state);
                addDevices();
            }
        }

        if (machine == null) {
            restart();
        }

        return true;
    }

    private void addDevices() {
        machine.addDevice((id, machine) -> new CpuSatelliteDevice(this, id, machine));
        machine.addDevice((id, machine) -> new WorldDevice(this, id, machine));
    }
}
