package me.alexdevs.classicPeripherals.core.riscv;

// Zicsr
// atm it's just for floating point control
public class CSRFile {
    public static final int NX = 1;
    public static final int UF = 1 << 1;
    public static final int OF = 1 << 2;
    public static final int DZ = 1 << 3;
    public static final int NV = 1 << 4;

    // floating point control and status register,
    // we don't need the entire library of 4096 bytes, RAM is expensive. fuck you sam
    private int fcsr = 0;

    public int get(int index) throws Trap {
        return switch (index) {
            case 1 -> fcsr & 0x1F; // fflags 4:0
            case 2 -> (fcsr >>> 5) & 7; // frm 7:5
            case 3 -> fcsr & 0xFF; // fcsr 7:0
            default -> throw new Trap(Trap.Cause.ILLEGAL_INSN, 0); // who needs a complete zicsr anyway
        };
    }

    public void set(int index, int value) throws Trap {
        this.fcsr = switch (index) {
            case 1 -> (fcsr & ~0x1F) | (value & 0x1F); // fflags
            case 2 -> (fcsr & ~0xE0) | ((value & 7) << 5); // frm
            case 3 -> value & 0xFF; // override
            default -> throw new Trap(Trap.Cause.ILLEGAL_INSN, 0);
        };
    }

    public int raw() {
        return fcsr;
    }

    public void raw(int fcsr) {
        this.fcsr = fcsr;
    }

    public int getFrm() {
        return (fcsr >>> 5) & 7;
    }

    public void accrueFlags(int flags) {
        fcsr |= (flags & 0x1F);
    }
}
