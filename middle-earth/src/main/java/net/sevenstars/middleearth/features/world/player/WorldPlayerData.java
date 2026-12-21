package net.sevenstars.middleearth.features.world.player;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A player's World Update data, saved in their own file and kept through death. Each stage registers a Section;
 * sections decode on first use, and unknown ones are kept as-is. Server thread only.
 */
public final class WorldPlayerData {
    public static final int VERSION = 1;

    public record Section<T>(String key, Codec<T> codec, Supplier<T> empty) {}

    public static final Codec<WorldPlayerData> CODEC = NbtCompound.CODEC.xmap(WorldPlayerData::fromNbt, WorldPlayerData::toNbt);

    public static final AttachmentType<WorldPlayerData> ATTACHMENT = AttachmentRegistry.<WorldPlayerData>builder()
            .persistent(CODEC)
            .copyOnDeath()
            .initializer(WorldPlayerData::new)
            .buildAndRegister(MiddleEarth.id("world_player_data"));

    private int version = VERSION;
    private final NbtCompound stored = new NbtCompound();
    private final Map<String, Object> live = new HashMap<>();

    public static void register() {
    }

    public static WorldPlayerData of(PlayerEntity player) {
        return player.getAttachedOrCreate(ATTACHMENT);
    }

    public int version() {
        return version;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Section<T> section) {
        Object value = live.get(section.key());
        if (value == null) {
            NbtElement nbt = stored.get(section.key());
            value = nbt == null ? section.empty().get()
                    : section.codec().parse(NbtOps.INSTANCE, nbt)
                        .resultOrPartial(e -> MiddleEarth.LOGGER.logError("Bad player data section " + section.key() + ": " + e))
                        .orElseGet(section.empty());
            live.put(section.key(), value);
        }
        return (T) value;
    }

    public <T> void set(Section<T> section, T value) {
        live.put(section.key(), value);
    }

    private static WorldPlayerData fromNbt(NbtCompound nbt) {
        WorldPlayerData data = new WorldPlayerData();
        data.version = nbt.getInt("version", VERSION);
        nbt.getCompound("sections").ifPresent(sections -> data.stored.copyFrom(sections));
        return data;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private NbtCompound toNbt() {
        NbtCompound sections = stored.copy();
        live.forEach((key, value) -> {
            Section section = SectionCodecs.get(key);
            if (section != null)
                section.codec().encodeStart(NbtOps.INSTANCE, value).result().ifPresent(n -> sections.put(key, (NbtElement) n));
        });
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("version", VERSION);
        nbt.put("sections", sections);
        return nbt;
    }

    private static final class SectionCodecs {
        private static final Map<String, Section<?>> BY_KEY = new HashMap<>();

        static Section<?> get(String key) {
            return BY_KEY.get(key);
        }
    }

    public static <T> Section<T> registerSection(String key, Codec<T> codec, Supplier<T> empty) {
        Section<T> section = new Section<>(key, codec, empty);
        SectionCodecs.BY_KEY.put(key, section);
        return section;
    }
}
