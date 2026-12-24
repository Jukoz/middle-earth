package net.sevenstars.middleearth.features.instruments;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.ArrayList;
import java.util.List;

/**
 * The four ruin instruments and the notes each can sound. Every note is its own recorded sound event.
 *
 * <p>Harp and flute are chromatic: number keys 1-8 play a major scale from the lowest note, Shift plays the same
 * keys an octave up, and Ctrl raises the note a semitone. The signal horn has only the five open notes of a valveless horn
 * (harmonics 2 to 6), and the drum has four strikes. Players hear each other's notes up to {@link #range} blocks.
 */
public enum InstrumentKind {
    SIGNAL_HORN("signal_horn", 128f, fixed("1", "2", "3", "4", "5")),
    HARP("harp", 48f, chromatic("c4", 26)),
    FLUTE("flute", 48f, chromatic("c5", 21)),
    DRUM("drum", 48f, fixed("centre", "edge", "rim", "muffled"));

    public final String id;
    public final float range;
    /** Note names in playing order; for chromatic kinds, index = semitones above the lowest note. */
    public final List<String> notes;
    private final boolean chromatic;
    private final List<SoundEvent> sounds = new ArrayList<>();

    InstrumentKind(String id, float range, Notes notes) {
        this.id = id;
        this.range = range;
        this.notes = notes.names;
        this.chromatic = notes.chromatic;
    }

    public boolean isChromatic() {
        return chromatic;
    }

    public int noteCount() {
        return notes.size();
    }

    public SoundEvent sound(int note) {
        return sounds.get(note);
    }

    /**
     * The note for a number key (1-based), or -1 when it is outside the instrument's range.
     * Chromatic kinds read a major-scale step; Shift adds an octave and Ctrl a semitone.
     */
    public int noteForKey(int digit, boolean shift, boolean ctrl) {
        if (digit < 1) return -1;
        if (!chromatic) return digit <= notes.size() ? digit - 1 : -1;
        if (digit > 8) return -1;
        int step = digit - 1 + (shift ? 7 : 0);
        int semis = 12 * (step / 7) + Scale.MAJOR[step % 7] + (ctrl ? 1 : 0);
        return semis < notes.size() ? semis : -1;
    }

    /** True for chromatic notes that sit on a white key of the scale (no sharp). */
    public boolean isNatural(int note) {
        return !chromatic || !notes.get(note).contains("s");
    }

    static void registerSounds() {
        for (InstrumentKind kind : values()) {
            for (String note : kind.notes) {
                var id = MiddleEarth.id(kind.id + "." + note);
                kind.sounds.add(Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id, kind.range)));
            }
        }
    }

    // held apart from the enum so the constants can read it while they are being built
    private static final class Scale {
        /** Semitone steps of a major scale, one octave. */
        static final int[] MAJOR = {0, 2, 4, 5, 7, 9, 11};
        static final String[] NOTE_NAMES = {"c", "cs", "d", "ds", "e", "f", "fs", "g", "gs", "a", "as", "b"};
    }

    private record Notes(List<String> names, boolean chromatic) { }

    private static Notes fixed(String... names) {
        return new Notes(List.of(names), false);
    }

    /** Count semitones upward from a note like "c4". */
    private static Notes chromatic(String lowest, int count) {
        int start = indexOf(lowest.substring(0, lowest.length() - 1)) + 12 * Integer.parseInt(lowest.substring(lowest.length() - 1));
        List<String> names = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int m = start + i;
            names.add(Scale.NOTE_NAMES[m % 12] + (m / 12));
        }
        return new Notes(List.copyOf(names), true);
    }

    private static int indexOf(String name) {
        for (int i = 0; i < Scale.NOTE_NAMES.length; i++) if (Scale.NOTE_NAMES[i].equals(name)) return i;
        throw new IllegalArgumentException(name);
    }
}
