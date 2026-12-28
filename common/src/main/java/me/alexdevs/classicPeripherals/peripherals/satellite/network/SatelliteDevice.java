package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public abstract class SatelliteDevice {
    public enum SatelliteDeviceType {
        SATELLITE(0),
        DISH(1),
        ;

        public final int id;

        SatelliteDeviceType(int id) {
            this.id = id;
        }

        public static SatelliteDeviceType getById(int id) {
            for (SatelliteDeviceType type : values()) {
                if (type.id == id) {
                    return type;
                }
            }
            return null;
        }
    }

    protected final SatelliteNetwork network;
    protected final SatelliteDeviceType type;

    protected int channel = 0;

    public SatelliteDevice(SatelliteNetwork network, SatelliteDeviceType type) {
        this.network = network;
        this.type = type;
    }

    public void broadcast(MessageData data) {
        network.broadcast(this, data);
    }

    public abstract void onDataReceived(MessageData data);

    public abstract int getRange();

    public abstract Vec3 getPosition();

    public abstract ServerLevel getLevel();

    public SatelliteNetwork getNetwork() {
        return network;
    }

    public int getChannel() {
        return channel;
    }

    public void setChannel(int channel) {
        if (channel < SatelliteNetwork.MIN_CHANNEL || channel > SatelliteNetwork.MAX_CHANNEL) {
            throw new IllegalArgumentException("Channel must be between " + SatelliteNetwork.MIN_CHANNEL + " and " + SatelliteNetwork.MAX_CHANNEL);
        }

        this.channel = channel;
    }

    public SatelliteDeviceType getDeviceType() {
        return type;
    }

    public boolean shouldTick() {
        return true;
    }

    public void tick(ServerLevel level) {
    }

}
