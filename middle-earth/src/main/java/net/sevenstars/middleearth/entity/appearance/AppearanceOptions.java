package net.sevenstars.middleearth.entity.appearance;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.api.dtos.WeightedIdentifier;
import net.sevenstars.api.dtos.WeightedPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePool;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePoolElement;
import net.sevenstars.middleearth.resources.datas.common.EntityCategories;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.resources.datas.texture_presets.ClothingPreset;
import net.sevenstars.middleearth.resources.datas.texture_presets.ClothingSelection;
import net.sevenstars.middleearth.resources.datas.texture_presets.TexturePresetDataPool;
import net.sevenstars.middleearth.resources.datas.texture_presets.WeightedClothingPresetHolder;
import net.sevenstars.middleearth.resources.datas.texture_presets.WeightedTexturePresetHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a race's players may look like: the union of everything its NPC classes can roll, across all its factions,
 * per category (male / female, each with the shared presets added, as NPCs get them). Built from the synced
 * registries, so the client's screen and the server's check agree. Randomising rolls a whole NPC look.
 */
public final class AppearanceOptions {
    private static final Identifier EMPTY = Identifier.of("empty");
    private static final Identifier SCALE = Identifier.of("minecraft", "scale");
    private static final String AND = "_and_";

    private final Map<EntityCategories, Map<AppearanceSlot, Set<Identifier>>> choices = new EnumMap<>(EntityCategories.class);
    private final Map<EntityCategories, Set<AppearanceSlot>> optional = new EnumMap<>(EntityCategories.class);
    private final List<TexturePresetDataPool> pools = new ArrayList<>();
    /** Men show their own ears: only the other races get 3D ears over a player's own skin. */
    private boolean ownSkinEars = true;

    private AppearanceOptions() {
    }

    public static AppearanceOptions of(World world, Identifier raceId) {
        AppearanceOptions options = new AppearanceOptions();
        Race race = RaceLookup.getRace(world, raceId);
        options.ownSkinEars = race == null || race.getRaceType() != RaceType.HUMAN;
        for (NpcClass npcClass : world.getRegistryManager().getOrThrow(DynamicRegistriesME.NPC_CLASS)) {
            if (!raceId.equals(npcClass.getRace())) {
                continue;
            }
            TexturePresetDataPool pool = npcClass.getNpcTextureData(world);
            if (pool == null || options.pools.contains(pool)) {
                continue;
            }
            options.pools.add(pool);
            WeightedPool<WeightedTexturePresetHolder> shared = pool.getPresets(EntityCategories.SHARED);
            for (EntityCategories category : List.of(EntityCategories.MALE, EntityCategories.FEMALE)) {
                WeightedPool<WeightedTexturePresetHolder> own = pool.getPresets(category);
                if (own == null) {
                    continue;
                }
                options.collect(category, own);
                if (shared != null) {
                    options.collect(category, shared);
                }
            }
        }
        // Any race with hair may wear every registered hair colour and adornment, pack-added ones included.
        List<Identifier> allHair = new ArrayList<>(world.getRegistryManager().getOrThrow(DynamicRegistriesME.HAIR_MATERIAL).getIds());
        allHair.sort(java.util.Comparator.comparing(Identifier::toString));
        for (Map<AppearanceSlot, Set<Identifier>> slots : options.choices.values()) {
            Set<Identifier> hair = slots.get(AppearanceSlot.HAIR_COLOUR);
            if (hair != null && !hair.isEmpty()) {
                hair.addAll(allHair);
            }
        }
        return options;
    }

    /** Hair materials are named "colour_and_adornment"; one without "_and_" is a plain colour. */
    public static String hairColour(Identifier material) {
        String path = material.getPath();
        int at = path.lastIndexOf(AND);
        return at < 0 ? path : path.substring(0, at);
    }

    public static String hairAdornment(Identifier material) {
        String path = material.getPath();
        int at = path.lastIndexOf(AND);
        return at < 0 ? "" : path.substring(at + AND.length());
    }

    private void collect(EntityCategories category, WeightedPool<WeightedTexturePresetHolder> presets) {
        Map<AppearanceSlot, Set<Identifier>> slots = choices.computeIfAbsent(category, c -> new EnumMap<>(AppearanceSlot.class));
        Set<AppearanceSlot> none = optional.computeIfAbsent(category, c -> java.util.EnumSet.noneOf(AppearanceSlot.class));
        if (presets.elements == null) {
            return;
        }
        for (WeightedTexturePresetHolder preset : presets.elements) {
            for (AppearanceSlot slot : AppearanceSlot.values()) {
                if (slot.isClothing()) {
                    continue;
                }
                WeightedPool<WeightedIdentifier> values = slot.pattern != null ? preset.getPatterns(slot.pattern) : preset.getMaterials(slot.material);
                add(slots, none, slot, values);
            }
            WeightedPool<WeightedClothingPresetHolder> clothes = preset.getClothes();
            if (clothes != null && clothes.elements != null) {
                for (WeightedClothingPresetHolder holder : clothes.elements) {
                    ClothingPreset outfit = holder.getItem();
                    add(slots, none, AppearanceSlot.CLOTHES_BASE, outfit.bases);
                    add(slots, none, AppearanceSlot.CLOTHES_OVER, outfit.overs);
                    add(slots, none, AppearanceSlot.CLOTHES_EXTRA, outfit.extras);
                }
            }
        }
    }

    private static void add(Map<AppearanceSlot, Set<Identifier>> slots, Set<AppearanceSlot> none, AppearanceSlot slot,
                            @Nullable WeightedPool<WeightedIdentifier> values) {
        if (values == null || values.elements == null) {
            return;
        }
        for (WeightedIdentifier value : values.elements) {
            if (value == null || value.getItem() == null || EMPTY.equals(value.getItem())) {
                none.add(slot);
            } else {
                slots.computeIfAbsent(slot, s -> new LinkedHashSet<>()).add(value.getItem());
            }
        }
    }

    public boolean hasCategory(EntityCategories category) {
        return choices.containsKey(category);
    }

    /**
     * The choices for a slot, with null first when it can be left off; empty when the slot is not offered. Over a
     * player's own skin only the skin-safe slots are offered, and the nose can always be left off there.
     */
    public List<Identifier> choices(EntityCategories category, AppearanceSlot slot, boolean ownSkin) {
        List<Identifier> list = new ArrayList<>();
        if (ownSkin && (!slot.skinSafe || (slot == AppearanceSlot.EARS && !ownSkinEars))) {
            return list;
        }
        Set<Identifier> values = choices.getOrDefault(category, Map.of()).get(slot);
        if (values == null || values.isEmpty()) {
            return list;
        }
        if (slot.alwaysOptional() || (ownSkin && slot == AppearanceSlot.NOSE) || optional.getOrDefault(category, Set.of()).contains(slot)) {
            list.add(null);
        }
        list.addAll(values);
        return list;
    }

    /** The server's check: every part shown is one this race's NPCs can have, and the height is in range. */
    public boolean allows(PlayerAppearance appearance, Race race) {
        EntityCategories category = appearance.category();
        if (!hasCategory(category)) {
            return false;
        }
        for (AppearanceSlot slot : AppearanceSlot.values()) {
            String raw = appearance.parts().get(slot.key());
            Identifier value = appearance.get(slot);
            if (raw != null && !raw.isEmpty() && value == null) {
                return false;
            }
            List<Identifier> list = choices(category, slot, appearance.ownSkin());
            if (appearance.ownSkin() && list.isEmpty()) {
                continue;
            }
            if (value == null ? !list.isEmpty() && !list.contains(null) : !list.contains(value)) {
                return false;
            }
        }
        if (appearance.height() > 0) {
            float[] range = heightRange(race, category);
            return range != null && appearance.height() >= range[0] - 1.0E-4F && appearance.height() <= range[1] + 1.0E-4F;
        }
        return true;
    }

    /** A whole look rolled as an NPC of this race would be, or null when the race has no NPC looks. */
    @Nullable
    public PlayerAppearance randomise(Race race, EntityCategories wanted, boolean ownSkin, Random random) {
        EntityCategories category = hasCategory(wanted) ? wanted
            : hasCategory(EntityCategories.MALE) ? EntityCategories.MALE : EntityCategories.FEMALE;
        List<TexturePresetDataPool> usable = new ArrayList<>();
        for (TexturePresetDataPool pool : pools) {
            if (pool.getPresets(category) != null && pool.getPresets(EntityCategories.SHARED) != null) {
                usable.add(pool);
            }
        }
        if (usable.isEmpty()) {
            return null;
        }
        TexturePresetDataPool.Identity identity = TexturePresetDataPool.Identity.create(usable.get(random.nextInt(usable.size())), category);
        if (identity == null) {
            return null;
        }
        Map<String, String> parts = new HashMap<>();
        for (AppearanceSlot slot : AppearanceSlot.values()) {
            Identifier value = null;
            if (slot.pattern != null) {
                value = TexturePresetDataPool.getRawPattern(identity, slot.pattern);
            } else if (slot.material != null) {
                value = TexturePresetDataPool.getRawMaterial(identity, slot.material);
            }
            if (value != null && !EMPTY.equals(value)) {
                parts.put(slot.key(), value.toString());
            }
        }
        ClothingSelection clothes = TexturePresetDataPool.getClothing(identity);
        if (clothes.base() != null) parts.put(AppearanceSlot.CLOTHES_BASE.key(), clothes.base().toString());
        if (clothes.over() != null) parts.put(AppearanceSlot.CLOTHES_OVER.key(), clothes.over().toString());
        if (clothes.extra() != null) parts.put(AppearanceSlot.CLOTHES_EXTRA.key(), clothes.extra().toString());

        float height = 0;
        float[] range = heightRange(race, category);
        if (range != null && range[1] > range[0]) {
            height = range[0] + random.nextFloat() * (range[1] - range[0]);
        }
        return normalise(new PlayerAppearance(ownSkin, category == EntityCategories.FEMALE, parts, height));
    }

    /**
     * Puts every offered slot on one of its choices (the first, for a value the race cannot have) and drops the
     * ears Men do not get over their own skin. Values of slots not offered over an own skin are kept for when the
     * player goes back to an NPC skin.
     */
    public PlayerAppearance normalise(PlayerAppearance appearance) {
        EntityCategories category = appearance.category();
        if (!hasCategory(category)) {
            category = hasCategory(EntityCategories.MALE) ? EntityCategories.MALE : EntityCategories.FEMALE;
            appearance = appearance.withFemale(category == EntityCategories.FEMALE);
        }
        for (AppearanceSlot slot : AppearanceSlot.values()) {
            List<Identifier> list = choices(category, slot, appearance.ownSkin());
            Identifier value = appearance.get(slot);
            if (list.isEmpty()) {
                if (appearance.ownSkin() && slot == AppearanceSlot.EARS || !appearance.ownSkin()) {
                    appearance = appearance.with(slot, null);
                }
            } else if (!list.contains(value)) {
                appearance = appearance.with(slot, list.get(0));
            }
        }
        return appearance;
    }

    /** The race's NPC SCALE range for a category, {min, max}, or null when the race has a single fixed height. */
    @Nullable
    public static float[] heightRange(Race race, EntityCategories category) {
        float[] range = scaleOf(race.getCategoryAttributePool(category));
        if (range == null) {
            range = scaleOf(race.getCategoryAttributePool(category == EntityCategories.MALE ? EntityCategories.FEMALE : EntityCategories.MALE));
        }
        return range != null && range[1] > range[0] ? range : null;
    }

    @Nullable
    private static float[] scaleOf(@Nullable AttributePool pool) {
        if (pool == null || pool.getPool() == null) {
            return null;
        }
        for (AttributePoolElement element : pool.getPool()) {
            if (SCALE.equals(element.getIdentifier())) {
                return new float[]{(float) element.getMinValue(), (float) element.getMaxValue()};
            }
        }
        return null;
    }
}
