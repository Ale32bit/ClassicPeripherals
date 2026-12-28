package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import java.util.ArrayList;
import java.util.HashSet;

public final class MessageData {
    private final SatelliteDevice source;
    private final String message;
    private final SatelliteDevice.SatelliteDeviceType target;
    public final ArrayList<SatelliteDevice> hops = new ArrayList<>();
    public final HashSet<SatelliteDevice> traversed = new HashSet<>();

    public MessageData(SatelliteDevice source, String message, SatelliteDevice.SatelliteDeviceType target) {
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
}
