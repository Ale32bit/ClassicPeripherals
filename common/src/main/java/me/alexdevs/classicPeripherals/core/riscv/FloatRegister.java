package me.alexdevs.classicPeripherals.core.riscv;

import java.util.Arrays;

public class FloatRegister {
    private final int[] registers = new int[32];

    public float get(int index) {
        return Float.intBitsToFloat(registers[index]);
    }

    public void set(int index, float value) {
        registers[index] = Float.floatToRawIntBits(value);
    }

    public int getRaw(int index) {
        return registers[index];
    }

    public void setRaw(int index, int value) {
        registers[index] = value;
    }

    public void set(int index, boolean value) {
        set(index, value ? 1f : 0f);
    }

    public void clear() {
        Arrays.fill(registers, 0);
    }

    public int[] raw() {
        return registers;
    }
}
