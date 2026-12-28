package me.alexdevs.classicPeripherals.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class SatelliteSubCommand {
    public static CommandNode<CommandSourceStack> register() {
        return Commands.literal("satellite")
                .requires(source -> source.hasPermission(2))
                .then(literal("list")
                        .then(literal("chunk")
                                .executes(context -> executeList(context, true)))
                        .executes(context -> executeList(context, false))
                )
                .then(literal("destroy")
                        .then(argument("uuid", UuidArgument.uuid())
                                .then(argument("dimension", DimensionArgument.dimension())
                                        .executes(context -> executeDestroy(context, UuidArgument.getUuid(context, "uuid"), DimensionArgument.getDimension(context, "dimension"))))
                                .executes(context -> executeDestroy(context, UuidArgument.getUuid(context, "uuid"), null)))
                )
                .then(literal("dump")
                        .executes(SatelliteSubCommand::executeDump))
                .then(literal("view")
                        .then(argument("uuid", UuidArgument.uuid())
                                .executes(context -> executeView(context, UuidArgument.getUuid(context, "uuid")))))

                .build();
    }

    private static int executeList(CommandContext<CommandSourceStack> context, boolean chunk) throws CommandSyntaxException {
        var source = context.getSource();
        var network = ClassicPeripherals.getSatelliteNetwork();
        if (network == null) {
            source.sendFailure(Component.literal("Satellite network is not ready!"));
            return 0;
        }

        MutableComponent output;
        var level = source.getLevel();
        var key = level.dimension().location().toString();

        List<Satellite> satellites;
        if (chunk) {
            var player = source.getPlayerOrException();
            var chunkPos = player.chunkPosition();
            satellites = network.getChunkSatellites(level, chunkPos);

            output = Component.literal(String.format("Satellites in chunk %d %d of %s", chunkPos.x, chunkPos.z, key));

        } else {
            satellites = network.getLevelSatellites(level);

            output = Component.literal("Satellites in " + key);
        }

        if (satellites.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No satellites found."), false);
            return Command.SINGLE_SUCCESS;
        }


        for (var satellite : satellites) {
            output = output.append("\n").append(getSatelliteInfo(satellite));
        }

        final var finalOutput = output;
        source.sendSuccess(() -> finalOutput, false);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeDestroy(CommandContext<CommandSourceStack> context, UUID uuid, ServerLevel dimension) {
        var source = context.getSource();
        if (dimension == null) {
            dimension = source.getLevel();
        }
        var network = ClassicPeripherals.getSatelliteNetwork();
        if (network == null) {
            source.sendFailure(Component.literal("Satellite network is not ready!"));
            return 0;
        }

        var satellite = network.getSatellite(dimension, uuid);
        if (satellite.isEmpty()) {
            source.sendFailure(Component.literal("Satellite not found!"));
            return 0;
        }

        satellite.get().destroy(source, true);
        source.sendSuccess(() -> Component.literal("Satellite removed!"), true);

        return Command.SINGLE_SUCCESS;
    }

    private static MutableComponent getSatelliteInfo(Satellite satellite) {
        var blockPos = satellite.getBlockPos();
        var pos = String.format("%d %d %d", blockPos.getX(), blockPos.getY(), blockPos.getZ());
        var uuid = satellite.getUUID().toString();
        return Component.empty()
                .append(Component.literal(String.format("[%s]", pos))
                        .withStyle(Style.EMPTY
                                .withColor(ChatFormatting.GRAY)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, pos))))
                .append(" ")
                .append(Component.literal(uuid)
                        .withStyle(Style.EMPTY
                                .withColor(ChatFormatting.BLUE)
                                .withUnderlined(true)
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy UUID")))
                                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, uuid))))
                .append(" ")
                .append(satellite.getType().getId().toString());
    }

    private static int executeDump(CommandContext<CommandSourceStack> context) {
        var source = context.getSource();
        var network = ClassicPeripherals.getSatelliteNetwork();
        if (network == null) {
            source.sendFailure(Component.literal("Satellite network is not ready!"));
            return 0;
        }

        List<Satellite> sats = new ArrayList<>();
        for (var level : source.getServer().getAllLevels()) {
            sats.addAll(network.getLevelSatellites(level));
        }

        if (sats.isEmpty()) {
            source.sendFailure(Component.literal("No satellites found!"));
            return 0;
        }

        sats = sats.stream().sorted(Comparator.comparingDouble(Satellite::getTickTime).reversed()).toList();

        var output = Component.literal("Top 15 satellites by tick time");
        for (var i = 0; i < Math.min(sats.size(), 15); i++) {
            var satellite = sats.get(i);
            output = output
                    .append("\n")
                    .append(Component.literal((i + 1) + ". "))
                    .append(
                            Component.literal(satellite.getUUID().toString().substring(0, 8) + "...")
                                    .withStyle(Style.EMPTY
                                            .withColor(ChatFormatting.GRAY)
                                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy UUID")))
                                            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, satellite.getUUID().toString())))
                    )
                    .append(" ")
                    .append(String.format("Last: %.02f ms", satellite.getTickTime()))
                    .append(" ")
                    .append(String.format("Avg: %.02f ms", satellite.getAverageTickTime()));
        }

        final var out = output;
        source.sendSuccess(() -> out, false);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeView(CommandContext<CommandSourceStack> context, UUID uuid) {
        var source = context.getSource();
        var network = ClassicPeripherals.getSatelliteNetwork();
        if (network == null) {
            source.sendFailure(Component.literal("Satellite network is not ready!"));
            return 0;
        }

        Satellite satellite = null;
        for (var level : source.getServer().getAllLevels()) {
            var sat = network.getSatellite(level, uuid);
            if (sat.isPresent()) {
                satellite = sat.get();
                break;
            }
        }

        if (satellite == null) {
            source.sendFailure(Component.literal("Satellite not found!"));
            return 0;
        }

        var output = getSatelliteInfo(satellite)
                .append("\n")
                .append(String.format("Last: %.02f ms", satellite.getTickTime()))
                .append(" ")
                .append(String.format("Avg: %.02f ms", satellite.getAverageTickTime()));

        source.sendSuccess(() -> output, false);

        return Command.SINGLE_SUCCESS;
    }
}
