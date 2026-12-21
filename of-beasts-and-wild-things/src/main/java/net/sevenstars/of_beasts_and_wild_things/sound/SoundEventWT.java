package net.sevenstars.of_beasts_and_wild_things.sound;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.sevenstars.of_beasts_and_wild_things.OfBeastsAndWildThings;

public class SoundEventWT {
    // DEER
    public static SoundEvent DEER_DEATH = registerSoundEvent("deer_death");
    public static SoundEvent DEER_GRUNT = registerSoundEvent("deer_grunt");
    public static SoundEvent DEER_IDLE = registerSoundEvent("deer_idle");

    // SWAN
    public static SoundEvent SWAN_IDLE = registerSoundEvent("swan_idle");
    public static SoundEvent SWAN_HURT = registerSoundEvent("swan_hurt");
    public static SoundEvent SWAN_STEP = registerSoundEvent("swan_step");
    public static SoundEvent SWAN_DEATH = registerSoundEvent("swan_death");

    // DUCK
    public static SoundEvent DUCK_IDLE = registerSoundEvent("duck_idle");

    private static SoundEvent registerSoundEvent(String name) {
        Identifier id = Identifier.of(OfBeastsAndWildThings.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void register() {
        OfBeastsAndWildThings.logRegistryMsg("Sound Events");
    }
}
