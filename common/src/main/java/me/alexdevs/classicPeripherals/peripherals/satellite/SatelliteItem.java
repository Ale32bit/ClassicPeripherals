package me.alexdevs.classicPeripherals.peripherals.satellite;

import me.alexdevs.classicPeripherals.api.SatelliteType;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public class SatelliteItem extends Item {
    private final Supplier<? extends SatelliteType<? extends Satellite>> type;
    public SatelliteItem(Supplier<? extends SatelliteType<? extends Satellite>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public SatelliteType<? extends Satellite> getType() {
        return type.get();
    }
}
