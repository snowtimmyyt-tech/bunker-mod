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

    public static final SoundEvent HEARTBEAT = register("heartbeat");
    public static final SoundEvent BREATH = register("breath");
    public static final SoundEvent INTERCOM = register("intercom");
    public static final SoundEvent DRONE = register("drone");
    public static final SoundEvent LOG_1 = register("log_1");
    public static final SoundEvent LOG_2 = register("log_2");
    public static final SoundEvent LOG_3 = register("log_3");
    public static final SoundEvent[] LOGS = {LOG_1, LOG_2, LOG_3};

    public static final SoundEvent CREAK_OPEN = register("creak_open");
    public static final SoundEvent CREAK_CLOSE = register("creak_close");

    private static SoundEvent register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("bunker", name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private BunkerSounds() {
    }
}
