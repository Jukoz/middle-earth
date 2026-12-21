package net.sevenstars.middleearth.entity.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.beard.PlayerBeard;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * How a player looks: either their own Minecraft skin with their race's 3D parts and hair on top, or a whole look
 * built from their race's NPC layers. Each {@link AppearanceSlot} holds an NPC pattern, palette or clothing id;
 * height is the SCALE chosen within the race's range (0 keeps the race's own). Saved with the player, kept through
 * death and synced to everyone. Replaces the Dwarven Grooming Kit's beard record, which is carried over on login.
 */
public record PlayerAppearance(boolean ownSkin, boolean female, Map<String, String> parts, float height) {
    public static final Codec<PlayerAppearance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.BOOL.optionalFieldOf("own_skin", true).forGetter(PlayerAppearance::ownSkin),
        Codec.BOOL.optionalFieldOf("female", false).forGetter(PlayerAppearance::female),
        Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("parts", Map.of()).forGetter(PlayerAppearance::parts),
        Codec.FLOAT.optionalFieldOf("height", 0F).forGetter(PlayerAppearance::height)
    ).apply(instance, PlayerAppearance::new));
    public static final PacketCodec<ByteBuf, PlayerAppearance> PACKET_CODEC = PacketCodec.tuple(
        PacketCodecs.BOOLEAN, PlayerAppearance::ownSkin,
        PacketCodecs.BOOLEAN, PlayerAppearance::female,
        PacketCodecs.<ByteBuf, String, String, Map<String, String>>map(HashMap::new, PacketCodecs.STRING, PacketCodecs.STRING, 32), PlayerAppearance::parts,
        PacketCodecs.FLOAT, PlayerAppearance::height,
        PlayerAppearance::new);

    public static final AttachmentType<PlayerAppearance> APPEARANCE = AttachmentRegistry.<PlayerAppearance>builder()
        .persistent(CODEC)
        .copyOnDeath()
        .syncWith(PACKET_CODEC, AttachmentSyncPredicate.all())
        .buildAndRegister(Identifier.of(MiddleEarth.MOD_ID, "appearance"));

    /** Players the server has offered the customisation screen to (onboarding, a kit, the mirror); one change each. */
    private static final Set<UUID> MAY_CUSTOMISE = new HashSet<>();

    public PlayerAppearance {
        parts = Map.copyOf(parts);
    }

    public static void register() {
        // Loads the class, which registers the attachment.
    }

    @Nullable
    public static PlayerAppearance of(PlayerEntity player) {
        return player.getAttached(APPEARANCE);
    }

    @Nullable
    public Identifier get(AppearanceSlot slot) {
        String value = parts.get(slot.key());
        return value == null || value.isEmpty() ? null : Identifier.tryParse(value);
    }

    /** Whether a slot is drawn: own-skin looks draw only the skin-safe parts. */
    @Nullable
    public Identifier shown(AppearanceSlot slot) {
        return ownSkin && !slot.skinSafe ? null : get(slot);
    }

    public PlayerAppearance with(AppearanceSlot slot, @Nullable Identifier value) {
        Map<String, String> copy = new HashMap<>(parts);
        if (value == null) {
            copy.remove(slot.key());
        } else {
            copy.put(slot.key(), value.toString());
        }
        return new PlayerAppearance(ownSkin, female, copy, height);
    }

    public PlayerAppearance withOwnSkin(boolean value) {
        return new PlayerAppearance(value, female, parts, height);
    }

    public PlayerAppearance withFemale(boolean value) {
        return new PlayerAppearance(ownSkin, value, parts, height);
    }

    public PlayerAppearance withHeight(float value) {
        return new PlayerAppearance(ownSkin, female, parts, value);
    }

    public EntityCategories category() {
        return female ? EntityCategories.FEMALE : EntityCategories.MALE;
    }

    /** Sets the player's SCALE to the chosen height, kept within the race's range (after the race's attributes). */
    public static void applyHeight(PlayerEntity player) {
        PlayerAppearance appearance = of(player);
        Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        if (appearance == null || race == null || appearance.height() <= 0) {
            return;
        }
        float[] range = AppearanceOptions.heightRange(race, appearance.category());
        if (range == null) {
            return;
        }
        EntityAttributeInstance scale = player.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(MathHelper.clamp(appearance.height(), range[0], range[1]));
        }
    }

    /** A Dwarven Grooming Kit beard becomes the same beard on the player's own skin. */
    public static void migrateBeard(PlayerEntity player) {
        PlayerBeard beard = player.getAttached(PlayerBeard.BEARD);
        if (beard == null) {
            return;
        }
        if (of(player) == null && beard.isValid()) {
            Map<String, String> parts = new HashMap<>();
            parts.put(AppearanceSlot.BEARD.key(), MiddleEarth.id("beard_" + beard.style()).toString());
            parts.put(AppearanceSlot.HAIR_COLOUR.key(), MiddleEarth.id(beard.colour() + "_and_" + beard.ornament()).toString());
            player.setAttached(APPEARANCE, new PlayerAppearance(true, false, parts, 0F));
        }
        player.removeAttached(PlayerBeard.BEARD);
    }

    /** On a change of race: the player keeps their own skin and gets a fresh roll of the new race's parts. */
    public static void resetForRace(PlayerEntity player, @Nullable Race race) {
        if (race == null) {
            player.removeAttached(APPEARANCE);
            return;
        }
        AppearanceOptions options = AppearanceOptions.of(player.getEntityWorld(), race.getId());
        PlayerAppearance fresh = options.randomise(race, EntityCategories.MALE, true, player.getRandom());
        if (fresh == null) {
            player.removeAttached(APPEARANCE);
        } else {
            player.setAttached(APPEARANCE, fresh);
        }
    }

    public static void allowCustomising(PlayerEntity player) {
        synchronized (MAY_CUSTOMISE) {
            MAY_CUSTOMISE.add(player.getUuid());
        }
    }

    /** Whether the player was offered the screen; the permission is used up. */
    public static boolean takeCustomising(PlayerEntity player) {
        synchronized (MAY_CUSTOMISE) {
            return MAY_CUSTOMISE.remove(player.getUuid());
        }
    }
}
