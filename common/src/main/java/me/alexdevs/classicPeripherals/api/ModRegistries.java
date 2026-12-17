package me.alexdevs.classicPeripherals.api;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class ModRegistries {
    public static final ResourceKey<Registry<SatelliteType<? extends Satellite>>> SATELLITE_KEY = ResourceKey.createRegistryKey(ClassicPeripherals.ID.withPath("satellites"));
    public static final Registry<SatelliteType<? extends Satellite>> SATELLITES = Services.REGISTRATION.custom(SATELLITE_KEY, true);

}
