package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import me.alexdevs.classicPeripherals.ClassicPeripherals;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;

public final class MessageData {
    private final SatelliteDevice source;
    private final String message;
    private Integer size = null;
    private final SatelliteDevice.SatelliteDeviceType target;
    public final ArrayList<SatelliteDevice> hops = new ArrayList<>();
    public final HashSet<SatelliteDevice> traversed = new HashSet<>();

    public MessageData(SatelliteDevice source, String message, SatelliteDevice.SatelliteDeviceType target) {
        if (message.length() > ClassicPeripherals.CONFIG.satelliteMaxMessageSize) {
            message = message.substring(0, ClassicPeripherals.CONFIG.satelliteMaxMessageSize);
        }

        this.source = source;
        this.message = message;
        this.target = target;
    }

    public SatelliteDevice source() {
        return source;
    }

    public String message() {
        return message;
    }

    public SatelliteDevice.SatelliteDeviceType target() {
        return target;
    }

    public ArrayList<SatelliteDevice> hops() {
        return hops;
    }

    public HashSet<SatelliteDevice> traversed() {
        return traversed;
    }

    public int size() {
        if (size == null) {
            size = message.getBytes(StandardCharsets.ISO_8859_1).length;
        }
        return size;
    }
}
