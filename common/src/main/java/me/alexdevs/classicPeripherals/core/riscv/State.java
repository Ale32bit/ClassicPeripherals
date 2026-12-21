package me.alexdevs.classicPeripherals.core.riscv;

import java.util.List;

public record State(String memory, List<Integer> registers, int pc, boolean paused, boolean halted, int trapCause,
                    int trapValue) {
}
