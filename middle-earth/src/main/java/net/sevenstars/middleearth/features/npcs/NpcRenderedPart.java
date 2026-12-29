package net.sevenstars.middleearth.features.npcs;

import com.mojang.serialization.Codec;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;

import java.util.Locale;

public enum NpcRenderedPart implements StringIdentifiable {
    BODY(CharacterMaterialTypes.SKIN, Folder.SKINS),
    HEAD(CharacterMaterialTypes.SKIN, Folder.SKINS),
    FEET(CharacterMaterialTypes.SKIN, Folder.SKINS),
    EAR(CharacterMaterialTypes.SKIN, Folder.SKINS),
    NOSE(CharacterMaterialTypes.SKIN, Folder.SKINS),
    SCAR(CharacterMaterialTypes.SKIN, Folder.SKINS),
    EYE(CharacterMaterialTypes.EYE, Folder.EYES),
    EYE_EMISSIVE(null, Folder.EYES),
    HAIR(CharacterMaterialTypes.HAIR, Folder.HAIRS),
    HAIR_ADDON(null, Folder.HAIRS),
    EYEBROW(CharacterMaterialTypes.HAIR, Folder.HAIRS),
    BEARD(CharacterMaterialTypes.HAIR, Folder.HAIRS),
    BEARD_ADDON(null, Folder.HAIRS),
    CLOTHING_BASE(null, Folder.CLOTHES + "base/"),
    CLOTHING_OVER(null, Folder.CLOTHES + "over/"),
    CLOTHING_EXTRA(null, Folder.CLOTHES + "extra/"),
    SIMPLIFIED_SKIN(null, Folder.SIMPLIFIED),
    SIMPLIFIED_EAR(null, Folder.SIMPLIFIED),
    SIMPLIFIED_FEET(null, Folder.SIMPLIFIED),
    SIMPLIFIED_HAIR(null, Folder.SIMPLIFIED);

    // Sprite folders in the character atlas
    private static final class Folder {
        static final String SKINS = "character/skins/";
        static final String EYES = "character/eyes/";
        static final String HAIRS = "character/hairs/";
        static final String CLOTHES = "character/clothes/";
        static final String SIMPLIFIED = "character/simplified/";
    }

    public static final Codec<NpcRenderedPart> CODEC = StringIdentifiable.createCodec(NpcRenderedPart::values);

    // What colours the pattern the preset rolls for the part, null for a part that has none (taken from another part, clothing, simplified)
    private final CharacterMaterialTypes material;
    // Where the sprites of the part are in the character atlas
    private final String prefix;

    NpcRenderedPart(CharacterMaterialTypes material, String prefix) {
        this.material = material;
        this.prefix = prefix;
    }

    public CharacterMaterialTypes material() {
        return material;
    }

    // The sprite id in the atlas of a texture id
    public Identifier sprite(Identifier id) {
        return id.withPrefixedPath(prefix);
    }

    // Drawn bright whatever the light, as the glowing eyes are
    public boolean emissive() {
        return this == EYE_EMISSIVE;
    }

    // What is drawn in its place when simplified, null if nothing is
    public NpcRenderedPart simplified() {
        return switch(this) {
            case BODY -> SIMPLIFIED_SKIN;
            case EAR -> SIMPLIFIED_EAR;
            case FEET -> SIMPLIFIED_FEET;
            case HAIR_ADDON -> SIMPLIFIED_HAIR;
            default -> null;
        };
    }

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
