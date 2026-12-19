package me.alexdevs.classicPeripherals.core.riscv;

import org.apache.commons.codec.binary.Base64;
import org.bouncycastle.util.Arrays;

import java.util.List;
import java.util.stream.IntStream;

public class Serializer {
    public record State(String memory, List<Integer> registers, int pc, boolean paused, boolean halted, int trapCause,
                        int trapValue) {
    }

    public static State serialize(Machine machine) {
        var memory = Arrays.clone(machine.memory.backing());
        var registers = IntStream.of(machine.cpu().registers.raw()).boxed().toList();

        var trapCause = 0;
        var trapValue = 0;

        if (machine.getTrap().isPresent()) {
            trapCause = machine.getTrap().get().cause.code;
            trapValue = machine.getTrap().get().value;
        }

        return new State(
                Base64.encodeBase64String(memory),
                registers,
                machine.cpu().pc,
                machine.isPaused(),
                machine.isHalted(),
                trapCause, trapValue);
    }

    public static Machine deserialize(State state) {
        var machine = new Machine();
        machine.memory().restore(Base64.decodeBase64(state.memory));
        machine.cpu().pc = state.pc;
        var registers = machine.cpu().registers.raw();
        for (var i = 0; i < state.registers.size(); i++) {
            registers[i] = state.registers.get(i);
        }
        if (state.paused) {
            machine.pause();
        }
        if (state.halted) {
            var trap = new Trap(Trap.Cause.fromCode(state.trapCause), state.trapValue);
            machine.halt(trap);
        }
        return machine;
    }
}
