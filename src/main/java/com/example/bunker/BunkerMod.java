package com.example.bunker;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class BunkerMod implements ModInitializer {
    private static final List<Item> ITEMS = new ArrayList<>();

    @Override
    public void onInitialize() {
        lamp("flickering_lamp", false);
        lamp("broken_lamp", true);

        blood("bloody_handprint");
        blood("blood_splatter");

        for (int size = 2; size <= 8; size++) {
            String name = "bunker_door_" + size + "x" + size;
            Block door = block(name, BunkerDoorBlock::new, BlockBehaviour.Properties.of()
                    .strength(5.0F, 1200.0F).sound(SoundType.METAL).noOcclusion().randomTicks());
            int s = size;
            item(name, p -> new BunkerDoorItem(door, s, p), new Item.Properties());
        }

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS)
                .register(output -> ITEMS.forEach(output::accept));
    }

    private static void lamp(String name, boolean broken) {
        Block lamp = block(name, p -> new FlickerLampBlock(broken, p), BlockBehaviour.Properties.of()
                .strength(0.5F).sound(SoundType.GLASS)
                .lightLevel(state -> state.getValue(FlickerLampBlock.LIT) ? 15 : 0));
        item(name, p -> new BlockItem(lamp, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    private static void blood(String name) {
        Block stain = block(name, BloodBlock::new, BlockBehaviour.Properties.of()
                .instabreak().noCollision().noOcclusion().sound(SoundType.SLIME_BLOCK));
        item(name, p -> new BlockItem(stain, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath("bunker", name);
    }

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory,
                               BlockBehaviour.Properties props) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
    }

    private static void item(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key))));
    }
}
