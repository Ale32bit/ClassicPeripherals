package me.alexdevs.classicPeripherals.core.riscv;

import java.util.List;

public record State(String memory, List<Integer> registers, List<Integer> floatRegisters, int fcsr, int pc,
                    boolean paused, boolean halted, int trapCause, int trapValue) {
}
