package com.example.bunker;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class BunkerMod implements ModInitializer {
    private static final List<Item> ITEMS = new ArrayList<>();
    public static BlockEntityType<TvBlockEntity> tvEntity;
    public static BlockEntityType<RadioBlockEntity> radioEntity;

    @Override
    public void onInitialize() {
        Object hum = BunkerSounds.HUM;   // loads and registers the sounds
        HauntDirector.register();
        ToolsHandler.register();
        lamp("flickering_lamp", false);
        lamp("broken_lamp", true);

        blood("bloody_handprint");
        blood("blood_splatter");

        prop("meat_hook", PropBlock.Kind.HOOK, false, 6, 2, 6, 12, 16, 10);
        prop("rusty_cage", PropBlock.Kind.PROP, true, 0, 0, 0, 16, 16, 16);
        prop("bone_pile", PropBlock.Kind.PROP, false, 1, 0, 2, 15, 6, 15);
        prop("warning_dont_open", PropBlock.Kind.PROP, false, 0, 0, 15, 16, 16, 16);
        prop("warning_hears_you", PropBlock.Kind.PROP, false, 0, 0, 15, 16, 16, 16);
        prop("tally_marks", PropBlock.Kind.PROP, false, 0, 0, 15, 16, 16, 16);
        prop("drag_marks", PropBlock.Kind.PROP, false, 0, 0, 0, 16, 1, 16);
        prop("watching_eyes", PropBlock.Kind.EYES, false, 0, 0, 15, 16, 16, 16);
        prop("broken_radio", PropBlock.Kind.RADIO, true, 2, 0, 5, 14, 9, 11);
        prop("dripping_pipe", PropBlock.Kind.PIPE, false, 0, 9, 6, 16, 15, 10);
        prop("steam_vent", PropBlock.Kind.VENT, true, 0, 0, 0, 16, 2, 16);
        prop("alarm_light", PropBlock.Kind.ALARM, false, 4, 0, 4, 12, 8, 12);
        prop("whispering_grate", PropBlock.Kind.GRATE, true, 0, 0, 14, 16, 16, 16);
        prop("rusty_locker", PropBlock.Kind.LOCKER, true, 1, 0, 3, 15, 16, 15);
        prop("old_telephone", PropBlock.Kind.PHONE, true, 2, 0, 4, 14, 7, 12);

        Block steady = block("steady_lamp", SteadyLampBlock::new, BlockBehaviour.Properties.of()
                .strength(0.5F).sound(SoundType.GLASS).lightLevel(state -> 15));
        item("steady_lamp", p -> new BlockItem(steady, p), new Item.Properties().useBlockDescriptionPrefix());

        for (String name : new String[] {"bunker_concrete", "cracked_concrete", "bloody_concrete", "rusty_floor"}) {
            structure(name, Block::new, false);
        }
        structure("cell_bars", CellBlock::new, true);
        structure("cell_door", CellBlock.Door::new, true);
        item("bunker_builder", BunkerBuilderItem::new, new Item.Properties().stacksTo(1));

        item("killer_knife", KillerKnifeItem::new, new Item.Properties().sword(ToolMaterial.NETHERITE, 25.0F, -1.6F));
        armor("killer_mask", ArmorType.HELMET);
        armor("killer_apron", ArmorType.CHESTPLATE);
        armor("killer_pants", ArmorType.LEGGINGS);
        armor("killer_boots", ArmorType.BOOTS);
        prop("killer_sign", PropBlock.Kind.PROP, false, 0, 0, 15, 16, 16, 16);

        for (int size = 2; size <= 8; size++) {
            String name = "bunker_door_" + size + "x" + size;
            int s = size;
            Block door = block(name, p -> BunkerDoorBlock.create(s, p), BlockBehaviour.Properties.of()
                    .strength(5.0F, 1200.0F).sound(SoundType.METAL).noOcclusion().randomTicks());
            item(name, p -> new BunkerDoorItem(door, s, p), new Item.Properties());
        }

        // Bunker utility kit: 15 hand tools
        for (String tool : new String[] {"maintenance_wrench","pipe_cutter","bolt_cutter","crowbar","screwdriver","wire_spool","fuse_puller","geiger_counter","signal_tester","flashlight","heavy_flashlight","emergency_radio","access_card","master_key","multitool"}) {
            switch (tool) {
                case "flashlight" -> item(tool, Item::new, new Item.Properties().durability(1200));
                case "heavy_flashlight" -> item(tool, Item::new, new Item.Properties().durability(3600));
                case "signal_tester" -> item(tool, SignalTesterItem::new, new Item.Properties().stacksTo(1));
                case "emergency_radio" -> item(tool, EmergencyRadioItem::new, new Item.Properties().stacksTo(1));
                default -> item(tool, Item::new, new Item.Properties().stacksTo(1));
            }
        }

        // 25 facility blocks. Many glow, animate their texture, or throw particles.
        facility("reinforced_bunker_wall", 0, EffectBlock.Kind.NONE);
        facility("hazard_stripe_block", 0, EffectBlock.Kind.NONE);
        facility("warning_panel", 4, EffectBlock.Kind.NONE);
        facility("red_alarm_block", 10, EffectBlock.Kind.ALARM);
        facility("green_status_block", 8, EffectBlock.Kind.NONE);
        facility("blue_status_block", 8, EffectBlock.Kind.NONE);
        facility("amber_status_block", 8, EffectBlock.Kind.NONE);
        facility("rusted_steel", 0, EffectBlock.Kind.NONE);
        facility("reinforced_floor", 0, EffectBlock.Kind.NONE);
        facility("grated_floor", 0, EffectBlock.Kind.NONE);
        facility("ventilation_grate", 0, EffectBlock.Kind.VENT);
        facility("cable_tray", 0, EffectBlock.Kind.NONE);
        facility("server_rack", 6, EffectBlock.Kind.NONE);
        facility("power_generator", 7, EffectBlock.Kind.GENERATOR);
        facility("coolant_tank", 0, EffectBlock.Kind.COOLANT);
        facility("radioactive_barrel", 9, EffectBlock.Kind.BARREL);
        facility("biohazard_crate", 0, EffectBlock.Kind.NONE);
        facility("security_camera", 3, EffectBlock.Kind.NONE);
        facility("emergency_button", 5, EffectBlock.Kind.NONE);
        facility("emergency_shower", 0, EffectBlock.Kind.SHOWER);
        facility("decontamination_tile", 3, EffectBlock.Kind.NONE);
        Block flickerPanel = block("flicker_panel", p -> new FlickerLampBlock(false, p), BlockBehaviour.Properties.of()
                .strength(0.5F).sound(SoundType.GLASS).lightLevel(state -> state.getValue(FlickerLampBlock.LIT) ? 12 : 0));
        item("flicker_panel", p -> new BlockItem(flickerPanel, p), new Item.Properties().useBlockDescriptionPrefix());
        facility("signal_relay", 6, EffectBlock.Kind.RELAY);
        facility("archive_crate", 0, EffectBlock.Kind.NONE);
        facility("blast_door_frame", 0, EffectBlock.Kind.NONE);

        int firstHorror = ITEMS.size();
        for (int height = 2; height <= 5; height++) {
            String name = "creaky_door_" + height + "x1";
            int h = height;
            Block door = block(name, p -> new CreakyDoorBlock(h, p), BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.WOOD).noOcclusion());
            item(name, p -> new CreakyDoorItem(door, h, p), new Item.Properties());
        }
        glowProp("creepy_doll", PropBlock.Kind.DOLL, false, 0, 3, 0, 5, 13, 12, 11);
        glowProp("body_bag", PropBlock.Kind.PROP, true, 0, 3, 0, 0, 13, 6, 16);
        glowProp("blood_bucket", PropBlock.Kind.PROP, true, 0, 4, 0, 4, 12, 9, 12);
        glowProp("melted_candles", PropBlock.Kind.CANDLES, false, 9, 2, 0, 3, 11, 11, 14);
        glowProp("restraint_chair", PropBlock.Kind.PROP, true, 0, 3, 0, 3, 13, 16, 13);
        glowProp("fuse_box", PropBlock.Kind.FUSE, false, 0, 3, 3, 13, 13, 14, 16);

        int screensStart = ITEMS.size();
        List<Block> televisionBlocks = new ArrayList<>();
        Block tv = registerTelevision("old_tv", false, 0);
        televisionBlocks.add(tv);
        // 25 additional vintage CRT/VCR combinations and 25 modern flat-screen/VCR combinations.
        for (int i = 1; i <= 25; i++) televisionBlocks.add(registerTelevision("vintage_tv_" + String.format("%02d", i), false, i));
        for (int i = 1; i <= 25; i++) televisionBlocks.add(registerTelevision("modern_tv_" + String.format("%02d", i), true, i));

        List<Block> radioBlocks = new ArrayList<>();
        List<String> radioNames = new ArrayList<>(List.of("old_radio", "cathedral_radio", "transistor_radio", "military_radio", "boombox"));
        for (int i = 1; i <= 10; i++) radioNames.add(String.format("vintage_radio_%02d", i));
        for (int i = 1; i <= 10; i++) radioNames.add(String.format("modern_radio_%02d", i));
        for (String radioName : radioNames) {
            boolean modernRadio = radioName.startsWith("modern_") || radioName.equals("boombox");
            Block radio = block(radioName, p -> new RadioBlock(modernRadio, p), BlockBehaviour.Properties.of()
                    .strength(1.0F).sound(SoundType.WOOD).noOcclusion()
                    .lightLevel(state -> state.getValue(RadioBlock.ON) ? 3 : 0));
            item(radioName, p -> new BlockItem(radio, p), new Item.Properties().useBlockDescriptionPrefix());
            radioBlocks.add(radio);
        }
        // Size variants (mini 0.5, large 1.5, giant 2.0) of every TV and radio.
        int sizesStart = ITEMS.size();
        String[] sizeNames = {"mini", "large", "giant"};
        float[] sizeScales = {0.5F, 1.5F, 2.0F};
        List<String> tvNames = new ArrayList<>(List.of("old_tv"));
        for (int i = 1; i <= 25; i++) tvNames.add("vintage_tv_" + String.format("%02d", i));
        for (int i = 1; i <= 25; i++) tvNames.add("modern_tv_" + String.format("%02d", i));
        for (String base : tvNames) {
            for (int k = 0; k < 3; k++) {
                televisionBlocks.add(registerTelevision(base + "_" + sizeNames[k], base.startsWith("modern_"), sizeScales[k]));
            }
        }
        for (String base : radioNames) {
            boolean modernRadio = base.startsWith("modern_") || base.equals("boombox");
            for (int k = 0; k < 3; k++) {
                final float scale = sizeScales[k];
                String sizeName = base + "_" + sizeNames[k];
                Block radio = block(sizeName, p -> new RadioBlock(modernRadio, scale, p), BlockBehaviour.Properties.of()
                        .strength(1.0F).sound(SoundType.WOOD).noOcclusion()
                        .lightLevel(state -> state.getValue(RadioBlock.ON) ? 3 : 0));
                item(sizeName, p -> new BlockItem(radio, p), new Item.Properties().useBlockDescriptionPrefix());
                radioBlocks.add(radio);
            }
        }
        int sizesEnd = ITEMS.size();
        tvEntity = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("old_tv"),
                FabricBlockEntityTypeBuilder.create(TvBlockEntity::new, televisionBlocks.toArray(Block[]::new)).build());
        TvCommand.register();
        radioEntity = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("old_radio"),
                FabricBlockEntityTypeBuilder.create(RadioBlockEntity::new, radioBlocks.toArray(Block[]::new)).build());
        RadioCommand.register();

        int facilityStart = ITEMS.size();
        BunkerContent.registerFacility();
        int doorStart = ITEMS.size();
        BunkerContent.registerDoors();
        int hauntStart = ITEMS.size();
        BunkerContent.registerHaunt();
        BunkerContent.registerHaunt2();
        int contentEnd = ITEMS.size();
        int audioStart = ITEMS.size();
        SpeakerContent.register();
        item("speaker_connector", SpeakerConnectorItem::new, new Item.Properties().stacksTo(1));
        int audioEnd = ITEMS.size();

        Item horrorIcon = ITEMS.get(firstHorror);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("bunker_horrors"), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.bunker_horrors"))
                .icon(() -> new ItemStack(horrorIcon))
                .displayItems((params, output) -> ITEMS.subList(firstHorror, screensStart).forEach(output::accept))
                .build());

        tab("bunker_screens", screensStart, sizesStart);
        tab("bunker_sizes", sizesStart, facilityStart);
        tab("bunker_facility", facilityStart, doorStart);
        tab("bunker_doors", doorStart, hauntStart);
        tab("bunker_haunt", hauntStart, contentEnd);
        tab("bunker_audio", audioStart, audioEnd);

        Item icon = BuiltInRegistries.ITEM.getValue(id("bunker_door_3x3"));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("bunker"), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.bunker"))
                .icon(() -> new ItemStack(icon))
                .displayItems((params, output) -> ITEMS.subList(0, firstHorror).forEach(output::accept))
                .build());
    }

    private static void tab(String name, int from, int to) {
        Item icon = ITEMS.get(from);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id(name), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + name))
                .icon(() -> new ItemStack(icon))
                .displayItems((params, output) -> ITEMS.subList(from, to).forEach(output::accept))
                .build());
    }

    static void facility(String name, int light, EffectBlock.Kind kind) {
        Block made = block(name, p -> new EffectBlock(kind, p), BlockBehaviour.Properties.of()
                .strength(2.5F).sound(SoundType.METAL).lightLevel(state -> light));
        item(name, p -> new BlockItem(made, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    private static Block registerTelevision(String name, boolean modern, int style) {
        return registerTelevision(name, modern, 1.0F);
    }

    private static Block registerTelevision(String name, boolean modern, float scale) {
        Block tv = block(name, p -> new TvBlock(scale, p), BlockBehaviour.Properties.of()
                .strength(1.5F).sound(modern ? SoundType.METAL : SoundType.WOOD).noOcclusion()
                .lightLevel(state -> state.getValue(TvBlock.ON) ? 7 : 0));
        item(name, p -> new BlockItem(tv, p), new Item.Properties().useBlockDescriptionPrefix());
        return tv;
    }

    static void structure(String name, Function<BlockBehaviour.Properties, Block> factory, boolean seeThrough) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.STONE);
        Block made = block(name, factory, seeThrough ? props.noOcclusion() : props);
        item(name, p -> new BlockItem(made, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    private static void armor(String name, ArmorType type) {
        item(name, Item::new, new Item.Properties().humanoidArmor(KillerArmor.MATERIAL, type));
    }

    static void glowProp(String name, PropBlock.Kind kind, boolean solid, int light, double... box) {
        Block prop = block(name, p -> new PropBlock(kind, box, solid, p), BlockBehaviour.Properties.of()
                .strength(0.5F).sound(SoundType.METAL).noOcclusion().randomTicks().lightLevel(state -> light));
        item(name, p -> new BlockItem(prop, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    static void prop(String name, PropBlock.Kind kind, boolean solid, double... box) {
        Block prop = block(name, p -> new PropBlock(kind, box, solid, p), BlockBehaviour.Properties.of()
                .strength(0.5F).sound(SoundType.METAL).noOcclusion().randomTicks());
        item(name, p -> new BlockItem(prop, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    private static void lamp(String name, boolean broken) {
        Block lamp = block(name, p -> new FlickerLampBlock(broken, p), BlockBehaviour.Properties.of()
                .strength(0.5F).sound(SoundType.GLASS)
                .lightLevel(state -> state.getValue(FlickerLampBlock.LIT) ? 15 : 0));
        item(name, p -> new BlockItem(lamp, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    static void blood(String name) {
        Block stain = block(name, BloodBlock::new, BlockBehaviour.Properties.of()
                .instabreak().noCollision().noOcclusion().sound(SoundType.SLIME_BLOCK));
        item(name, p -> new BlockItem(stain, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath("bunker", name);
    }

    static Block block(String name, Function<BlockBehaviour.Properties, Block> factory,
                               BlockBehaviour.Properties props) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
    }

    static void item(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key))));
    }
}
