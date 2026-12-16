package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import java.nio.file.Files;
import java.util.Optional;
import java.util.UUID;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.core.riscv.Serializer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

public class SatelliteLoader {
    public static final String STATE_PATH = "state";
    public static final String FIRMWARE_PATH = "firmware";

    public static Optional<Serializer.State> loadState(ServerLevel level, UUID uuid) {
        var directory = level.getServer().getWorldPath(LevelResource.ROOT)
                .resolve(ClassicPeripherals.MOD_ID)
                .resolve(STATE_PATH);
        
        

        return Optional.empty();
    }

    public static Optional<byte[]> getFirmware(ServerLevel level, UUID uuid) {
        return Optional.empty();
    }
}
