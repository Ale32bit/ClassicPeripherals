package me.alexdevs.classicPeripherals.core.riscv;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MachineTest {
    @Test
    void preservesProgramCounterAndFloatingPointStatusAcrossSaveAndRestore() {
        var machine = new Machine();
        machine.cpu().setPc(0x120);
        machine.cpu().csr.accrueFlags(CSRFile.NX);

        var state = machine.serialize();
        assertEquals(0x120, state.pc());
        assertEquals(CSRFile.NX, state.fcsr());

        var restored = Machine.deserialize(state);
        assertEquals(0x120, restored.cpu().pc);
        assertEquals(CSRFile.NX, restored.cpu().csr.raw());
    }
}
