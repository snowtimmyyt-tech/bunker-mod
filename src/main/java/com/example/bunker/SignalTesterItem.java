package com.example.bunker;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Right-click a block to read the redstone signal strength next to it. */
public class SignalTesterItem extends Item {
    public SignalTesterItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().isClientSide() && context.getPlayer() != null) {
            int signal = context.getLevel().getBestNeighborSignal(context.getClickedPos());
            if (context.getPlayer() instanceof net.minecraft.server.level.ServerPlayer sp) sp.sendSystemMessage(Component.literal(signal > 0 ? "Signal strength " + signal : "No signal"), true);
        }
        return InteractionResult.SUCCESS;
    }
}
