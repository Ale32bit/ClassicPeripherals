package me.alexdevs.classicPeripherals.peripherals.satellite.satellites.cpu;

import me.alexdevs.classicPeripherals.core.orbit.OrbitDevice;
import me.alexdevs.classicPeripherals.core.orbit.OrbitFunction;
import me.alexdevs.classicPeripherals.core.orbit.OrbitSystem;
import me.alexdevs.classicPeripherals.core.orbit.Utils;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.core.riscv.Trap;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.MessageData;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteDevice;
import me.alexdevs.classicPeripherals.peripherals.satellite.satellites.CpuSatellite;

import java.nio.charset.StandardCharsets;

public class CpuSatelliteDevice extends OrbitDevice {
    private final CpuSatellite satellite;

    public CpuSatelliteDevice(CpuSatellite satellite, int deviceId, OrbitSystem machine) {
        super("satellite", deviceId, machine);
        this.satellite = satellite;
    }

    // send(int index, int length): int - Broadcast a message and return the number of bytes sent
    // The buffer is read from memory at index for length bytes.
    @OrbitFunction(1)
    private int send(Machine machine, int[] args) throws Trap {
        var bufferStart = args[0];
        var length = args[1];
        var recipientType = args[2];
        var deviceType = SatelliteDevice.SatelliteDeviceType.getById(recipientType);
        if (deviceType == null) {
            deviceType = SatelliteDevice.SatelliteDeviceType.DISH;
        }

        var buffer = machine.memory().read(bufferStart, length);
        var message = Utils.fstring(buffer);

        satellite.broadcast(new MessageData(satellite, message, deviceType));

        return buffer.length;
    }

    // receive(int index, int length): int - Receive a message and return the number of bytes received
    // The buffer is written in memory starting from index for length bytes
    @OrbitFunction(2)
    private int receive(Machine machine, int[] args) throws Trap {
        var bufferStart = args[0];
        var length = args[1];

        var data = satellite.getDataQueue().poll();
        if (data == null) {
            return 0;
        }

        var message = data.message();
        var buffer = message.getBytes(StandardCharsets.ISO_8859_1);
        var bufferSize = Math.min(length, buffer.length);
        machine.memory().write(bufferStart, buffer, 0, bufferSize);

        return bufferSize;
    }

    // available(): int - Get the number of incoming messages
    @OrbitFunction(3)
    private int available(Machine machine, int[] args) {
        return satellite.getDataQueue().size();
    }

    // size(): int - Get the size of the next incoming message
    @OrbitFunction(4)
    private int size(Machine machine, int[] args) {
        var data = satellite.getDataQueue().peek();
        if (data == null) {
            return 0;
        }
        return data.message().getBytes(StandardCharsets.ISO_8859_1).length;
    }

    // sourceType(): int - Get the source type of the next incoming message.
    @OrbitFunction(5)
    private int sourceType(Machine machine, int[] args) {
        var data = satellite.getDataQueue().peek();
        if (data == null) {
            return 0;
        }

        return data.source().getDeviceType().id;
    }

    // setChannel(int channel): int - Set sat channel. from 0 to 65535
    @OrbitFunction(6)
    private int setChannel(Machine machine, int[] args) throws Trap {
        var channel = args[0];
        if (channel < 0 || channel > 0xFFFF) {
            throw new Trap(Trap.Cause.ECALL_M, 0);
        }

        satellite.setChannel(channel);

        return 0;
    }

    // getChannel(): int - Get sat channel
    @OrbitFunction(7)
    private int getChannel(Machine machine, int[] args) {
        return satellite.getChannel();
    }

    @OrbitFunction(8)
    private int getDistance(Machine machine, int[] args) {
        var data = satellite.getDataQueue().peek();
        if (data == null) {
            return Float.floatToRawIntBits(0);
        }

        var dist = data.source().getPosition().distanceTo(satellite.getPosition());

        return Float.floatToRawIntBits((float) dist);
    }

    @OrbitFunction(9)
    private int destroy(Machine machine, int[] args) {
        satellite.destroy(this.satellite, false);
        machine.halt(new Trap(Trap.Cause.ECALL_M, 0));
        return 0;
    }
}
