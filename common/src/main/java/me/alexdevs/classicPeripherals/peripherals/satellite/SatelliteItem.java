package me.alexdevs.classicPeripherals.peripherals.satellite;

import me.alexdevs.classicPeripherals.api.SatelliteType;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import net.minecraft.world.item.Item;

public class SatelliteItem extends Item {
    private final SatelliteType<? extends Satellite> type;
    public SatelliteItem(SatelliteType<? extends Satellite> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public SatelliteType<? extends Satellite> getType() {
        return type;
    }
}
