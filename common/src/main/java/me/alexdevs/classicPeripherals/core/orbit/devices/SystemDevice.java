package me.alexdevs.classicPeripherals.core.orbit.devices;

import me.alexdevs.classicPeripherals.core.orbit.OrbitDevice;
import me.alexdevs.classicPeripherals.core.orbit.OrbitFunction;
import me.alexdevs.classicPeripherals.core.orbit.OrbitSystem;
import me.alexdevs.classicPeripherals.core.riscv.Machine;

import java.util.ArrayList;

public class SystemDevice extends OrbitDevice {
    private int timer = -1;

    public SystemDevice(int id, OrbitSystem machine) {
        super("system", id, machine);
    }

    @Override
    public void tick() {
        if (timer >= 0) {
            if (timer > 0)
                timer--;
            if (timer == 0) {
                machine.wakeUp(deviceId);
                timer--;
            }
        }
    }

    public int getTimer() {
        return timer;
    }

    public void setTimer(int timer) {
        this.timer = timer;
    }

    @OrbitFunction(1)
    private int getTime(Machine machine, int[] args) {
        return (int) System.currentTimeMillis();
    }

    @OrbitFunction(2)
    private int setTimer(Machine machine, int[] args) {
        timer = args[0];
        return 0;
    }

    @OrbitFunction(3)
    private int random(Machine machine, int[] args) {
        var min = args[0];
        var max = args[1];
        return (int) (Math.random() * (max - min) + min);
    }
}
