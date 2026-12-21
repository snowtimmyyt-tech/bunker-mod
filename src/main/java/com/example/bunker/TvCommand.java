package com.example.bunker;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** TV controls are routed through the server so every nearby player sees the same source and power state. */
public final class TvCommand {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                Commands.literal("tv")
                        .then(Commands.literal("off").executes(context -> power(context, false)))
                        .then(Commands.literal("on").executes(context -> power(context, true)))
                        .then(Commands.literal("clear").executes(context -> set(context, "youtube", "")))
                        .then(Commands.literal("youtube").then(Commands.argument("url", StringArgumentType.greedyString())
                                .executes(context -> set(context, "youtube", StringArgumentType.getString(context, "url").trim()))))
                        .then(Commands.literal("twitch").then(Commands.argument("url", StringArgumentType.greedyString())
                                .executes(context -> set(context, "twitch", StringArgumentType.getString(context, "url").trim()))))
                        .then(Commands.literal("picture").then(Commands.argument("url", StringArgumentType.greedyString())
                                .executes(context -> set(context, "picture", StringArgumentType.getString(context, "url").trim()))))
                        // Keep the original /tv <url> command working.
                        .then(Commands.argument("link", StringArgumentType.greedyString())
                                .executes(context -> set(context, "youtube", StringArgumentType.getString(context, "link").trim())))));
    }

    private static TvBlockEntity aimedTv(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HitResult hit = player.pick(8.0, 1.0F, false);
        if (hit instanceof BlockHitResult block
                && player.level().getBlockEntity(block.getBlockPos()) instanceof TvBlockEntity tv) return tv;
        return null;
    }

    private static int set(CommandContext<CommandSourceStack> context, String type, String url) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!player.hasInfiniteMaterials()) {
            source.sendFailure(Component.literal("You need to be in Creative to change the TV"));
            return 0;
        }
        if (!url.isEmpty() && (!url.startsWith("https://") && !url.startsWith("http://") || url.contains(" "))) {
            source.sendFailure(Component.literal("Use a valid http:// or https:// URL with no spaces"));
            return 0;
        }
        TvBlockEntity tv = aimedTv(source);
        if (tv == null) {
            source.sendFailure(Component.literal("Look at an Old TV first"));
            return 0;
        }
        tv.setMedia(type, url);
        source.sendSuccess(() -> Component.literal(url.isEmpty() ? "TV source cleared" : "TV source updated"), false);
        return 1;
    }

    private static int power(CommandContext<CommandSourceStack> context, boolean on) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!player.hasInfiniteMaterials()) {
            source.sendFailure(Component.literal("You need to be in Creative to control the TV"));
            return 0;
        }
        TvBlockEntity tv = aimedTv(source);
        if (tv == null) {
            source.sendFailure(Component.literal("Look at an Old TV first"));
            return 0;
        }
        if (tv.getBlockState().getBlock() instanceof TvBlock) {
            tv.getLevel().setBlock(tv.getBlockPos(), tv.getBlockState().setValue(TvBlock.ON, on), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
        source.sendSuccess(() -> Component.literal(on ? "TV powered on" : "TV powered off"), false);
        return 1;
    }

    private TvCommand() {
    }
}
