package me.alexdevs.classicPeripherals.peripherals.satellite.satellites;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.core.riscv.Serializer;
import me.alexdevs.classicPeripherals.core.riscv.Trap;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteDevice;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.bouncycastle.util.encoders.Base64;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class CpuSatellite extends Satellite {
    protected Machine machine;
    protected long timeTaken;
    private int restartTime = 0;
    private int sleepTime = 0;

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

        if (sleepTime >= 0) {
            if (sleepTime == 0) {
                machine.resume();
            }
            sleepTime--;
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
        declareSystemCalls();
    }

    @Override
    public void onDataReceived(MessageData data) {
        super.onDataReceived(data);
        machine.resume();
    }

    public Machine getMachine() {
        return machine;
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
                declareSystemCalls();
            }
        }

        if (machine == null) {
            machine = createMachine();
        }

        return true;
    }

    private void declareSystemCalls() {
        machine.setCall(0, this::halt); // halt()
        machine.setCall(1, this::poll); // poll(): int
        machine.setCall(2, this::sleep); // sleep(ticks)
        machine.setCall(3, this::time); // time(): int
        machine.setCall(4, this::random); // random(): int
        machine.setCall(5, this::send); // send(address, length)
        machine.setCall(6, this::receive); // receive(address, length): int
        machine.setCall(7, this::available); // available(): int
        machine.setCall(8, this::size); // size(): int
        machine.setCall(9, this::setChannel); // setChannel(channel)
        machine.setCall(10, this::getChannel); // getChannel(): int
        machine.setCall(11, this::sourceType); // sourceType(): int
    }

    // Syscalls

    // halt(): void - Stop the machine and restarts later on
    private int halt(Machine machine, int[] args) {
        machine.halt(null);
        return 0;
    }

    // poll(): void - Wait for something to happen
    // todo: add a return value to represent the source of the wake up
    private int poll(Machine machine, int[] args) {
        machine.pause();
        return 0;
    }

    // sleep(int ticks): void - Sleep for n world ticks
    private int sleep(Machine machine, int[] args) {
        sleepTime = args[0];
        return 0;
    }

    // time(): int - Get the world time
    private int time(Machine machine, int[] args) {
        return (int) getLevel().getDayTime();
    }

    // random(): int - Get a random positive int value
    private int random(Machine machine, int[] args) {
        return (int) (Math.random() * Integer.MAX_VALUE);
    }

    // send(int index, int length): int - Broadcast a message and return the number of bytes sent
    // The buffer is read from memory at index for length bytes.
    private int send(Machine machine, int[] args) throws Trap {
        var bufferStart = args[0];
        var length = args[1];

        var buffer = machine.memory().read(bufferStart, length);
        var message = new String(buffer, StandardCharsets.ISO_8859_1);

        broadcast(message);

        return buffer.length;
    }

    // receive(int index, int length): int - Receive a message and return the number of bytes received
    // The buffer is written in memory starting from index for length bytes
    private int receive(Machine machine, int[] args) throws Trap {
        var bufferStart = args[0];
        var length = args[1];

        var data = dataQueue.poll();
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
    private int available(Machine machine, int[] args) {
        return dataQueue.size();
    }

    // size(): int - Get the size of the next incoming message
    private int size(Machine machine, int[] args) {
        var data = dataQueue.peek();
        if (data == null) {
            return 0;
        }
        return data.message().getBytes(StandardCharsets.ISO_8859_1).length;
    }

    // sourceType(): int - Get the source type of the next incoming message.
    // 0 = sat; 1 = dish
    private int sourceType(Machine machine, int[] args) {
        var data = dataQueue.peek();
        if (data == null) {
            return 0;
        }

        return data.source().getDeviceType().id;
    }

    // setChannel(int channel): int - Set sat channel. from 0 to 65535
    private int setChannel(Machine machine, int[] args) throws Trap {
        var channel = args[0];
        if (channel < 0 || channel > 0xFFFF) {
            throw new Trap(Trap.Cause.ECALL_M, 0);
        }

        setChannel(channel);

        return 0;
    }

    // getChannel(): int - Get sat channel
    private int getChannel(Machine machine, int[] args) {
        return getChannel();
    }
}
