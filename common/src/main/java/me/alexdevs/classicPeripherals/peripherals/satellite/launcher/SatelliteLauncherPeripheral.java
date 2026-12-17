package me.alexdevs.classicPeripherals.peripherals.satellite.launcher;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IPeripheral;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import me.alexdevs.classicPeripherals.utils.LuaUtils;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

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

    @LuaFunction
    public final String getId() {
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
    public final void setFirmware(String firmware) throws LuaException {
        if (launcher.getSatelliteType().isEmpty() || launcher.getSatelliteType().get().hasFirmware()) {
            throw new LuaException("Satellite does not accept firmware");
        }
        // todo: implement runtime
    }

    @LuaFunction
    public final boolean destroy(String uuid) throws LuaException {
        try {
            var id = UUID.fromString(uuid);
            return launcher.destroy(id);
        } catch (IllegalArgumentException e) {
            throw new LuaException("Could not parse UUID");
        }
    }
}
