package me.alexdevs.classicPeripherals.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import me.alexdevs.classicPeripherals.platform.Services;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class ClassicPeripheralsCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registry, Commands.CommandSelection environment) {
        var node = Commands.literal("classicperipherals")
                .then(Commands.literal("about")
                        .executes(context -> {
                            context.getSource().sendSuccess(() -> Component.literal("Classic Peripherals v" + Services.PLATFORM.getVersion()), false);
                            return Command.SINGLE_SUCCESS;
                        })
                )
                .then(SatelliteSubCommand.register());

        dispatcher.register(node);
    }
}
