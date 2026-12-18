package me.alexdevs.classicPeripherals.core.riscv;

import java.util.HashMap;
import java.util.Optional;

public class Machine {
    private final CPU cpu = new CPU(this);
    protected final HashMap<Integer, SystemCall> systemCalls = new HashMap<>();
    protected final Memory memory = new Memory(0, 1024 * 64);
    private boolean halted = false;
    private Trap trap = null;

    public boolean run(int ticks) {
        if (halted) {
            return false;
        }

        for (int i = 0; i < ticks; i++) {
            try {
                cpu.step();
            } catch (Trap trap) {
                halt(trap);
                return false;
            }
        }

        return !halted;
    }

    public void defineSystemCall(int code, SystemCall callback) {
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

    public void resume() {
        halted = false;
        trap = null;
    }

    public Optional<Trap> getTrap() {
        return Optional.ofNullable(trap);
    }

    public void loadFirmware(byte[] firmware) {
        try {
            memory.write(0, firmware, 0, firmware.length);
        } catch (Trap trap) {
            halt(trap);
        }
    }
}
