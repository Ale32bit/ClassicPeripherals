package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.api.ModRegistries;
import me.alexdevs.classicPeripherals.api.SatelliteType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jspecify.annotations.NonNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SatelliteNetworkStateManager extends SavedData {
    private static final String STATE_NAME = ClassicPeripherals.MOD_ID + "_satellite_network";

    private static final String UUID = "uuid";
    private static final String TYPE = "type";
    private static final String CHANNEL = "channel";
    private static final String X = "x";
    private static final String Y = "y";
    private static final String Z = "z";

    private static final Factory<SatelliteNetworkStateManager> type = new Factory<>(
            SatelliteNetworkStateManager::createNew,
            SatelliteNetworkStateManager::loadData,
            null
    );

    private final Map<BlockPos, SatelliteState> data = new ConcurrentHashMap<>();

    private static String packPos(BlockPos pos) {
        return pos.getX() + ";" + pos.getZ();
    }

    private static BlockPos unpackPos(String packedPos) {
        var parts = packedPos.split(";");
        return new BlockPos(Integer.parseInt(parts[0]), 0, Integer.parseInt(parts[1]));
    }

    public static SatelliteNetworkStateManager loadData(CompoundTag nbt, HolderLookup.Provider registryLookup) {
        var state = new SatelliteNetworkStateManager();

        var satelliteMap = nbt.getCompound("satelliteMap");
        for (var entry : satelliteMap.getAllKeys()) {
            var posKey = unpackPos(entry);
            var satelliteTag = satelliteMap.getCompound(entry);

            var uuid = satelliteTag.getUUID(UUID);

            var x = satelliteTag.getInt(X);
            var y = satelliteTag.getInt(Y);
            var z = satelliteTag.getInt(Z);

            var pos = new BlockPos(x, y, z);
            var channel = satelliteTag.getInt(CHANNEL);


            var typeId = satelliteTag.getString(TYPE);
            var type = ModRegistries.SATELLITES.get(ResourceLocation.tryParse(typeId));

            if (type == null) {
                ClassicPeripherals.LOGGER.error("Unknown satellite type: {}", typeId);
            } else {
                state.data.put(posKey, new SatelliteState(uuid, pos, type, channel));
            }
        }

        return state;
    }

    private static SatelliteNetworkStateManager createNew() {
        return new SatelliteNetworkStateManager();
    }

    public static SatelliteNetworkStateManager getLevelState(ServerLevel level) {
        var stateManager = level.getDataStorage();

        var state = stateManager.computeIfAbsent(
                type,
                STATE_NAME
        );

        state.setDirty();

        return state;
    }

    @Override
    public @NonNull CompoundTag save(@NonNull CompoundTag nbt, HolderLookup.@NonNull Provider registries) {
        var satelliteMap = new CompoundTag();
        for (var entry : data.entrySet()) {
            var satelliteState = entry.getValue();
            var satelliteTag = new CompoundTag();

            var pos = satelliteState.pos;
            var posKey = packPos(pos);

            satelliteTag.putUUID(UUID, satelliteState.uuid);

            satelliteTag.putInt(X, pos.getX());
            satelliteTag.putInt(Y, pos.getY());
            satelliteTag.putInt(Z, pos.getZ());

            satelliteTag.putString(TYPE, satelliteState.type.getId().toString());
            satelliteTag.putInt(CHANNEL, satelliteState.channel);

            satelliteMap.put(posKey, satelliteTag);
        }

        nbt.put("satelliteMap", satelliteMap);

        return nbt;
    }

    public Map<BlockPos, SatelliteState> getData() {
        return data;
    }

    public record SatelliteState(UUID uuid, BlockPos pos, SatelliteType<? extends Satellite> type, int channel) {

    }
}
