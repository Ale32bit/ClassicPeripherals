package me.alexdevs.classicPeripherals.peripherals.satellite;

import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import net.minecraft.world.item.Item;

public class SatelliteItem extends Item {
    private final Satellite.RuntimeType type;
    public SatelliteItem(Satellite.RuntimeType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public Satellite.RuntimeType getType() {
        return type;
    }
}
