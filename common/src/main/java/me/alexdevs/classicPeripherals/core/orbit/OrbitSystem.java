package me.alexdevs.classicPeripherals.core.orbit;

import me.alexdevs.classicPeripherals.core.orbit.devices.SystemDevice;
import me.alexdevs.classicPeripherals.core.riscv.CPU;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.core.riscv.Serializer;
import me.alexdevs.classicPeripherals.core.riscv.Trap;
import org.apache.commons.codec.binary.Base64;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Queue;

public class OrbitSystem extends Machine {
    public static OrbitSystem fromState(Serializer.State state) {
        var orbit = new OrbitSystem();

        orbit.memory().restore(Base64.decodeBase64(state.memory()));
        orbit.cpu().setPc(state.pc());
        var registers = orbit.cpu().registers.raw();
        for (var i = 0; i < state.registers().size(); i++) {
            registers[i] = state.registers().get(i);
        }
        if (state.paused()) {
            orbit.pause();
        }
        if (state.halted()) {
            var trap = new Trap(Trap.Cause.fromCode(state.trapCause()), state.trapValue());
            orbit.halt(trap);
        }

        return orbit;
    }

    private final HashMap<Integer, OrbitDevice> devices = new HashMap<>();
    private final Queue<Integer> pendingWakeupId = new LinkedList<>();

    public OrbitSystem() {
        setup();
    }

    private void setup() {
        declareSystemCalls();
        addDevice(SystemDevice::new);
    }

    public void wakeUp(int deviceId) {
        if (isPaused()) {
            cpu().registers.set(CPU.A0, deviceId);
            resume();
        } else {
            pendingWakeupId.offer(deviceId);
        }

    }

    @Override
    public boolean run(int ticks) {
        devices.forEach((id, device) -> device.tick());
        return super.run(ticks);
    }

    public void declareSystemCalls() {
        setCall(0, this::halt); // halt()
        setCall(1, this::poll); // poll(): int
        setCall(2, this::callDevice);
        setCall(3, this::findDevice);
    }

    public void addDevice(DeviceSupplier supplier) {
        var deviceId = devices.size() + 1;
        devices.put(deviceId, supplier.get(deviceId, this));
    }

    /**
     * Return the ID of the device by type.
     *
     * @param type Device type
     * @return ID of the device or 0 if not found
     */
    public int findDevice(String type) {
        for (var device : devices.entrySet()) {
            if (device.getValue().getType().equals(type)) {
                return device.getKey();
            }
        }

        return 0;
    }

    // System calls

    // halt(): void - Stop the machine and restarts later on
    private int halt(Machine machine, int[] args) {
        machine.halt(null);
        return 0;
    }

    // poll(): void - Wait for something to happen
    private int poll(Machine machine, int[] args) {
        if (!pendingWakeupId.isEmpty()) {
            return pendingWakeupId.poll();
        }

        machine.pause();
        return 0; // value is overridden by wakeup
    }

    private int callDevice(Machine machine, int[] args) throws Trap {
        var deviceId = args[0];
        var device = devices.get(deviceId);
        if (device == null) {
            throw new Trap(Trap.Cause.ECALL_M, 0);
        }

        return device.call(machine, args);
    }

    //
    private int findDevice(Machine machine, int[] args) throws Trap {
        int index = args[0];
        int length = args[1];

        var typeBuffer = memory.read(index, length);
        var type = Utils.zstring(typeBuffer);
        return findDevice(type);
    }
}
