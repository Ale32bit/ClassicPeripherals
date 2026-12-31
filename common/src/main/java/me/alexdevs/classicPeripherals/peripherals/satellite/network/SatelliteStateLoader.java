package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import me.alexdevs.classicPeripherals.ClassicPeripherals;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

import static me.alexdevs.classicPeripherals.ClassicPeripherals.LOGGER;

public class SatelliteStateLoader {
    public static final String STATE_PATH = "state";

    public static Path getStateDirectory(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT)
                .resolve(ClassicPeripherals.MOD_ID)
                .resolve(STATE_PATH);
    }

    public static void saveState(Satellite satellite) {
        var directory = getStateDirectory(satellite.getLevel().getServer());
        var file = directory.resolve(satellite.getUUID() + ".dat");

        var json = DataComponentPatch.CODEC.encodeStart(
                        JsonOps.INSTANCE, satellite.components.asPatch())
                .getOrThrow();

        try {
            Files.createDirectories(directory);

            try (var fileOut = Files.newOutputStream(file); var deflatedOut = new DeflaterOutputStream(fileOut)) {
                deflatedOut.write(json.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            LOGGER.error("Could not save satellite state for {}", satellite.getUUID(), e);
        }
    }

    public static void loadState(Satellite satellite) {
        var directory = getStateDirectory(satellite.getLevel().getServer());
        var datFile = directory.resolve(satellite.uuid + ".dat");
        var jsonFile = directory.resolve(satellite.uuid + ".json");

        try {
            if (Files.exists(datFile)) {
                try (var fileInput = Files.newInputStream(datFile);
                     var inf = new InflaterInputStream(fileInput);
                     var reader = new InputStreamReader(inf, StandardCharsets.UTF_8)) {
                    applyState(satellite, reader);
                }
            } else if (Files.exists(jsonFile)) {
                try (var reader = Files.newBufferedReader(jsonFile, StandardCharsets.UTF_8)) {
                    applyState(satellite, reader);
                }
                Files.delete(jsonFile);
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Could not load satellite state for {}", satellite.uuid, e);
        }
    }

    private static void applyState(Satellite satellite, Reader reader) {
        var json = JsonParser.parseReader(reader);

        DataComponentPatch.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error(
                        "Could not decode satellite state for {}: {}",
                        satellite.uuid,
                        error))
                .ifPresent(satellite.components::applyPatch);
    }
}
