package me.alexdevs.classicPeripherals.core.riscv;

public class CPU {
    public final RegisterFile registers = new RegisterFile();
    protected int pc = 0;
    protected Machine machine;

    public CPU(Machine machine) {
        this.machine = machine;
    }

    public void reset(int pc) {
        registers.clear();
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
        var call = registers.get(17);
        var args = new int[]{
                registers.get(10),
                registers.get(11),
                registers.get(12),
                registers.get(13),
                registers.get(14),
                registers.get(15),
        };

        var handler = machine.systemCalls.get(call);

        if (handler == null) {
            registers.set(10, -38); // ENOSYS
            return;
        }

        try {
            registers.set(10, handler.call(this.machine, args));
        } catch (Trap trap) {
            machine.halt(trap);
        }
    }

}
