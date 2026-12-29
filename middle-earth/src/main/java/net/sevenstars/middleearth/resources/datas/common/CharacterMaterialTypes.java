package net.sevenstars.middleearth.resources.datas.common;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

public enum CharacterMaterialTypes implements StringIdentifiable {
    SKIN,
    EYE,
    HAIR;

    public static final Codec<CharacterMaterialTypes> CODEC = StringIdentifiable.createCodec(CharacterMaterialTypes::values);

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
