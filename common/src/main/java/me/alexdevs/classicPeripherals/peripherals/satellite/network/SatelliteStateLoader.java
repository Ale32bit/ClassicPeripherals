package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.internal.Streams;
import com.google.gson.stream.JsonWriter;
import com.mojang.serialization.JsonOps;
import me.alexdevs.classicPeripherals.ClassicPeripherals;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;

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
        var file = directory.resolve(satellite.getUUID() + ".json").toFile();

        var json = DataComponentPatch.CODEC.encodeStart(JsonOps.INSTANCE, satellite.components.asPatch())
                .getOrThrow();

        file.getParentFile().mkdirs();

        try (var writer = new JsonWriter(new FileWriter(file))) {
            writer.setLenient(true);
            Streams.write(json, writer);
        } catch (IOException e) {
            LOGGER.error("Could not save satellite state for {}", satellite.uuid, e);
        }
    }

    public static void loadState(Satellite satellite) {
        var directory = getStateDirectory(satellite.getLevel().getServer());
        var file = directory.resolve(satellite.uuid.toString() + ".json").toFile();
        if (!file.exists()) {
            return;
        }

        try (var reader = new BufferedReader(new FileReader(file))) {
            var json = JsonParser.parseReader(reader);
            var data = DataComponentPatch.CODEC.decode(JsonOps.INSTANCE, json);
            if (data.result().isPresent()) {
                satellite.components.applyPatch(data.result().get().getFirst());
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Could not load satellite state for {}", satellite.uuid, e);
        }
    }
}
