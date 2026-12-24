package me.alexdevs.classicPeripherals.core.riscv;

/**
 * RV32I instructions. Here lies all the logic.
 * Implemented extensions: M, F, Zicsr
 */
public class Instructions {
    public enum InstructionFormat {
        R, // register-register
        I, // immediate
        S, // store
        B, // branch
        U, // upper immediate
        J, // unconditional jump
        R4, // fused multiply-add
    }

    private static int getImmediate(InstructionFormat format, int inst) {
        return switch (format) {
            case I -> inst >> 20;
            case S -> ((inst >> 25) << 5) | ((inst >>> 7) & 0x1F);
            case B -> ((inst >> 31) << 12) // :sob:
                    | (((inst >>> 7) & 0x1) << 11) | (((inst >>> 25) & 0x3F) << 5) | (((inst >>> 8) & 0xF) << 1);
            case U -> inst & 0xFF_FF_F0_00;
            case J ->
                    ((inst >> 31) << 20) | (inst & 0xFF000) | (((inst >>> 20) & 0x1) << 11) | (((inst >>> 21) & 0x3FF) << 1);
            case R, R4 -> 0;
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
            // float arithmetic operations, sign injection, conversions, comparisons, classification, bit moves
            case 0b101_0011 -> opfloat(cpu, inst, nextPc, InstructionFormat.R);
            // memory load
            case 0b000_0011 -> load(cpu, inst, nextPc, InstructionFormat.I);
            // memory store
            case 0b010_0011 -> store(cpu, inst, nextPc, InstructionFormat.S);
            // float load
            case 0b000_0111 -> loadFloat(cpu, inst, nextPc, InstructionFormat.I);
            // store float
            case 0b010_0111 -> storeFloat(cpu, inst, nextPc, InstructionFormat.S);
            // float fused multiply-add
            case 0b100_0011, 0b100_0111, 0b100_1011, 0b100_1111 -> floatFma(cpu, inst, nextPc, InstructionFormat.R4);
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

    // float arithmetic operations, sign injection, conversions, comparisons, classification, bit moves
    public static int opfloat(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        if (inst.fmt != 0) {
            throw illegal(inst.raw);
        }

        if (inst.funct5 == 0b11000) { // fcvt.w - float to word
            var r1 = cpu.floatRegisters.get(inst.rs1);
            var result = switch (inst.rs2) {
                case 0 -> { // fcvt.w.s
                    var value = roundToInt(r1, cpu, inst);
                    if (Float.isNaN(r1) || value > Integer.MAX_VALUE) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                        yield Integer.MAX_VALUE;
                    }
                    if (value < Integer.MIN_VALUE) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                        yield Integer.MIN_VALUE;
                    }
                    if (!Float.isNaN(r1) && !Float.isInfinite(r1) && r1 != Math.floor(r1)) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                    }
                    yield (int) value;
                }
                case 1 -> { // fcvt.wu.s
                    var value = roundToInt(r1, cpu, inst);  // long
                    if (Float.isNaN(r1) || value > 0xFFFFFFFFL) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                        yield -1;
                    }
                    if (value < 0) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                        yield 0;
                    }
                    if (!Float.isNaN(r1) && !Float.isInfinite(r1) && r1 != Math.floor(r1)) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                    }
                    yield (int) value;
                }
                default -> throw illegal(inst.raw);
            };

            cpu.registers.set(inst.rd, result);
        } else if (inst.funct5 == 0b10100) { // comparisons
            var r1 = cpu.floatRegisters.get(inst.rs1);
            var r2 = cpu.floatRegisters.get(inst.rs2);

            // NV: sNaN for all comparisons, any NaN for flt/fle
            if (isSignalingNaN(r1) || isSignalingNaN(r2)
                    || ((inst.funct3 == 0b001 || inst.funct3 == 0b000) && (Float.isNaN(r1) || Float.isNaN(r2)))) {
                cpu.csr.accrueFlags(CSRFile.NV);
            }

            var value = switch (inst.funct3) {
                case 0b010 -> r1 == r2;// feq.s
                case 0b001 -> r1 < r2; // flt.s
                case 0b000 -> r1 <= r2; // fle.s
                default -> throw illegal(inst.raw);
            };

            cpu.registers.set(inst.rd, value);
        } else if (inst.funct5 == 0b11100) { // fclass.s
            if (inst.rs2 != 0 || inst.funct3 != 0b001) {
                throw illegal(inst.raw);
            }
            var result = classify(inst, cpu);
            cpu.registers.set(inst.rd, result);
        } else {
            var r1 = cpu.floatRegisters.get(inst.rs1);
            var r2 = cpu.floatRegisters.get(inst.rs2);

            float value = switch (inst.funct5) {
                case 0b00000 -> { // fadd.s
                    if (isSignalingNaN(r1) || isSignalingNaN(r2)) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                    }

                    double exact = (double) r1 + (double) r2;
                    if (Double.isNaN(exact) && !Float.isNaN(r1) && !Float.isNaN(r2)) {
                        cpu.csr.accrueFlags(CSRFile.NV); // ∞ + (-∞)
                    }

                    float result = roundToFloat(exact, cpu, inst);
                    if (Float.isInfinite(result) && !Float.isInfinite(r1) && !Float.isInfinite(r2)) {
                        cpu.csr.accrueFlags(CSRFile.OF | CSRFile.NX);
                    } else if ((double) (float) exact != exact && !Float.isNaN(result) && !Float.isInfinite(result)) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                        if (isSubnormal(result)) {
                            cpu.csr.accrueFlags(CSRFile.UF);
                        }
                    }

                    yield result;
                }
                case 0b00001 -> { // fsub.s
                    if (isSignalingNaN(r1) || isSignalingNaN(r2)) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                    }

                    double exact = (double) r1 - (double) r2;
                    if (Double.isNaN(exact) && !Float.isNaN(r1) && !Float.isNaN(r2)) {
                        cpu.csr.accrueFlags(CSRFile.NV); // ∞ - ∞
                    }

                    float result = roundToFloat(exact, cpu, inst);
                    if (Float.isInfinite(result) && !Float.isInfinite(r1) && !Float.isInfinite(r2)) {
                        cpu.csr.accrueFlags(CSRFile.OF | CSRFile.NX);
                    } else if ((double) (float) exact != exact && !Float.isNaN(result) && !Float.isInfinite(result)) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                        if (isSubnormal(result)) {
                            cpu.csr.accrueFlags(CSRFile.UF);
                        }
                    }

                    yield result;
                }
                case 0b00010 -> { // fmul.s
                    if (isSignalingNaN(r1) || isSignalingNaN(r2)) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                    }

                    double exact = (double) r1 * (double) r2;
                    if (Double.isNaN(exact) && !Float.isNaN(r1) && !Float.isNaN(r2)) {
                        cpu.csr.accrueFlags(CSRFile.NV); // 0 * ∞
                    }

                    float result = roundToFloat(exact, cpu, inst);
                    if (Float.isInfinite(result) && !Float.isInfinite(r1) && !Float.isInfinite(r2)) {
                        cpu.csr.accrueFlags(CSRFile.OF | CSRFile.NX);
                    } else if ((double) (float) exact != exact && !Float.isNaN(result) && !Float.isInfinite(result)) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                        if (isSubnormal(result)) {
                            cpu.csr.accrueFlags(CSRFile.UF);
                        }
                    }

                    yield result;
                }
                case 0b00011 -> { // fdiv.s
                    if (isSignalingNaN(r1) || isSignalingNaN(r2)
                            || (r1 == 0.0f && r2 == 0.0f)
                            || (Float.isInfinite(r1) && Float.isInfinite(r2))) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                    }

                    if (r2 == 0.0f && !Float.isNaN(r1) && r1 != 0.0f && !Float.isInfinite(r1)) {
                        cpu.csr.accrueFlags(CSRFile.DZ);
                    }

                    double exact = (double) r1 / (double) r2;
                    float result = roundToFloat(exact, cpu, inst);
                    if (Float.isInfinite(result) && !Float.isInfinite(r1) && !Float.isInfinite(r2) && r2 != 0.0f) {
                        cpu.csr.accrueFlags(CSRFile.OF | CSRFile.NX);
                    } else if ((double) (float) exact != exact && !Float.isNaN(result) && !Float.isInfinite(result)) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                        if (isSubnormal(result)) {
                            cpu.csr.accrueFlags(CSRFile.UF);
                        }
                    }

                    yield result;
                }
                case 0b01011 -> { // fsqrt.s
                    if (inst.rs2 != 0) {
                        throw illegal(inst.raw);
                    }

                    if (isSignalingNaN(r1) || r1 < 0.0f) {
                        cpu.csr.accrueFlags(CSRFile.NV);
                    }

                    double exact = Math.sqrt((double) r1);
                    float result = roundToFloat(exact, cpu, inst);
                    if ((double) (float) exact != exact && !Float.isNaN(result) && !Float.isInfinite(result)) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                    }

                    yield result;
                }
                case 0b00100 -> switch (inst.funct3) {
                    case 0b000 -> Math.copySign(r1, r2); // fsgnj.s
                    case 0b001 -> -Math.copySign(r1, r2); // fsgnjn.s
                    case 0b010 ->
                            Float.intBitsToFloat(Float.floatToRawIntBits(r1) ^ (Float.floatToRawIntBits(r2) & 0x80000000)); // fsgnjx.s
                    default -> throw illegal(inst.raw);
                };
                case 0b11010 -> { // fcvt.s - word to float
                    double exact;
                    if (inst.rs2 == 0) {
                        exact = cpu.registers.get(inst.rs1); // fcvt.s.w
                    } else if (inst.rs2 == 1) {
                        exact = Integer.toUnsignedLong(cpu.registers.get(inst.rs1)); // fcvt.s.wu
                    } else {
                        throw illegal(inst.raw);
                    }

                    float result = roundToFloat(exact, cpu, inst);
                    if ((double) (float) exact != exact) {
                        cpu.csr.accrueFlags(CSRFile.NX);
                    }

                    yield result;
                }
                case 0b00101 -> switch (inst.funct3) {
                    case 0 -> { // fmin.s
                        if (isSignalingNaN(r1) || isSignalingNaN(r2)) {
                            cpu.csr.accrueFlags(CSRFile.NV);
                        }
                        if (Float.isNaN(r1)) {
                            yield r2;
                        } else if (Float.isNaN(r2)) {
                            yield r1;
                        }
                        yield Math.min(r1, r2);
                    }
                    case 1 -> { // fmax.s
                        if (isSignalingNaN(r1) || isSignalingNaN(r2)) {
                            cpu.csr.accrueFlags(CSRFile.NV);
                        }
                        if (Float.isNaN(r1)) {
                            yield r2;
                        } else if (Float.isNaN(r2)) {
                            yield r1;
                        }
                        yield Math.max(r1, r2);
                    }
                    default -> throw illegal(inst.raw);
                };
                default -> throw illegal(inst.raw);
            };

            cpu.floatRegisters.set(inst.rd, value);
        }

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

    // flw load float into float register
    public static int loadFloat(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        if (inst.funct3 != 0b010) {
            throw illegal(inst.raw);
        }

        var immediate = getImmediate(format, inst.raw);
        var r1 = cpu.registers.get(inst.rs1);
        var address = r1 + immediate;
        assertAlign(address, 3, Trap.Cause.LOAD_MISALIGNED);
        var value = cpu.machine.memory.load32(address);
        cpu.floatRegisters.setRaw(inst.rd, value);

        return nextPc;
    }

    // fsw store float register
    public static int storeFloat(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        if (inst.funct3 != 0b010) {
            throw illegal(inst.raw);
        }

        var immediate = getImmediate(format, inst.raw);
        var r1 = cpu.registers.get(inst.rs1);
        var address = r1 + immediate;
        assertAlign(address, 3, Trap.Cause.STORE_MISALIGNED);
        var r2 = cpu.floatRegisters.getRaw(inst.rs2);
        cpu.machine.memory.store32(address, r2);

        return nextPc;
    }

    // float fused multiply-add
    public static int floatFma(CPU cpu, Instruction inst, int nextPc, InstructionFormat format) throws Trap {
        if (inst.fmt != 0) {
            throw illegal(inst.raw);
        }

        var r1 = cpu.floatRegisters.get(inst.rs1);
        var r2 = cpu.floatRegisters.get(inst.rs2);
        var r3 = cpu.floatRegisters.get(inst.rs3);

        var op = inst.opcode & 0b1111;
        var result = switch (op) {
            case 0b0011 -> fmaRounded(r1, r2, r3, false, false, cpu, inst); // fmadd.s
            case 0b0111 -> fmaRounded(r1, r2, r3, false, true, cpu, inst); // fmsub.s
            case 0b1011 -> fmaRounded(r1, r2, r3, true, false, cpu, inst); // fnmsub.s
            case 0b1111 -> fmaRounded(r1, r2, r3, true, true, cpu, inst); // fnmadd.s
            default -> throw illegal(inst.raw);
        };

        cpu.floatRegisters.set(inst.rd, result);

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
        var immediate = getImmediate(format, inst.raw) & 0xFFF;
        if (inst.funct3 == 0) {
            if (inst.rd != 0 || inst.rs1 != 0) {
                throw illegal(inst.raw);
            }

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
                case 0b11 -> { // csrrc / csrrci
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

    private static long roundToInt(float value, CPU cpu, Instruction inst) throws Trap {
        var mode = inst.funct3;
        if (mode == 0b111) {
            mode = cpu.csr.getFrm();
        }

        var floor = Math.floor(value);
        var diff = value - floor; // fract in [0, 1)

        return switch (mode) {
            case 0b000 -> { // RNE
                if (diff < 0.5) {
                    yield (long) floor;
                } else if (diff > 0.5) {
                    yield (long) Math.ceil(value);
                }
                yield floor % 2 == 0 ? (long) floor : (long) Math.ceil(value);
            }
            case 0b001 -> (long) value; // RTZ
            case 0b010 -> (long) floor; // RDN
            case 0b011 -> (long) Math.ceil(value); // RUP
            case 0b100 -> { // RMM
                if (diff < 0.5) {
                    yield (long) floor;
                } else if (diff > 0.5) {
                    yield (long) Math.ceil(value);
                }
                yield value > 0 ? (long) Math.ceil(value) : (long) floor;
            }
            default -> throw illegal(inst.raw);
        };
    }

    private static int classify(Instruction inst, CPU cpu) {
        // 0 negative infinity -- infinity = exponent FF and mantissa 0
        // 1 negative normal number
        // 2 negative subnormal number -- not zero, too small to represent...???
        // 3 negative zero
        // 4 positive zero
        // 5 positive subnormal number
        // 6 positive normal number
        // 7 positive infinity
        // 8 signaling NaN
        // 9 quiet NaN

        var value = cpu.floatRegisters.getRaw(inst.rs1);

        var negative = value >>> 31 == 1;
        var exponent = (value >> 23) & 0xFF;
        var mantissa = value & 0x7FFFFF;
        var quiet = ((value >>> 22) & 1) == 1;

        if (exponent == 0xFF) {
            if (mantissa == 0) { // infinity
                return negative ? 1 : 1 << 7;
            } else { // NaN
                return quiet ? 1 << 9 : 1 << 8;
            }
        } else if (exponent == 0) {
            if (mantissa == 0) { // zero
                return negative ? 1 << 3 : 1 << 4;
            } else { // subnormal
                return negative ? 1 << 2 : 1 << 5;
            }
        }

        return negative ? 1 << 1 : 1 << 6;
    }

    private static float fmaRounded(float a, float b, float c, boolean nab, boolean nc, CPU cpu, Instruction inst) throws Trap {
        if (isSignalingNaN(a) || isSignalingNaN(b) || isSignalingNaN(c)) {
            cpu.csr.accrueFlags(CSRFile.NV);
        }
        if (Float.isNaN(a) || Float.isNaN(b) || Float.isNaN(c)) {
            return Float.NaN;
        }

        var product = (double) a * (double) b;
        product = nab ? -product : product;
        var addend = nc ? (double) -c : (double) c;
        double exact = product + addend;

        if (Double.isNaN(exact)) {
            cpu.csr.accrueFlags(CSRFile.NV); // 0*∞, ∞-∞, etc.
            return Float.NaN;
        }

        float result = roundToFloat(exact, cpu, inst);

        if (Float.isInfinite(result) && !Float.isInfinite(a) && !Float.isInfinite(b) && !Float.isInfinite(c)) {
            cpu.csr.accrueFlags(CSRFile.OF | CSRFile.NX);
        } else if ((double) (float) exact != exact && !Float.isNaN(result) && !Float.isInfinite(result)) {
            cpu.csr.accrueFlags(CSRFile.NX);
            if (isSubnormal(result)) {
                cpu.csr.accrueFlags(CSRFile.UF);
            }
        }

        return result;
    }

    private static float roundToFloat(double exact, CPU cpu, Instruction inst) throws Trap {
        var mode = inst.funct3;
        if (mode == 0b111) {
            mode = cpu.csr.getFrm();
        }

        var rne = (float) exact; // java does RNE
        if ((double) rne == exact || mode == 0b000) {
            return rne;
        }

        if (mode == 0b100) { // RMM
            long mantissa = Double.doubleToRawLongBits(exact) & 0x000FFFFFFFFFFFFFL;
            var isTie = (mantissa & 0x1FFFFFFFL) == 0x10000000L;

            if (isTie) {
                if (exact > 0) {
                    return rne < exact ? Math.nextUp(rne) : rne;
                } else {
                    return rne > exact ? Math.nextDown(rne) : rne;
                }
            }
            return rne;
        }

        var positive = exact > 0;
        var roundedDown = rne < exact;

        return switch (mode) {
            case 0b001 -> { // RTZ
                if (positive) {
                    yield roundedDown ? rne : Math.nextDown(rne);
                } else {
                    yield roundedDown ? Math.nextUp(rne) : rne;
                }
            }
            case 0b010 -> roundedDown ? rne : Math.nextDown(rne); // RDN
            case 0b011 -> roundedDown ? Math.nextUp(rne) : rne; // RUP
            default -> throw illegal(inst.raw);
        };
    }

    private static boolean isSignalingNaN(float value) {
        var raw = Float.floatToRawIntBits(value);
        var exp = (raw >>> 23) & 0xFF;
        var mantissa = raw & 0x7FFFFF;
        var quiet = (raw >>> 22) & 1;
        return exp == 0xFF && mantissa != 0 && quiet == 0;
    }

    private static boolean isSubnormal(float value) {
        var raw = Float.floatToRawIntBits(value);
        var exp = (raw >>> 23) & 0xFF;
        var mantissa = raw & 0x7FFFFF;
        return exp == 0 && mantissa != 0;
    }

    /**
     * Shortcut to return illegal instruction trap
     */
    public static Trap illegal(int address) {
        return new Trap(Trap.Cause.ILLEGAL_INSN, address);
    }

    public record Instruction(int opcode, int rd, int funct3, int rs1, int rs2, int funct7, int raw, int fmt, int rs3,
                              int funct5) {
        public static Instruction of(int inst) {
            var opcode = inst & 0x7F;
            var rd = (inst >>> 7) & 0x1F;
            var funct3 = (inst >>> 12) & 0x7;
            var rs1 = (inst >>> 15) & 0x1F;
            var rs2 = (inst >>> 20) & 0x1F;
            var funct7 = (inst >>> 25);
            var fmt = (inst >>> 25) & 0x3; // R type for float operations
            var rs3 = (inst >>> 27) & 0x1F; // R4 type
            var funct5 = (inst >>> 27) & 0x1F; // R type for floats, this is from funct7, but without fmt

            return new Instruction(opcode, rd, funct3, rs1, rs2, funct7, inst, fmt, rs3, funct5);
        }
    }
}
