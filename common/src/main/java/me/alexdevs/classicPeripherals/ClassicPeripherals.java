package me.alexdevs.classicPeripherals;

import com.mojang.brigadier.CommandDispatcher;
import me.alexdevs.classicPeripherals.command.ClassicPeripheralsCommand;
import me.alexdevs.classicPeripherals.core.StateSaverAndLoader;
import me.alexdevs.classicPeripherals.network.S2CConfigurationPayload;
import me.alexdevs.classicPeripherals.peripherals.nfc.luaApi.PocketNfcAccess;
import me.alexdevs.classicPeripherals.peripherals.radio.network.RadioNetwork;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.SatelliteNetwork;
import me.alexdevs.classicPeripherals.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class ClassicPeripherals {
    public static final String MOD_ID = "classicperipherals";
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "mod");

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final ClassicPeripheralsConfig CONFIG = ClassicPeripheralsConfig.createToml(
            Services.PLATFORM.getConfigDir(),
            "",
            MOD_ID,
            ClassicPeripheralsConfig.class
    );

    public static ServerConfig SERVER_CONFIG = new ServerConfig(CONFIG);
    private static @Nullable StateSaverAndLoader stateSaverAndLoader;
    private static @Nullable RadioNetwork radioNetwork;
    private static @Nullable SatelliteNetwork satelliteNetwork;

    public static void init() {
        ModRegistry.initialize();
    }

    public static void onServerStarting(MinecraftServer server) {
        PocketNfcAccess.clear();
        radioNetwork = new RadioNetwork();
        satelliteNetwork = new SatelliteNetwork();
    }

    public static void onServerStarted(MinecraftServer server) {
        stateSaverAndLoader = StateSaverAndLoader.getServerState(server);
        satelliteNetwork.load(server);
    }

    public static void onServerStopped(MinecraftServer server) {
        radioNetwork = null;
        satelliteNetwork = null;
    }

    public static @Nullable StateSaverAndLoader getState() {
        return stateSaverAndLoader;
    }

    public static @Nullable RadioNetwork getRadioNetwork() {
        return radioNetwork;
    }

    public static @Nullable SatelliteNetwork getSatelliteNetwork() {
        return satelliteNetwork;
    }

    public static void onTooltip(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
        if (stack.is(ModRegistry.Blocks.SATELLITE_DISH.get().asItem())
                || stack.is(ModRegistry.Blocks.SATELLITE_LAUNCHER.get().asItem())) {
            lines.add(Component.literal("This content is work in progress and is subject to change!")
                    .withStyle(ChatFormatting.YELLOW));
        }

        if (stack.is(ModRegistry.Items.CPU_SATELLITE.get())) {
            lines.add(Component.literal("WIP! Does not work!").withStyle(ChatFormatting.YELLOW));
        }

        if (stack.is(dan200.computercraft.shared.ModRegistry.Blocks.WIRELESS_MODEM_ADVANCED.get().asItem())) {
            if (SERVER_CONFIG.enderModemNerf()) {
                lines.add(Component.translatable("tooltip.classicperipherals.enderModemNerf", SERVER_CONFIG.enderModemRangeMultiplier()).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    public static S2CConfigurationPayload getConfigurationPayload() {
        return new S2CConfigurationPayload(CONFIG.enderModemNerf, CONFIG.enderModemRangeMultiplier);
    }

    public static void applyConfiguration(S2CConfigurationPayload payload) {
        SERVER_CONFIG = new ServerConfig(payload.enderModemNerf(), payload.enderModemRangeMultiplier());
    }

    public static void tick(MinecraftServer server) {
    }

    public static void levelTick(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            if (satelliteNetwork != null) {
                satelliteNetwork.tick(serverLevel);
            }
        }
    }

    public static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context, Commands.CommandSelection environment) {
        ClassicPeripheralsCommand.register(dispatcher, context, environment);
    }

    public static void onServerSave(MinecraftServer server) {
        var network = getSatelliteNetwork();
        if(network != null) {
            network.saveStates(server);
        }
    }
}
