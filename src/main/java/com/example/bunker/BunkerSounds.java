package com.example.bunker;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class BunkerSounds {
    public static final SoundEvent HUM = register("hum");
    public static final SoundEvent STATIC = register("static");
    public static final SoundEvent WHISPER = register("whisper");
    public static final SoundEvent RING = register("ring");
    public static final SoundEvent SIREN = register("siren");

    public static final SoundEvent CREAK_OPEN = register("creak_open");
    public static final SoundEvent CREAK_CLOSE = register("creak_close");

    private static SoundEvent register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("bunker", name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private BunkerSounds() {
    }
}
