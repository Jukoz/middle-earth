package net.sevenstars.middleearth.resources.datas.common;

import com.mojang.serialization.Codec;
import org.apache.commons.lang3.EnumUtils;

public enum AffinityLevel {
    HOSTILE,
    NEUTRAL,
    FRIENDLY,
    ALLY;

    public static final Codec<AffinityLevel> CODEC = Codec.stringResolver(AffinityLevel::name,
            name -> EnumUtils.getEnumIgnoreCase(AffinityLevel.class, name));
}
