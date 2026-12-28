package me.alexdevs.classicPeripherals.client;

import dan200.computercraft.api.client.turtle.RegisterTurtleModellersEvent;
import dan200.computercraft.api.client.turtle.TurtleUpgradeModeller;
import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.client.render.blockentity.SatelliteLauncherRenderer;
import me.alexdevs.classicPeripherals.client.render.blockentity.model.SatelliteModel;
import me.alexdevs.classicPeripherals.core.dataHolder.DataHolderHandler;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen.SatelliteLauncherScreen;
import me.alexdevs.classicPeripherals.peripherals.scanner.screen.ScannerScreen;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public class ClassicPeripheralsClientNeoForge {
    public ClassicPeripheralsClientNeoForge(IEventBus modBus) {
        modBus.addListener(this::onClientSetup);
        modBus.addListener(this::onRegisterMenuScreens);
        modBus.addListener(this::onRegisterTurtleModellers);
        modBus.addListener(this::onRegisterItemColors);
        modBus.addListener(this::onEntityRendererRegisterLayer);
        modBus.addListener(this::onEntityRenderers);

        NeoForge.EVENT_BUS.addListener(this::onTooltip);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModRegistry.Blocks.TOWER_BASE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModRegistry.Blocks.TOWER_SEGMENT.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModRegistry.Blocks.TOWER_HEAD.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModRegistry.Blocks.ANTENNA.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModRegistry.Blocks.SATELLITE_LAUNCHER.get(), RenderType.cutout());
        });
    }

    private void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistry.Screens.SCANNER.get(), ScannerScreen::new);
        event.register(ModRegistry.Screens.SATELLITE_LAUNCHER.get(), SatelliteLauncherScreen::new);
    }

    private void onRegisterTurtleModellers(RegisterTurtleModellersEvent event) {
        event.register(ModRegistry.Upgrades.TURTLE_RADIO,
                TurtleUpgradeModeller.sided(model("turtle_radio_left"), model("turtle_radio_right")));

        event.register(ModRegistry.Upgrades.TURTLE_CRYPTO,
                TurtleUpgradeModeller.sided(model("turtle_crypto_left"), model("turtle_crypto_right")));

        event.register(ModRegistry.Upgrades.TURTLE_RFID, new TurtleRfidModeller());

        event.register(ModRegistry.Upgrades.TURTLE_SATELLITE,
                TurtleUpgradeModeller.sided(model("turtle_satellite_left"), model("turtle_satellite_right")));
    }

    private void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? DataHolderHandler.getColor(stack) : 0xFF_FFFFFF,
                ModRegistry.Items.NFC_CARD.get());
        event.register((stack, tintIndex) -> tintIndex == 1 ? DataHolderHandler.getColor(stack) : 0xFF_FFFFFF,
                ModRegistry.Items.RFID_BADGE.get());
    }

    private static ResourceLocation model(String path) {
        return ResourceLocation.fromNamespaceAndPath(ClassicPeripherals.MOD_ID, "block/" + path);
    }

    private void onTooltip(ItemTooltipEvent event) {
        ClassicPeripherals.onTooltip(event.getItemStack(), event.getContext(), event.getFlags(), event.getToolTip());
    }

    private void onEntityRendererRegisterLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SatelliteModel.LAYER_LOCATION, SatelliteModel::createBodyLayer);
    }

    private void onEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (var entityType : ModRegistry.BlockEntityRenderers.values()) {
            event.registerBlockEntityRenderer(entityType.getType(), SatelliteLauncherRenderer::new);
        }
    }
}
