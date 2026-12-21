package net.sevenstars.middleearth.features.world.event;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

/** Player actions deeds, quests and witnesses react to. TALK, TRADE and GIVE fire from later stages. */
public enum WorldEventType implements StringIdentifiable {
    KILL, PICKUP, CRAFT, BLOCK_BREAK, BLOCK_PLACE, REGION_ENTER, TALK, TRADE, GIVE;

    public static final Codec<WorldEventType> CODEC = StringIdentifiable.createCodec(WorldEventType::values);

    @Override
    public String asString() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
