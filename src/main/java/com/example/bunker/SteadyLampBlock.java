package com.example.bunker;

import net.minecraft.world.level.block.Block;

/** Never flickers. The hum is added on the client, see BunkerClient. */
public class SteadyLampBlock extends Block {
    public SteadyLampBlock(Properties props) {
        super(props);
    }
}
