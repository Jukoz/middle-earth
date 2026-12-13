package net.sevenstars.middleearth.resources.datas.common;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum EntityCategories implements StringIdentifiable {
    SHARED,
    MALE,
    FEMALE;

    public static final Codec<EntityCategories> CODEC = StringIdentifiable.<EntityCategories>createCodec(EntityCategories::values);

    @Override
    public String asString() {
        return name().toLowerCase();
    }
}
