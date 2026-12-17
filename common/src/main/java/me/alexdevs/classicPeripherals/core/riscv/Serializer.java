package me.alexdevs.classicPeripherals.core.riscv;

import org.bouncycastle.util.Arrays;
import org.bouncycastle.util.encoders.Base64;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;

public class Serializer {
    public record State(byte[] memory, int[] registers, int pc, boolean halted, @Nullable Trap trap) {
        public String toJson() {
            var gson = new GsonBuilder()
                    .disableHtmlEscaping()
                    .create();

            var obj = new JsonObject();
            obj.addProperty("memory", Base64.toBase64String(memory));
            var regs = new JsonArray(registers.length);
            for (int i = 0; i < registers.length; i++) {
                regs.add(registers[i]);
            }
            obj.add("registers", regs);
            obj.addProperty("pc", pc);
            obj.addProperty("halted", halted);
            obj.addProperty("trapCause", trap != null ? trap.cause.code : null);
            obj.addProperty("trapValue", trap != null ? trap.value : null);

            return gson.toJson(obj);
        }

        public static State fromJson(String json) {
            var obj = (JsonObject) JsonParser.parseString(json);
            var regsObj = obj.getAsJsonArray("registers");
            var regs = new int[regsObj.size()];

            for (var i = 0; i < regsObj.size(); i++) {
                regs[i] = regsObj.get(i).getAsInt();
            }

            var trapCause = obj.get("trapCause");
            var trapValue = obj.get("trapValue");
            Trap trap = trapCause != null && trapValue != null
                    ? new Trap(Trap.Cause.fromCode(trapCause.getAsInt()), trapValue.getAsInt())
                    : null;

            return new State(
                    Base64.decode(obj.get("memory").getAsString()),
                    regs,
                    obj.get("pc").getAsInt(),
                    obj.get("halted").getAsBoolean(),
                    trap);
        }
    }

    public static State serialize(Machine machine) {
        var memory = Arrays.clone(machine.memory.backing());
        var registers = Arrays.clone(machine.cpu().registers.raw());

        return new State(
                memory,
                registers,
                machine.cpu().pc,
                machine.isHalted(),
                machine.getTrap().orElse(null));
    }

    public static Machine deserialize(State state) {
        var machine = new Machine();
        machine.memory().restore(state.memory);
        machine.cpu().pc = state.pc;
        var registers = machine.cpu().registers.raw();
        for (var i = 0; i < state.registers.length; i++) {
            registers[i] = state.registers[i];
        }
        if (state.halted) {
            machine.halt(state.trap);
        }
        return machine;
    }
}
