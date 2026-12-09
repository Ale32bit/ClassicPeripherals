package me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen;

import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen.slot.FireworkSlot;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen.slot.GunpowderSlot;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen.slot.SatelliteSlot;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;

public class SatelliteLauncherMenu extends AbstractContainerMenu {
    private final Container inventory;

    public SatelliteLauncherMenu(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(3));
    }

    public SatelliteLauncherMenu(int syncId, Inventory playerInventory, Container inventory) {
        super(ModRegistry.Screens.SATELLITE_LAUNCHER.get(), syncId);
        this.inventory = inventory;

        checkContainerSize(inventory, 3); // gunpowder, firework rocket and satellite

        // gunpowder 44, 35
        // satellite 80, 35
        // firework 116, 35

        this.addSlot(new GunpowderSlot(inventory, 0, 44, 35));
        this.addSlot(new SatelliteSlot(inventory, 1, 80, 35));
        this.addSlot(new FireworkSlot(inventory, 2, 116, 35));

        // player inventory
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(playerInventory, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
            }
        }

        // player hotbar
        for (int y = 0; y < 9; y++) {
            this.addSlot(new Slot(playerInventory, y, 8 + y * 18, 142));
        }
    }

    @Override
    public @NonNull ItemStack quickMoveStack(@NonNull Player player, int index) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot.hasItem()) {
            ItemStack originalStack = slot.getItem();
            newStack = originalStack.copy();

            if (index <= 2) {
                if (!this.moveItemStackTo(originalStack, 3, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(originalStack, 0, 3, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (originalStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return newStack;
    }

    @Override
    public boolean stillValid(@NonNull Player player) {
        return this.inventory.stillValid(player);
    }
}
