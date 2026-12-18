package me.alexdevs.classicPeripherals;

import dan200.computercraft.api.peripheral.PeripheralLookup;
import dan200.computercraft.api.pocket.IPocketUpgrade;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.upgrades.UpgradeType;
import me.alexdevs.classicPeripherals.network.S2CConfigurationPayload;
import me.alexdevs.classicPeripherals.platform.PeripheralProvider;
import me.alexdevs.classicPeripherals.platform.PeripheralRegistrar;
import me.alexdevs.classicPeripherals.platform.UpgradeRegistrar;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ClassicPeripheralsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ClassicPeripherals.init();

        ModRegistry.Peripherals.register(new PeripheralRegistrar() {
            @Override
            public <B extends BlockEntity> void register(BlockEntityType<B> type, PeripheralProvider<B> provider) {
                PeripheralLookup.get().registerForBlockEntity(provider::getPeripheral, type);
            }
        });

        ModRegistry.Upgrades.register(new UpgradeRegistrar() {
            @Override
            @SuppressWarnings("unchecked")
            public void registerPocketUpgrade(String id, UpgradeType<? extends IPocketUpgrade> type) {
                var registry = (Registry<UpgradeType<? extends IPocketUpgrade>>) BuiltInRegistries.REGISTRY.get(IPocketUpgrade.typeRegistry().location());
                Registry.register(registry, withPath(id), type);
            }

            @Override
            @SuppressWarnings("unchecked")
            public void registerTurtleUpgrade(String id, UpgradeType<? extends ITurtleUpgrade> type) {
                var registry = (Registry<UpgradeType<? extends ITurtleUpgrade>>) BuiltInRegistries.REGISTRY.get(ITurtleUpgrade.typeRegistry().location());
                Registry.register(registry, withPath(id), type);
            }
        });

        ServerLifecycleEvents.SERVER_STARTING.register(ClassicPeripherals::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.register(ClassicPeripherals::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPED.register(ClassicPeripherals::onServerStopped);
        ServerTickEvents.START_SERVER_TICK.register(ClassicPeripherals::tick);
        ServerTickEvents.START_WORLD_TICK.register(ClassicPeripherals::levelTick);
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> ClassicPeripherals.onServerSave(server));


        PayloadTypeRegistry.playS2C().register(S2CConfigurationPayload.TYPE, S2CConfigurationPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            sender.sendPacket(ClassicPeripherals.getConfigurationPayload());
        });

        CommandRegistrationCallback.EVENT.register(ClassicPeripherals::registerCommand);
    }
}
