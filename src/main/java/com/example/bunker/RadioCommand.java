package com.example.bunker;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** /radio on|off|clear|url <link>, aimed at the radio you are looking at. The tuner screen uses these too. */
public final class RadioCommand {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                Commands.literal("radio")
                        .then(Commands.literal("on").executes(c -> power(c, true)))
                        .then(Commands.literal("off").executes(c -> power(c, false)))
                        .then(Commands.literal("clear").executes(c -> set(c, "")))
                        .then(Commands.literal("url").then(Commands.argument("link", StringArgumentType.greedyString())
                                .executes(c -> set(c, StringArgumentType.getString(c, "link").trim()))))));
    }

    private static RadioBlockEntity aimed(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HitResult hit = player.pick(8.0, 1.0F, false);
        if (hit instanceof BlockHitResult block && player.level().getBlockEntity(block.getBlockPos()) instanceof RadioBlockEntity radio) return radio;
        source.sendFailure(Component.literal("Look at a radio first"));
        return null;
    }

    private static int set(CommandContext<CommandSourceStack> context, String url) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!url.isEmpty() && (!(url.startsWith("https://") || url.startsWith("http://")) || url.contains(" "))) {
            source.sendFailure(Component.literal("Use a valid http:// or https:// stream URL with no spaces"));
            return 0;
        }
        RadioBlockEntity radio = aimed(source);
        if (radio == null) return 0;
        radio.setUrl(url);
        source.sendSuccess(() -> Component.literal(url.isEmpty() ? "Station cleared" : "Station tuned"), false);
        return 1;
    }

    private static int power(CommandContext<CommandSourceStack> context, boolean on) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        RadioBlockEntity radio = aimed(source);
        if (radio == null) return 0;
        radio.getLevel().setBlock(radio.getBlockPos(), radio.getBlockState().setValue(RadioBlock.ON, on), Block.UPDATE_ALL);
        source.sendSuccess(() -> Component.literal(on ? "Radio on" : "Radio off"), false);
        return 1;
    }
}
