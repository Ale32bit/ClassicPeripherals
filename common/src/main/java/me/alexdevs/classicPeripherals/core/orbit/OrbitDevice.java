package me.alexdevs.classicPeripherals.core.orbit;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.core.riscv.SystemCall;
import me.alexdevs.classicPeripherals.core.riscv.Trap;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.HashMap;

public class OrbitDevice {
    private final String type;
    protected final int deviceId;
    protected final OrbitSystem machine;
    private final HashMap<Integer, SystemCall> methods = getOrbitFunctions();

    public OrbitDevice(String type, int deviceId, OrbitSystem machine) {
        this.type = type;
        this.deviceId = deviceId;
        this.machine = machine;
    }

    private HashMap<Integer, SystemCall> getOrbitFunctions() {
        var methods = new HashMap<Integer, SystemCall>();
        var sam = SystemCall.class.getDeclaredMethods()[0];

        Class<?> clazz = this.getClass();
        while (clazz != Object.class) {
            for (final var method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(OrbitFunction.class)) {

                    var annotation = method.getAnnotation(OrbitFunction.class);
                    if (methods.containsKey(annotation.value())) {
                        throw new RuntimeException("Duplicate orbit function index: " + annotation.value());
                    }


                    if (method.getReturnType() == sam.getReturnType() && Arrays.equals(method.getParameterTypes(), sam.getParameterTypes())) {
                        method.setAccessible(true);
                        methods.put(annotation.value(), (machine, args) -> {
                            try {
                                return (int) method.invoke(this, machine, args);
                            } catch (InvocationTargetException e) {
                                var cause = e.getCause();
                                if (cause instanceof Trap trap) {
                                    throw trap;
                                }

                                ClassicPeripherals.LOGGER.error("Error calling orbit function: {}", method.getName(), cause);
                                throw new Trap(Trap.Cause.ECALL_M, -1);

                            } catch (IllegalAccessException e) {
                                throw new RuntimeException(e);
                            }
                        });
                    }
                }
            }

            clazz = clazz.getSuperclass();
        }

        return methods;
    }

    public String getType() {
        return type;
    }

    public void tick() {

    }

    public int call(Machine machine, int[] args) throws Trap {
        var methodIndex = args[1];
        var methodArgs = new int[args.length - 2];
        System.arraycopy(args, 2, methodArgs, 0, methodArgs.length);
        if (methods.containsKey(methodIndex)) {
            return methods.get(methodIndex).call(machine, methodArgs);
        } else {
            throw new Trap(Trap.Cause.ECALL_M, methodIndex);
        }
    }

    @OrbitFunction(0)
    private int getType(Machine machine, int[] args) throws Trap {
        var index = args[0];
        var length = args[1];

        var buffer = Utils.zstring(getType());
        var toWrite = Utils.length(buffer, length);
        machine.memory().write(index, buffer, 0, toWrite);
        return toWrite;
    }
}
