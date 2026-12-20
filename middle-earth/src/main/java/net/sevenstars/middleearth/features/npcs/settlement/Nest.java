package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

public enum Nest implements StringIdentifiable {
    FOLK("Folk: ordinary residents, sometimes militia"),
    WORKER("Worker: an ordinary resident who is never militia. Give them a job"),
    SOLDIER("Soldier: the garrison's rank and file"),
    ELITE("Elite: the garrison's best"),
    GUARD("Guard: keeps watch. Set the watch to split the shifts"),
    LEADER("Leader: the one in charge. Usually the lord job"),
    PRISONER("Prisoner: a cell. Give it the prisoner job"),
    BANDIT("Bandit: thieves, thugs and the odd mercenary"),
    MERCENARY("Mercenary: hired swords"),
    THUG("Thug: brigand muscle"),
    WARRIOR("Warrior: a fighter living among the others"),
    SHIRRIFF("Shirriff: the Shire's watchmen");

    public static final StringIdentifiable.EnumCodec<Nest> CODEC = StringIdentifiable.createCodec(Nest::values);

    private final String hint;

    Nest(String hint) {
        this.hint = hint;
    }

    public String hint() {
        return hint;
    }

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
