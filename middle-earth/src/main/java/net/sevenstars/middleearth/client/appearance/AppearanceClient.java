package net.sevenstars.middleearth.client.appearance;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.appearance.AppearanceSlot;
import net.sevenstars.middleearth.entity.appearance.PlayerAppearance;
import net.sevenstars.middleearth.registries.AtlasesME;
import net.sevenstars.middleearth.registries.CharacterPatternsRegistryME;
import net.sevenstars.middleearth.registries.CharacterClothesRegistryME;
import net.sevenstars.middleearth.resources.datas.common.CharacterPatternTypes;
import net.sevenstars.middleearth.resources.datas.texture_presets.CharacterTexturePattern;
import net.sevenstars.middleearth.resources.datas.texture_presets.TexturePresetDataPool;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * The client's side of player appearances: whose look to draw (the one being edited on the customisation screen
 * for oneself, else the synced one) and the character atlas sprites it is made of, worked out once per look.
 */
@Environment(EnvType.CLIENT)
public final class AppearanceClient {
    private static final Map<PlayerAppearance, Sprites> CACHE = new HashMap<>();
    @Nullable private static PlayerAppearance preview;

    private AppearanceClient() {
    }

    /** The look being edited, shown on the local player while the screen is open (null to stop). */
    public static void setPreview(@Nullable PlayerAppearance appearance) {
        preview = appearance;
    }

    @Nullable
    public static PlayerAppearance of(int entityId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return null;
        }
        if (preview != null && client.player != null && client.player.getId() == entityId) {
            return preview;
        }
        Entity entity = client.world.getEntityById(entityId);
        return entity instanceof PlayerEntity player ? PlayerAppearance.of(player) : null;
    }

    /** Whether this player is drawn wholly from NPC layers (their own skin is then not drawn). */
    public static boolean usesNpcSkin(int entityId) {
        PlayerAppearance appearance = of(entityId);
        return appearance != null && !appearance.ownSkin() && appearance.get(AppearanceSlot.BODY) != null;
    }

    public static Sprites sprites(PlayerAppearance appearance) {
        if (CACHE.size() > 256) {
            CACHE.clear();
        }
        return CACHE.computeIfAbsent(appearance, Sprites::of);
    }

    /** The atlas sprite ids of one look; null where a layer is not drawn. */
    public record Sprites(@Nullable Identifier body, @Nullable Identifier head, @Nullable Identifier eyes,
                          @Nullable Identifier eyebrows, @Nullable Identifier scar, @Nullable Identifier beard,
                          @Nullable Identifier beardAddon, @Nullable Identifier hair, @Nullable Identifier hairAddon,
                          @Nullable Identifier ears, @Nullable Identifier nose, @Nullable Identifier feet,
                          @Nullable Identifier clothesBase, @Nullable Identifier clothesOver, @Nullable Identifier clothesExtra) {
        static Sprites of(PlayerAppearance look) {
            Identifier skin = look.get(AppearanceSlot.SKIN);
            Identifier hairColour = look.get(AppearanceSlot.HAIR_COLOUR);
            Identifier eyeColour = look.get(AppearanceSlot.EYE_COLOUR);
            boolean npc = !look.ownSkin() && look.get(AppearanceSlot.BODY) != null;
            Identifier base = look.shown(AppearanceSlot.CLOTHES_BASE);
            Identifier over = look.shown(AppearanceSlot.CLOTHES_OVER);
            Identifier extra = look.shown(AppearanceSlot.CLOTHES_EXTRA);
            if (npc && base == null && over == null && extra == null) {
                base = CharacterClothesRegistryME.Base.THONG_BROWN;
            }
            return new Sprites(
                layer(look.shown(AppearanceSlot.BODY), skin, AtlasesME.SKIN_PREFIX),
                layer(look.shown(AppearanceSlot.HEAD), skin, AtlasesME.SKIN_PREFIX),
                layer(look.shown(AppearanceSlot.EYES), eyeColour, AtlasesME.EYE_PREFIX),
                layer(look.shown(AppearanceSlot.EYEBROWS), hairColour, AtlasesME.HAIR_PREFIX),
                layer(look.shown(AppearanceSlot.SCAR), skin, AtlasesME.SKIN_PREFIX),
                layer(look.shown(AppearanceSlot.BEARD), hairColour, AtlasesME.HAIR_PREFIX),
                addon(CharacterPatternTypes.BEARD, look.shown(AppearanceSlot.BEARD), hairColour),
                layer(look.shown(AppearanceSlot.HAIR), hairColour, AtlasesME.HAIR_PREFIX),
                addon(CharacterPatternTypes.HAIR, look.shown(AppearanceSlot.HAIR), hairColour),
                layer(look.shown(AppearanceSlot.EARS), skin, AtlasesME.SKIN_PREFIX),
                layer(look.shown(AppearanceSlot.NOSE), skin, AtlasesME.SKIN_PREFIX),
                layer(look.shown(AppearanceSlot.FEET), skin, AtlasesME.SKIN_PREFIX),
                clothing(base, AtlasesME.CLOTHES_BASE_PREFIX),
                clothing(over, AtlasesME.CLOTHES_OVER_PREFIX),
                clothing(extra, AtlasesME.CLOTHES_EXTRA_PREFIX));
        }

        @Nullable
        private static Identifier layer(@Nullable Identifier pattern, @Nullable Identifier material, Identifier prefix) {
            Identifier id = TexturePresetDataPool.buildId(pattern, material);
            return id == null ? null : MiddleEarth.appendPrefix(id, prefix);
        }

        @Nullable
        private static Identifier addon(CharacterPatternTypes type, @Nullable Identifier pattern, @Nullable Identifier material) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (pattern == null || material == null || client.world == null) {
                return null;
            }
            var entry = CharacterPatternsRegistryME.get(client.world.getRegistryManager(), type, pattern);
            if (entry.isEmpty() || !(entry.get().value() instanceof CharacterTexturePattern found) || !Boolean.TRUE.equals(found.hasAddonRawValue())) {
                return null;
            }
            return MiddleEarth.appendPrefix(TexturePresetDataPool.buildAddonId(pattern, material), AtlasesME.HAIR_PREFIX);
        }

        @Nullable
        private static Identifier clothing(@Nullable Identifier id, Identifier prefix) {
            return id == null ? null : MiddleEarth.appendPrefix(id, prefix);
        }
    }
}
