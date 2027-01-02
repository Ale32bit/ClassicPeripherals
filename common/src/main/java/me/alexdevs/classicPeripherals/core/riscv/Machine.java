package me.alexdevs.classicPeripherals.core.riscv;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.core.Crypto;
import org.bouncycastle.util.Arrays;

import java.util.HashMap;
import java.util.Optional;
import java.util.stream.IntStream;

public class Machine {
    public static final int MEMORY_SIZE = 1024 * 256;
    private final CPU cpu = new CPU(this);
    protected final HashMap<Integer, SystemCall> systemCalls = new HashMap<>();
    protected final Memory memory = new Memory(0, MEMORY_SIZE);
    private boolean halted = false;
    private Trap trap = null;
    private boolean paused = false;

    public static Machine deserialize(State state) {
        var machine = new Machine();
        machine.apply(state);
        return machine;
    }

    public boolean run(int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (paused) {
                return true;
            }

            if (halted) {
                return false;
            }

            try {
                cpu.step();
            } catch (Trap trap) {
                halt(trap);
                return false;
            } catch (RuntimeException e) {
                ClassicPeripherals.LOGGER.error("RISC-V runtime exception caught", e);
                halt(new Trap(Trap.Cause.HARDWARE_ERROR, cpu.pc));
                return false;
            }
        }

        return !halted;
    }

    public State serialize() {
        var memory = Arrays.clone(this.memory.backing());
        var registers = IntStream.of(cpu.registers.raw()).boxed().toList();
        var floatRegisters = IntStream.of(cpu.floatRegisters.raw()).boxed().toList();

        var trapCause = 0;
        var trapValue = 0;

        if (trap != null) {
            trapCause = trap.cause.code;
            trapValue = trap.value;
        }

        return new State(
                Crypto.encodeBase64(memory),
                registers,
                floatRegisters,
                cpu.csr.raw(),
                cpu.pc,
                paused,
                halted,
                trapCause, trapValue);
    }

    public void apply(State state) {
        memory.restore(Crypto.decodeBase64Buffer(state.memory()));
        cpu.pc = state.pc();
        var registers = cpu.registers.raw();
        for (var i = 0; i < state.registers().size(); i++) {
            registers[i] = state.registers().get(i);
        }
        var floatRegisters = cpu.floatRegisters.raw();
        for (var i = 0; i < state.floatRegisters().size(); i++) {
            floatRegisters[i] = state.floatRegisters().get(i);
        }
        cpu.csr.raw(state.fcsr());
        paused = state.paused();
        halted = state.halted();
        if (state.halted()) {
            trap = new Trap(Trap.Cause.fromCode(state.trapCause()), state.trapValue());
        }
    }

    public void setCall(int code, SystemCall callback) {
        systemCalls.put(code, callback);
    }

    public Memory memory() {
        return memory;
    }

    public CPU cpu() {
        return cpu;
    }

    public void halt(Trap trap) {
        halted = true;
        this.trap = trap;
    }

    public boolean isHalted() {
        return halted;
    }

    public boolean isPaused() {
        return paused;
    }

    public void pause() {
        paused = true;
    }

    public void resume() {
        paused = false;
    }

    public Optional<Trap> getTrap() {
        return Optional.ofNullable(trap);
    }

    public void loadFirmware(byte[] firmware) {
        try {
            memory.write(0, firmware, 0, Math.min(firmware.length, MEMORY_SIZE));
        } catch (Trap trap) {
            halt(trap);
        }
    }
}
