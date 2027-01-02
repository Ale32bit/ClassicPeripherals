package me.alexdevs.classicPeripherals;


import folk.sisby.kaleido.api.WrappedConfig;
import folk.sisby.kaleido.lib.quiltconfig.api.annotations.Comment;
import folk.sisby.kaleido.lib.quiltconfig.api.annotations.FloatRange;
import folk.sisby.kaleido.lib.quiltconfig.api.annotations.IntegerRange;

public class ClassicPeripheralsConfig extends WrappedConfig {
    @Comment("The maximum height of the radio tower. Including base and head.")
    @IntegerRange(min = 2, max = Integer.MAX_VALUE)
    public int radioTowerMaxHeight = 24;

    @Comment("The minimum height of the radio tower. Including base and head.")
    @IntegerRange(min = 2, max = Integer.MAX_VALUE)
    public int radioTowerMinHeight = 2;

    @Comment("Range per segment.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int radioTowerSegmentRange = 128;

    @Comment("The minimum Y coordinate of the radio tower for maximum effective range.")
    @IntegerRange(min = Integer.MIN_VALUE, max = Integer.MAX_VALUE)
    public int radioTowerMinY = 96;

    @Comment("The loss factor of the radio tower.")
    @FloatRange(min = 0d, max = 1d)
    public double radioTowerLossFactor = 0.15;

    @Comment("The maximum message size in bytes for radio network.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int radioTowerMaxMessageSize = 8 * 1024 * 1024;

    @Comment("Whether the Mini Antenna can broadcast instead of just receiving.")
    public boolean antennaCanBroadcast = true;

    @Comment("The maximum size in bytes of the NFC card and RFID badge data.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int nfcMaxDataSize = 128;

    @Comment("The maximum range of the RFID scanner.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int rfidScanRange = 8;

    @Comment("The maximum size of bytes allowed in the cryptographic accelerator random bytes generator.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int cryptographicRandomBytesMaxSize = 65536;

    @Comment("Maximum size of bytes allowed in the cryptographic accelerator inflate operation.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int cryptographicInflateLimit = 1024 * 1024 * 32;

    @Comment("The maximum range of the Presence Sensor peripheral.")
    @FloatRange(min = 0, max = 1024)
    public double presenceSensorRange = 24;

    @Comment("Interval in ticks between presence sensor scans.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int presenceSensorInterval = 10;

    @Comment("Toggle whether the presence sensor can automatically scan for players.")
    public boolean presenceSensorAutomaticScan = true;

    @Comment("The higher range of the Satellites. This is not max possible range.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int satelliteHighRange = 1024 * 12;

    @Comment("The lower range of the Satellites.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int satelliteLowRange = 1024 * 8;

    @Comment("Clock speed of the CPU type of Satellite. Instructions per second.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int satelliteCpuCycles = 20_000;

    @Comment("Chance of hitting the closest player with a falling satellite pending for destruction.")
    @FloatRange(min = 0.0, max = 1.0)
    public float satelliteCalamityChance = 0.2F;

    @Comment("The maximum message size in bytes for satellites.")
    @IntegerRange(min = 1, max = Integer.MAX_VALUE)
    public int satelliteMaxMessageSize = 8 * 1024 * 1024;

    @Comment("Enable the Ender Modem nerf.")
    public boolean enderModemNerf = true;

    @Comment("Multiplier of the Ender Modem range. The base range is the same as the Wireless Modem.")
    @FloatRange(min = 0d, max = Double.MAX_VALUE)
    public double enderModemRangeMultiplier = 2d;

    @Comment("Ender Modem cross-dimensional range.")
    @FloatRange(min = 1, max = Float.MAX_VALUE)
    public double enderModemCrossDimensionalRange = 8;

    @Comment("Enable the improvement of the Redstone Relay event.")
    public boolean betterRedstoneRelayEvent = true;
}
