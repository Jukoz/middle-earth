package net.sevenstars.middleearth.features.carving;

import com.mojang.serialization.Codec;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.rings.RingScript;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The scripts a stone carving can be cut in. Tengwar, Black Speech and Moria reuse a ring-lore {@link RingScript} for font
 * and transliteration; Angerthas Erebor has its own runes ({@link AngerthasErebor}); Latin is the plain font.
 */
public enum CarvingScript implements StringIdentifiable {
    LATIN("latin", null, false),
    TENGWAR_GENERAL("tengwar_general", RingScript.NUMENOREAN, true),
    TENGWAR_BELERIAND("tengwar_beleriand", RingScript.BELERIAND, true),
    BLACK_SPEECH("black_speech", RingScript.RING_INSCRIPTION, false),
    ANGERTHAS_MORIA("angerthas_moria", RingScript.ANGERTHAS_MORIA, true),
    ANGERTHAS_EREBOR("angerthas_erebor", null, true);

    public static final Codec<CarvingScript> CODEC = StringIdentifiable.createCodec(CarvingScript::values);
    private static final Identifier EREBOR_FONT = MiddleEarth.id("cirth_erebor");

    private final String name;
    private final @Nullable RingScript ring;
    private final boolean ithildin;

    CarvingScript(String name, @Nullable RingScript ring, boolean ithildin) {
        this.name = name;
        this.ring = ring;
        this.ithildin = ithildin;
    }

    /** The script's font, or null for plain Latin letters. */
    public @Nullable Identifier font() {
        return this == ANGERTHAS_EREBOR ? EREBOR_FONT : ring == null ? null : ring.font();
    }

    public List<RingScript.Glyph> write(String word) {
        if (this == ANGERTHAS_EREBOR) return AngerthasErebor.write(word);
        return ring == null ? List.of() : ring.write(word);
    }

    /** What stands between words: Erebor sets a dot (as on the title page of the Red Book), the rest a space. */
    public char wordDivider() {
        return this == ANGERTHAS_EREBOR ? AngerthasErebor.DOT : 0;
    }

    /** Elven and Dwarven scripts may be cut in ithildin; Black Speech never. */
    public boolean allowsIthildin() {
        return ithildin;
    }

    public CarvingScript next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static CarvingScript byName(String name) {
        for (CarvingScript script : values()) {
            if (script.name.equals(name)) return script;
        }
        return LATIN;
    }

    @Override
    public String asString() {
        return name;
    }
}
