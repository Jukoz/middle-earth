package net.sevenstars.middleearth.entity.appearance;

import net.sevenstars.middleearth.resources.datas.common.CharacterMaterialTypes;
import net.sevenstars.middleearth.resources.datas.common.CharacterPatternTypes;
import org.jetbrains.annotations.Nullable;

/**
 * One choice on the customisation screen: an NPC texture pattern, a palette (material) or a clothing layer.
 * Slots marked skin-safe sit on top of any skin, so they are the ones kept when a player wears their own skin.
 */
public enum AppearanceSlot {
    SKIN(null, CharacterMaterialTypes.SKIN, true),
    BODY(CharacterPatternTypes.BODY, null, false),
    HEAD(CharacterPatternTypes.HEAD, null, false),
    EYES(CharacterPatternTypes.EYE, null, false),
    EYE_COLOUR(null, CharacterMaterialTypes.EYE, false),
    EYEBROWS(CharacterPatternTypes.EYEBROW, null, false),
    EARS(CharacterPatternTypes.EAR, null, true),
    NOSE(CharacterPatternTypes.NOSE, null, true),
    SCAR(CharacterPatternTypes.SCAR, null, false),
    FEET(CharacterPatternTypes.FEET, null, true),
    HAIR(CharacterPatternTypes.HAIR, null, true),
    HAIR_COLOUR(null, CharacterMaterialTypes.HAIR, true),
    BEARD(CharacterPatternTypes.BEARD, null, true),
    CLOTHES_BASE(null, null, false),
    CLOTHES_OVER(null, null, false),
    CLOTHES_EXTRA(null, null, false);

    @Nullable public final CharacterPatternTypes pattern;
    @Nullable public final CharacterMaterialTypes material;
    public final boolean skinSafe;

    AppearanceSlot(@Nullable CharacterPatternTypes pattern, @Nullable CharacterMaterialTypes material, boolean skinSafe) {
        this.pattern = pattern;
        this.material = material;
        this.skinSafe = skinSafe;
    }

    public String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean isClothing() {
        return pattern == null && material == null;
    }

    /** Scars and the outer clothing layers can always be left off; other slots only where an NPC pool allows it. */
    public boolean alwaysOptional() {
        return this == SCAR || this == CLOTHES_OVER || this == CLOTHES_EXTRA;
    }
}
