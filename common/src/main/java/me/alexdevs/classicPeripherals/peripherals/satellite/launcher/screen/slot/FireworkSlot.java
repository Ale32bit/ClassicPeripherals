package me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen.slot;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;

public class FireworkSlot extends Slot {
    public FireworkSlot(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    public boolean mayPlace(@NonNull ItemStack stack) {
        return isAllowed(stack);
    }

    public static boolean isAllowed(ItemStack stack) {
        return stack.getItem() instanceof FireworkRocketItem;
    }
}
