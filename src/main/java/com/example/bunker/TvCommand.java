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

/** /tv <link> and /tv clear, aimed at the TV you are looking at. Creative only. */
public final class TvCommand {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                Commands.literal("tv")
                        .then(Commands.literal("clear").executes(context -> set(context, "")))
                        .then(Commands.argument("link", StringArgumentType.greedyString())
                                .executes(context -> set(context, StringArgumentType.getString(context, "link").trim())))));
    }

    private static int set(CommandContext<CommandSourceStack> context, String url) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!player.hasInfiniteMaterials()) {
            source.sendFailure(Component.literal("You need to be in Creative to change the TV"));
            return 0;
        }
        if (!url.isEmpty() && !url.startsWith("https://") && !url.startsWith("http://")) {
            source.sendFailure(Component.literal("The link has to start with https://"));
            return 0;
        }
        HitResult hit = player.pick(8.0, 1.0F, false);
        if (hit instanceof BlockHitResult block
                && player.level().getBlockEntity(block.getBlockPos()) instanceof TvBlockEntity tv) {
            tv.setUrl(url);
            source.sendSuccess(() -> Component.literal(url.isEmpty() ? "TV link cleared" : "TV link set. Right-click to turn it on."), false);
            return 1;
        }
        source.sendFailure(Component.literal("Look at an Old TV first"));
        return 0;
    }

    private TvCommand() {
    }
}
