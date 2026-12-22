package me.alexdevs.classicPeripherals.core.riscv;

// atm it's just for floating point control
public class CSRFile {
    public static final int NX = 0;
    public static final int UF = 1;
    public static final int OF = 2;
    public static final int DZ = 3;
    public static final int NV = 4;

    // floating point control and status register
    private int fcsr = 0; 
}
