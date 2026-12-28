package net.sevenstars.middleearth.resources.datas.common;

import net.sevenstars.middleearth.MiddleEarth;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Locale;

public enum RaceType {
    NONE,
    HUMAN,
    HOBBIT,
    DWARF,
    ELF,
    ORC,
    URUK,
    GOBLIN,
    SNAGA,
    BEAST,
    OTHER;

    @Override
    public String toString() {
        return super.toString().toLowerCase(Locale.ROOT);
    }

    public MutableText getName() {
        return Text.translatable("race_type.".concat(Identifier.of(MiddleEarth.MOD_ID, toString()).toTranslationKey()));
    }
}
