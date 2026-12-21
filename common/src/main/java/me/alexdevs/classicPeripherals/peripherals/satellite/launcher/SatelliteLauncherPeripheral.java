package me.alexdevs.classicPeripherals.peripherals.satellite.launcher;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IPeripheral;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import me.alexdevs.classicPeripherals.utils.LuaUtils;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public class SatelliteLauncherPeripheral implements IPeripheral {
    private final SatelliteLauncherBlockEntity launcher;

    public SatelliteLauncherPeripheral(SatelliteLauncherBlockEntity launcher) {
        this.launcher = launcher;
    }

    @Override
    public @NonNull String getType() {
        return "satellite_launcher";
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof SatelliteLauncherPeripheral o && launcher == o.launcher;
    }

    @LuaFunction(mainThread = true)
    public final String launch() throws LuaException {
        if (launcher.isReady() != SatelliteLauncherBlockEntity.ReadyResult.READY) {
            throw new LuaException("Satellite launcher is not ready.");
        }

        var uuid = launcher.launch();

        return uuid
                .orElseThrow(() -> new LuaException("Failed to launch satellite."))
                .toString();
    }

    @LuaFunction
    public final MethodResult isReady() {
        var result = launcher.isReady();
        return MethodResult.of(
                result == SatelliteLauncherBlockEntity.ReadyResult.READY,
                result.code
        );
    }

    @LuaFunction("getType")
    public final String getSatelliteType() {
        var mode = launcher.getSatelliteType();
        return mode.map(n -> n.getId().toString()).orElse(null);
    }

    @LuaFunction
    public final void setChannel(int channel) throws LuaException {
        LuaUtils.assertRange(0, channel, SatelliteNetwork.MIN_CHANNEL, SatelliteNetwork.MAX_CHANNEL);
        launcher.setChannel(channel);
    }

    @LuaFunction
    public final int getChannel() {
        return launcher.getChannel();
    }

    @LuaFunction
    public final void flash(String firmware, Optional<String> label) throws LuaException {
        if (firmware.length() > Machine.MEMORY_SIZE) {
            throw new LuaException("Firmware size exceeded");
        }

        if (launcher.getSatelliteType().isEmpty()) {
            throw new LuaException("Satellite not found");
        }

        if (!launcher.getSatelliteType().get().supportsFirmware()) {
            throw new LuaException("Satellite does not accept firmware");
        }

        launcher.flashFirmware(firmware, label.orElse(null));
    }

    @LuaFunction(mainThread = true)
    public final boolean destroy(String uuid) throws LuaException {
        try {
            var id = UUID.fromString(uuid);
            return launcher.destroy(id);
        } catch (IllegalArgumentException e) {
            throw new LuaException("Could not parse UUID");
        }
    }

    @LuaFunction
    public final Object[] getStatus(String uuid) throws LuaException {
        try {
            var id = UUID.fromString(uuid);
            return launcher.getStatus(id);
        } catch (IllegalArgumentException e) {
            throw new LuaException("Could not parse UUID");
        }
    }

    @LuaFunction
    public final boolean update(String uuid, String firmware) throws LuaException {
        if (firmware.length() > Machine.MEMORY_SIZE) {
            throw new LuaException("Firmware size exceeded");
        }

        try {
            var id = UUID.fromString(uuid);
            return launcher.updateFirmware(id, firmware);
        } catch (IllegalArgumentException e) {
            throw new LuaException("Could not parse UUID");
        }
    }

    @LuaFunction(mainThread = true)
    public final void restart(String uuid) throws LuaException {
        try {
            var id = UUID.fromString(uuid);
            launcher.restart(id);
        } catch (IllegalArgumentException e) {
            throw new LuaException("Could not parse UUID");
        }
    }
}
