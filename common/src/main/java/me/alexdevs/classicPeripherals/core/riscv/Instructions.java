package me.alexdevs.classicPeripherals.core.riscv;

/**
 * RV32I instructions. Here lies all the logic.
 * Implemented extensions: M, F (WIP), Zicsr
 */
public class Instructions {
    public enum InstructionFormat {
        R, // reg-reg arithm
        I, // imm arithm, loads and jumps
        S, // stores
        B, // branches
        U, // large imm
        J, // jumps
    }

    private static int getImmediate(InstructionFormat format, int inst) {
        return switch (format) {
            case I -> inst >> 20;
            case S -> ((inst >> 25) << 5) | ((inst >>> 7) & 0x1F);
            case B -> ((inst >> 31) << 12) // :sob:
                    | (((inst >>> 7) & 0x1) << 11)
                    | (((inst >>> 25) & 0x3F) << 5)
                    | (((inst >>> 8) & 0xF) << 1);
            case U -> inst & 0xFF_FF_F0_00;
            case J -> ((inst >> 31) << 20)
                    | (inst & 0xFF000)
                    | (((inst >>> 20) & 0x1) << 11)
                    | (((inst >>> 21) & 0x3FF) << 1);
            case R -> 0;
        };
    }

    private static void assertAlign(int address, int mask, Trap.Cause cause) throws Trap {
        if ((address & mask) != 0) {
            throw new Trap(cause, address);
        }
    }

    public static int execute(CPU cpu, int instruction, int nextPc) throws Trap {
        var inst = Instruction.of(instruction);

        nextPc = switch (inst.opcode) {
            // arithmetic operations
            case 0b011_0011 -> op(cpu, inst, nextPc, InstructionFormat.R);
            // immediate arithmetic operations
            case 0b001_0011 -> opimm(cpu, inst, nextPc, InstructionFormat.I);
            // memory load
            case 0b000_0011 -> load(cpu, inst, nextPc, InstructionFormat.I);
            // memory store
            case 0b010_0011 -> store(cpu, inst, nextPc, InstructionFormat.S);
            // flow control branching
            case 0b110_0011 -> branch(cpu, inst, nextPc, InstructionFormat.B);
            // flow control jump
            case 0b110_1111 -> jal(cpu, inst, nextPc, InstructionFormat.J);
            // flow control jump register
            case 0b110_0111 -> jalr(cpu, inst, nextPc, InstructionFormat.I);
            // add upper imm to PC
            case 0b001_0111 -> auipc(cpu, inst, nextPc, InstructionFormat.U);
            // load upper immediate
            case 0b011_0111 -> lui(cpu, inst, nextPc, InstructionFormat.U);
            // system env (syscalls) and csr instructions
            case 0b111_0011 -> system(cpu, inst, nextPc, InstructionFormat.I);
            // misc memory stuff, no-op because single core
            case 0b000_1111 -> miscmem(cpu, inst, nextPc, InstructionFormat.I);
            default -> throw illegal(inst.raw);
        };

        return nextPc;
    }

    // arithmetic operations
    public static int op(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        var r1 = cpu.registers.get(inst.rs1);
        var r2 = cpu.registers.get(inst.rs2);

        int data;
        if (inst.funct7 == 0b1) {
            // Extension M - Integer multiplication and division
            data = switch (inst.funct3) {
                case 0b000 -> r1 * r2;
                case 0b001 -> (int) ((long) r1 * (long) r2 >> 32);
                case 0b010 -> (int) (((long) r1 * Integer.toUnsignedLong(r2)) >> 32);
                case 0b011 -> (int) ((Integer.toUnsignedLong(r1) * Integer.toUnsignedLong(r2)) >>> 32);
                case 0b100 -> r2 == 0 ? -1 : r1 / r2;
                case 0b101 -> r2 == 0 ? -1 : Integer.divideUnsigned(r1, r2);
                case 0b110 -> r2 == 0 ? r1 : r1 % r2;
                case 0b111 -> r2 == 0 ? r1 : Integer.remainderUnsigned(r1, r2);
                default -> throw illegal(inst.raw);
            };
        } else {
            // Base RV32I integer arithmetic operations
            if (inst.funct7 != 0b0000000 && inst.funct7 != 0b0100000) {
                throw illegal(inst.raw);
            }

            var shamt = r2 & 0b11111;
            var alternate = inst.funct7 == 0b0100000;
            if (alternate && inst.funct3 != 0b000 && inst.funct3 != 0b101) {
                throw illegal(inst.raw);
            }

            data = switch (inst.funct3) {
                case 0b000 -> alternate ? r1 - r2 : r1 + r2;
                case 0b001 -> r1 << shamt;
                case 0b010 -> r1 < r2 ? 1 : 0;
                case 0b011 -> Integer.compareUnsigned(r1, r2) < 0 ? 1 : 0;
                case 0b100 -> r1 ^ r2;
                case 0b101 -> alternate ? r1 >> shamt : r1 >>> shamt;
                case 0b110 -> r1 | r2;
                default -> r1 & r2;
            };

        }
        cpu.registers.set(inst.rd, data);
        return nextPc;
    }

    // immediate arithmetic operations
    public static int opimm(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        var immediate = getImmediate(format, inst.raw);
        var r1 = cpu.registers.get(inst.rs1);

        var shamt = inst.rs2;

        var data = switch (inst.funct3) {
            case 0b000 -> r1 + immediate;
            case 0b010 -> r1 < immediate ? 1 : 0;
            case 0b011 -> Integer.compareUnsigned(r1, immediate) < 0 ? 1 : 0;
            case 0b100 -> r1 ^ immediate;
            case 0b110 -> r1 | immediate;
            case 0b111 -> r1 & immediate;
            case 0b001 -> {
                if (inst.funct7 != 0b0000000) {
                    throw illegal(inst.raw);
                }
                yield r1 << shamt;
            }
            case 0b101 -> switch (inst.funct7) {
                case 0b0000000 -> r1 >>> shamt;
                case 0b0100000 -> r1 >> shamt;
                default -> throw illegal(inst.raw);
            };
            default -> throw illegal(inst.raw);
        };

        cpu.registers.set(inst.rd, data);

        return nextPc;
    }

    // memory load
    public static int load(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        var immediate = getImmediate(format, inst.raw);
        var r1 = cpu.registers.get(inst.rs1);
        var address = r1 + immediate;

        var data = switch (inst.funct3) {
            case 0b000 -> cpu.machine.memory.load8(address);
            case 0b100 -> cpu.machine.memory.load8(address) & 0xFF;
            case 0b001 -> {
                assertAlign(address, 1, Trap.Cause.LOAD_MISALIGNED);
                yield cpu.machine.memory.load16(address);
            }
            case 0b101 -> {
                assertAlign(address, 1, Trap.Cause.LOAD_MISALIGNED);
                yield cpu.machine.memory.load16(address) & 0xFFFF;
            }
            case 0b010 -> {
                assertAlign(address, 3, Trap.Cause.LOAD_MISALIGNED);
                yield cpu.machine.memory.load32(address);
            }
            default -> throw illegal(inst.raw);
        };

        cpu.registers.set(inst.rd, data);
        return nextPc;
    }

    // memory store
    public static int store(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        var immediate = getImmediate(format, inst.raw);
        var address = cpu.registers.get(inst.rs1) + immediate;
        var value = cpu.registers.get(inst.rs2);

        switch (inst.funct3) {
            case 0b000 -> cpu.machine.memory.store8(address, (byte) value);
            case 0b001 -> {
                assertAlign(address, 1, Trap.Cause.STORE_MISALIGNED);
                cpu.machine.memory.store16(address, (short) value);
            }
            case 0b010 -> {
                assertAlign(address, 3, Trap.Cause.STORE_MISALIGNED);
                cpu.machine.memory.store32(address, value);
            }
            default -> throw illegal(inst.raw);
        }

        return nextPc;
    }

    // flow control branching
    public static int branch(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        var immediate = getImmediate(format, inst.raw);
        var target = cpu.pc + immediate;
        var r1 = cpu.registers.get(inst.rs1);
        var r2 = cpu.registers.get(inst.rs2);

        var isTrue = switch (inst.funct3) {
            case 0b000 -> r1 == r2;
            case 0b001 -> r1 != r2;
            case 0b100 -> r1 < r2;
            case 0b101 -> r1 >= r2;
            case 0b110 -> Integer.compareUnsigned(r1, r2) < 0;
            case 0b111 -> Integer.compareUnsigned(r1, r2) >= 0;
            default -> throw illegal(inst.raw);
        };

        if (isTrue) {
            if ((target & 3) != 0) {
                throw new Trap(Trap.Cause.INSN_MISALIGNED, target);
            }
            nextPc = target;
        }

        return nextPc;
    }

    // flow control jump
    public static int jal(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        var immediate = getImmediate(format, inst.raw);
        var target = cpu.pc + immediate;

        if ((target & 3) != 0) {
            throw new Trap(Trap.Cause.INSN_MISALIGNED, target);
        }

        cpu.registers.set(inst.rd, nextPc);
        return target;
    }

    // flow control jump register
    public static int jalr(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        var immediate = getImmediate(format, inst.raw);
        var target = (cpu.registers.get(inst.rs1) + immediate) & ~1;

        if ((target & 3) != 0) {
            throw new Trap(Trap.Cause.INSN_MISALIGNED, target);
        }

        cpu.registers.set(inst.rd, nextPc);
        return target;
    }

    // add upper immediate to PC
    public static int auipc(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) {
        var immediate = getImmediate(format, inst.raw);
        cpu.registers.set(inst.rd, immediate + cpu.pc);
        return nextPc;
    }

    // // load upper immediate
    public static int lui(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) {
        var immediate = getImmediate(format, inst.raw);
        cpu.registers.set(inst.rd, immediate);
        return nextPc;
    }

    // system env call and env break (debugger) and zicsr
    public static int system(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        if (inst.rd != 0 || inst.rs1 != 0) {
            throw illegal(inst.raw);
        }

        var immediate = getImmediate(format, inst.raw);
        if (inst.funct3 == 0) {
            return switch (immediate) {
                case 0 -> { // ecall
                    cpu.pc = nextPc;
                    cpu.ecall();
                    yield cpu.pc;
                }
                case 1 -> throw new Trap(Trap.Cause.BREAKPOINT, 0); // ebreak
                default -> throw illegal(inst.raw);
            };
        } else {
            // Zicsr instructions
            var isImm = (inst.funct3 & 0b100) != 0;
            var operand = isImm ? inst.rs1 : cpu.registers.get(inst.rs1);

            switch (inst.funct3 & 0b11) {
                case 0b01 -> { // csrrw / csrrwi
                    var oldValue = inst.rd != 0 ? cpu.csr.get(immediate) : 0;
                    cpu.csr.set(immediate, operand);
                    cpu.registers.set(inst.rd, oldValue);
                }
                case 0b10 -> { // csrrs / csrrsi
                    var oldValue = cpu.csr.get(immediate);
                    if (inst.rs1 != 0) {
                        cpu.csr.set(immediate, oldValue | operand);
                    }
                    cpu.registers.set(inst.rd, oldValue);
                }
                case 0b11 -> {
                    var oldValue = cpu.csr.get(immediate);
                    if (inst.rs1 != 0) {
                        cpu.csr.set(immediate, oldValue & ~operand);
                    }
                    cpu.registers.set(inst.rd, oldValue);
                }
                default -> throw illegal(inst.raw);
            }
        }

        return nextPc;
    }

    // misc memory stuff, this is usually memory alignment stuff for threading,
    // but this is a single core system
    public static int miscmem(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        switch (inst.funct3) {
            case 0b000:
            case 0b001:
                // no-op
                break;

            default:
                throw illegal(inst.raw);
        }

        return nextPc;
    }

    /**
     * Shortcut to return illegal instruction trap
     */
    public static Trap illegal(int address) {
        return new Trap(Trap.Cause.ILLEGAL_INSN, address);
    }

    public record Instruction(int opcode, int rd, int funct3, int rs1, int rs2, int funct7, int raw) {
        public static Instruction of(int inst) {
            var opcode = inst & 0x7F;
            var rd = (inst >>> 7) & 0x1F;
            var funct3 = (inst >>> 12) & 0x7;
            var rs1 = (inst >>> 15) & 0x1F;
            var rs2 = (inst >>> 20) & 0x1F;
            var funct7 = (inst >>> 25);

            return new Instruction(opcode, rd, funct3, rs1, rs2, funct7, inst);
        }
    }
}
