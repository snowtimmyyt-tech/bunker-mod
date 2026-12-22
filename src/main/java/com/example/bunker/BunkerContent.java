package com.example.bunker;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Generated: the big content batch (facility, bunker, doors, blood and haunted props). */
final class BunkerContent {
    private BunkerContent() {
    }

    private static void effect(String name, int light, EffectBlock.Kind kind, SoundType sound) {
        Block made = BunkerMod.block(name, p -> new EffectBlock(kind, p), BlockBehaviour.Properties.of().strength(2.5F).sound(sound).lightLevel(s -> light));
        BunkerMod.item(name, p -> new BlockItem(made, p), new Item.Properties().useBlockDescriptionPrefix());
    }

    private static void door(String name, int w, int h) {
        Block door = BunkerMod.block(name, p -> WideDoorBlock.create(w, h, p), BlockBehaviour.Properties.of().strength(5.0F, 1200.0F).sound(SoundType.METAL).noOcclusion().randomTicks());
        BunkerMod.item(name, p -> new WideDoorItem(door, w, h, p), new Item.Properties());
    }

    static void registerFacility() {
        effect("control_console", 6, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("lab_bench", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("specimen_tank", 5, EffectBlock.Kind.BUBBLE, SoundType.METAL);
        effect("cryo_pod", 4, EffectBlock.Kind.COOLANT, SoundType.METAL);
        effect("monitor_wall", 7, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("keypad_panel", 3, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("fuse_cabinet", 0, EffectBlock.Kind.SPARK, SoundType.METAL);
        effect("valve_wheel_block", 0, EffectBlock.Kind.VENT, SoundType.METAL);
        effect("oil_drum", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("steel_crate", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("ammo_crate", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("supply_locker", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("filing_cabinet", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("water_tank", 0, EffectBlock.Kind.COOLANT, SoundType.METAL);
        effect("air_filter", 0, EffectBlock.Kind.VENT, SoundType.METAL);
        effect("circuit_breaker", 5, EffectBlock.Kind.SPARK, SoundType.METAL);
        effect("radar_screen", 8, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("radiation_warning", 4, EffectBlock.Kind.BARREL, SoundType.METAL);
        effect("floor_drain", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("steel_stair_block", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("generator_core", 12, EffectBlock.Kind.GENERATOR, SoundType.METAL);
        effect("battery_bank", 3, EffectBlock.Kind.SPARK, SoundType.METAL);
        effect("pipe_junction", 0, EffectBlock.Kind.VENT, SoundType.METAL);
        effect("boiler", 9, EffectBlock.Kind.FURNACE, SoundType.METAL);
        effect("furnace_grate", 13, EffectBlock.Kind.FURNACE, SoundType.METAL);
        effect("conveyor_belt", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("assembly_press", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("lab_tile_white", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("lab_tile_green", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("quarantine_panel", 9, EffectBlock.Kind.ALARM, SoundType.METAL);
        effect("airlock_panel", 6, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("intercom_panel", 2, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("switchboard", 3, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("tape_reel_computer", 3, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("mainframe", 6, EffectBlock.Kind.RELAY, SoundType.METAL);
        effect("vending_machine", 7, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("medical_cabinet", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("defib_station", 4, EffectBlock.Kind.NONE, SoundType.METAL);
        effect("incinerator_hatch", 11, EffectBlock.Kind.FURNACE, SoundType.METAL);
        effect("shelter_bunk", 0, EffectBlock.Kind.NONE, SoundType.METAL);
        BunkerMod.structure("concrete_pillar", Block::new, false);
        BunkerMod.structure("concrete_bricks", Block::new, false);
        BunkerMod.structure("mossy_concrete", Block::new, false);
        BunkerMod.structure("painted_concrete_red", Block::new, false);
        BunkerMod.structure("painted_concrete_yellow", Block::new, false);
        BunkerMod.structure("painted_concrete_green", Block::new, false);
        BunkerMod.structure("painted_concrete_blue", Block::new, false);
        BunkerMod.structure("painted_concrete_white", Block::new, false);
        BunkerMod.structure("steel_plate_wall", Block::new, false);
        BunkerMod.structure("riveted_steel_wall", Block::new, false);
        BunkerMod.structure("cinder_block", Block::new, false);
        BunkerMod.structure("sandbag_wall", Block::new, false);
        BunkerMod.structure("bunker_tile_white", Block::new, false);
        BunkerMod.structure("bunker_tile_black", Block::new, false);
        BunkerMod.structure("checker_tile", Block::new, false);
        BunkerMod.structure("ceiling_tile", Block::new, false);
        BunkerMod.structure("stained_ceiling_tile", Block::new, false);
        BunkerMod.structure("dark_plank_floor", Block::new, false);
        BunkerMod.structure("support_beam", Block::new, false);
        BunkerMod.structure("wire_mesh_wall", Block::new, false);
        BunkerMod.structure("military_crate", Block::new, false);
        BunkerMod.structure("supply_pallet", Block::new, false);
        BunkerMod.structure("sector_seven_wall", Block::new, false);
        BunkerMod.structure("b12_wall", Block::new, false);
        BunkerMod.structure("moldy_wall", Block::new, false);
        BunkerMod.structure("peeling_wallpaper", Block::new, false);
        BunkerMod.structure("cracked_floor_tile", Block::new, false);
        BunkerMod.structure("dirt_floor", Block::new, false);
        BunkerMod.structure("rubble_block", Block::new, false);
        BunkerMod.structure("soot_concrete", Block::new, false);
        BunkerMod.structure("flooded_tile", Block::new, false);
    }

    static void registerDoors() {
        door("wide_door_hatch_1x1", 1, 1);
        door("wide_door_slit_door_1x8", 1, 8);
        door("wide_door_crypt_door_1x6", 1, 6);
        door("wide_door_crawl_slab_6x1", 6, 1);
        door("wide_door_rust_gate_2x7", 2, 7);
        door("wide_door_freezer_door_3x7", 3, 7);
        door("wide_door_warehouse_door_4x7", 4, 7);
        door("wide_door_bulkhead_5x2", 5, 2);
        door("wide_door_garage_shutter_6x2", 6, 2);
        door("wide_door_loading_dock_7x2", 7, 2);
        door("wide_door_hangar_strip_8x2", 8, 2);
        door("wide_door_cargo_shutter_8x3", 8, 3);
        door("wide_door_long_vault_9x3", 9, 3);
        door("wide_door_corridor_seal_10x2", 10, 2);
        door("wide_door_riot_shutter_6x3", 6, 3);
        door("wide_door_blast_gate_7x4", 7, 4);
        door("wide_door_morgue_door_5x3", 5, 3);
        door("wide_door_great_hall_gate_9x5", 9, 5);
        door("wide_door_cellar_door_3x5", 3, 5);
        door("wide_door_cult_door_2x5", 2, 5);
        door("wide_door_tower_door_4x9", 4, 9);
        door("wide_door_needle_door_2x9", 2, 9);
        door("wide_door_cathedral_gate_5x8", 5, 8);
        door("wide_door_reactor_door_7x5", 7, 5);
        door("wide_door_silo_door_3x9", 3, 9);
        door("wide_door_coffin_door_1x3", 1, 3);
        door("wide_door_mega_gate_10x4", 10, 4);
        door("wide_door_boiler_door_4x3", 4, 3);
        door("wide_door_hangar_gate_8x6", 8, 6);
        door("wide_door_lab_door_3x4", 3, 4);
    }

    static void registerHaunt() {
        BunkerMod.structure("bloody_tiles", Block::new, false);
        BunkerMod.structure("bloody_bricks", Block::new, false);
        BunkerMod.structure("bloody_planks", Block::new, false);
        BunkerMod.structure("butcher_block", Block::new, false);
        BunkerMod.structure("bloody_steel_table", Block::new, false);
        BunkerMod.structure("bloody_floor_drain", Block::new, false);
        BunkerMod.structure("bloody_wallpaper", Block::new, false);
        BunkerMod.structure("bloody_hospital_wall", Block::new, false);
        BunkerMod.structure("blood_soaked_dirt", Block::new, false);
        effect("blood_pool_block", 0, EffectBlock.Kind.CRIMSON, SoundType.SLIME_BLOCK);
        BunkerMod.blood("blood_pool");
        BunkerMod.blood("blood_pool_large");
        BunkerMod.blood("blood_drips");
        BunkerMod.blood("blood_drips_long");
        BunkerMod.blood("blood_spray");
        BunkerMod.blood("arterial_spray");
        BunkerMod.blood("bloody_claw_marks");
        BunkerMod.blood("smeared_handprints");
        BunkerMod.blood("bloody_boot_prints");
        BunkerMod.blood("bloody_bare_footprints");
        BunkerMod.blood("blood_drag_smear");
        BunkerMod.blood("blood_trail");
        BunkerMod.blood("writing_help");
        BunkerMod.blood("writing_run");
        BunkerMod.blood("writing_behind_you");
        BunkerMod.blood("writing_get_out");
        BunkerMod.blood("writing_no");
        BunkerMod.blood("writing_leave");
        BunkerMod.blood("writing_dont_look");
        BunkerMod.blood("writing_he_sees");
        BunkerMod.blood("blood_splatter_a");
        BunkerMod.blood("blood_splatter_b");
        BunkerMod.blood("blood_splatter_c");
        BunkerMod.blood("blood_corner");
        BunkerMod.blood("blood_smear_wall");
        BunkerMod.blood("cobweb_corner");
        BunkerMod.blood("cobweb_wall");
        BunkerMod.blood("cobweb_thick");
        BunkerMod.blood("shadow_figure");
        BunkerMod.blood("ghost_handprints");
        BunkerMod.blood("child_drawing_house");
        BunkerMod.blood("child_drawing_family");
        BunkerMod.blood("scratched_tally");
        BunkerMod.blood("pentagram_floor");
        BunkerMod.blood("summoning_circle");
        BunkerMod.blood("rune_circle");
        BunkerMod.blood("salt_circle");
        BunkerMod.blood("cracked_face");
        BunkerMod.blood("eyes_in_the_dark");
        BunkerMod.blood("wall_crack");
        BunkerMod.blood("wall_crack_large");
        BunkerMod.blood("mold_patch");
        BunkerMod.blood("dark_mold_patch");
        BunkerMod.blood("missing_poster");
        BunkerMod.blood("burn_marks");
        BunkerMod.blood("water_stain");
        BunkerMod.blood("scattered_bones");
        BunkerMod.blood("ritual_runes");
        BunkerMod.blood("candle_wax_drips");
        BunkerMod.blood("rot_hole");
        BunkerMod.glowProp("gravestone", PropBlock.Kind.PROP, true, 0, 3, 0, 5, 13, 13, 11);
        BunkerMod.glowProp("old_coffin", PropBlock.Kind.PROP, true, 0, 1, 0, 0, 15, 5, 16);
        BunkerMod.glowProp("haunted_crib", PropBlock.Kind.PROP, true, 0, 1, 0, 1, 15, 12, 15);
        BunkerMod.glowProp("rocking_horse", PropBlock.Kind.PROP, false, 0, 2, 0, 3, 14, 14, 13);
        BunkerMod.glowProp("music_box", PropBlock.Kind.PROP, false, 0, 4, 0, 4, 12, 8, 12);
        BunkerMod.glowProp("ouija_board", PropBlock.Kind.PROP, false, 0, 2, 0, 3, 14, 2, 13);
        BunkerMod.glowProp("bloody_bathtub", PropBlock.Kind.PROP, true, 0, 0, 0, 2, 16, 7, 14);
        BunkerMod.glowProp("cracked_mirror", PropBlock.Kind.PROP, false, 0, 2, 1, 14.4, 14, 15, 16);
        BunkerMod.glowProp("watching_portrait", PropBlock.Kind.EYES, false, 0, 1, 1, 14.4, 15, 15, 16);
        BunkerMod.glowProp("antique_chair", PropBlock.Kind.PROP, false, 0, 3, 0, 3, 13, 16, 13);
        BunkerMod.glowProp("old_wheelchair", PropBlock.Kind.PROP, false, 0, 1, 0, 4, 15, 15, 12);
        BunkerMod.glowProp("hospital_bed", PropBlock.Kind.PROP, true, 0, 1, 0, 0, 15, 12, 16);
        BunkerMod.glowProp("iv_stand", PropBlock.Kind.PROP, false, 0, 4, 0, 4, 12, 16, 12);
        BunkerMod.glowProp("surgery_light", PropBlock.Kind.PROP, false, 13, 2, 12, 2, 14, 16, 14);
        BunkerMod.glowProp("operating_table", PropBlock.Kind.PROP, true, 0, 1, 0, 0, 15, 8, 16);
        BunkerMod.glowProp("bloody_teddy", PropBlock.Kind.PROP, false, 0, 3, 0, 5.9, 13, 11.5, 10);
        BunkerMod.glowProp("jack_in_the_box", PropBlock.Kind.PROP, false, 0, 4, 0, 4, 12, 14, 12);
        BunkerMod.glowProp("candelabra", PropBlock.Kind.CANDLES, false, 10, 3, 0, 5, 13, 13, 11);
        BunkerMod.glowProp("skull_pile", PropBlock.Kind.PROP, false, 0, 1, 0, 2, 14, 10, 10);
        BunkerMod.glowProp("hanging_chains", PropBlock.Kind.HOOK, false, 0, 4, 0, 7.5, 13.2, 16, 8.7);
        BunkerMod.glowProp("wall_shackles", PropBlock.Kind.PROP, false, 0, 3, 6, 13.5, 13, 16, 16);
        BunkerMod.glowProp("iron_maiden", PropBlock.Kind.PROP, true, 0, 3, 0, 2, 13, 16, 14);
        BunkerMod.glowProp("scarecrow", PropBlock.Kind.DOLL, false, 0, 2, 0, 6, 14, 16, 10);
        BunkerMod.glowProp("altar_slab", PropBlock.Kind.PROP, true, 0, 0, 0, 2, 16, 9, 14);
        BunkerMod.glowProp("mannequin", PropBlock.Kind.DOLL, false, 0, 2, 0, 6, 14, 16, 10);
        BunkerMod.glowProp("old_gramophone", PropBlock.Kind.RADIO, true, 0, 3, 0, 2, 14, 16, 13);
        BunkerMod.glowProp("wall_telephone", PropBlock.Kind.PHONE, true, 0, 2, 3, 12, 12, 12, 16);
        Block warning_beacon = BunkerMod.block("warning_beacon", p -> new PropBlock(PropBlock.Kind.ALARM, new double[] {4, 0, 4, 12, 8, 12}, false, p), BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.METAL).noOcclusion().randomTicks().lightLevel(state -> state.getValue(PropBlock.LIT) ? 12 : 0));
        BunkerMod.item("warning_beacon", p -> new BlockItem(warning_beacon, p), new Item.Properties().useBlockDescriptionPrefix());
        BunkerMod.glowProp("fog_machine", PropBlock.Kind.VENT, true, 0, 2, 0, 4, 15, 8, 12);
        BunkerMod.glowProp("morgue_drawers", PropBlock.Kind.LOCKER, true, 0, 1, 0, 2, 15, 16, 14);
    }
}
