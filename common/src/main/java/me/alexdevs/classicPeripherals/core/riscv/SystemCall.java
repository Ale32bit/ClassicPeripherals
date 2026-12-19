package me.alexdevs.classicPeripherals.core.riscv;

@FunctionalInterface
public interface SystemCall {
    int call(Machine engine, int[] args) throws Trap;
}
