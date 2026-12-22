package me.alexdevs.classicPeripherals.core.riscv;

public class CPU {
    public static final int A0 = 10;
    public static final int A1 = 11;
    public static final int A2 = 12;
    public static final int A3 = 13;
    public static final int A4 = 14;
    public static final int A5 = 15;
    public static final int A6 = 16;
    public static final int A7 = 17;

    public final RegisterFile registers = new RegisterFile();
    public final FloatRegister floatRegisters = new FloatRegister();
    public final CSRFile csr = new CSRFile();

    protected int pc = 0;
    protected Machine machine;

    public CPU(Machine machine) {
        this.machine = machine;
    }

    public void reset(int pc) {
        registers.clear();
        this.pc = pc;
    }

    public void setPc(int pc) {
        this.pc = pc;
    }

    public void step() throws Trap {
        if ((pc & 3) != 0) {
            throw new Trap(Trap.Cause.INSN_MISALIGNED, pc);
        }

        var instruction = machine.memory.fetch32(pc);
        pc = Instructions.execute(this, instruction, pc + 4);
    }

    protected void ecall() {
        var call = registers.get(A7);
        var args = new int[] {
                registers.get(A0),
                registers.get(A1),
                registers.get(A2),
                registers.get(A3),
                registers.get(A4),
                registers.get(A5),
        };

        var handler = machine.systemCalls.get(call);

        if (handler == null) {
            registers.set(A0, -38); // ENOSYS
            return;
        }

        try {
            registers.set(A0, handler.call(this.machine, args));
        } catch (Trap trap) {
            machine.halt(trap);
        }
    }

}
