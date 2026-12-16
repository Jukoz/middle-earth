package net.sevenstars.middleearth.registries;

import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import java.util.*;

public class CharacterTextureDatasRegistryME {
    /* [MORDOR] */
    public final static RegistryKey<TexturePresetDataPool> MORDOR_ORC = of("mordor_orc");
    public final static RegistryKey<TexturePresetDataPool> MORDOR_BLACK_URUK = of("mordor_black_uruk");

    /* [HOBGOBLIN TRIBES] */
    public final static RegistryKey<TexturePresetDataPool> HOBGOBLIN_TRIBES_GOBLIN = of("hobgoblin_tribes_goblin");
    public final static RegistryKey<TexturePresetDataPool> HOBGOBLIN_TRIBES_HOBGOBLIN = of("hobgoblin_tribes_hobgoblin");

    /* [ISENGARD] */
    public final static RegistryKey<TexturePresetDataPool> ISENGARD_ORC = of("isengard_orc");
    public final static RegistryKey<TexturePresetDataPool> ISENGARD_URUK_HAI = of("isengard_uruk_hai");

    /* [WILD GOBLINS] */
    public final static RegistryKey<TexturePresetDataPool> WILD_GOBLIN_GOBLIN = of("wild_goblin_goblin");
    public final static RegistryKey<TexturePresetDataPool> WILD_GOBLIN_HOBGOBLIN = of("wild_goblin_hobgoblin");


    public static void bootstrap(Registerable<TexturePresetDataPool> context) {
        RegistryEntryLookup<TexturePresetDataPool> npcTextureDataRegistryEntryLookup = context.getRegistryLookup(DynamicRegistriesME.TEXTURE_PRESETS);
        /* [MORDOR] */
        //register(context, npcTextureDataRegistryEntryLookup, MORDOR_ORC, Mordor.GENERIC_ORC);
        //register(context, npcTextureDataRegistryEntryLookup, MORDOR_BLACK_URUK, Mordor.GENERIC_URUK);
        /* [HOBGOBLIN TRIBES] */
        //register(context, npcTextureDataRegistryEntryLookup, HOBGOBLIN_TRIBES_GOBLIN, HobgoblinTribes.GENERIC_GOBLIN);
        //register(context, npcTextureDataRegistryEntryLookup, HOBGOBLIN_TRIBES_HOBGOBLIN, HobgoblinTribes.GENERIC_HOBGOBLIN);
        /* [ISENGARD] */
        //register(context, npcTextureDataRegistryEntryLookup, ISENGARD_ORC, Isengard.GENERIC_ORC);
        //register(context, npcTextureDataRegistryEntryLookup, ISENGARD_URUK_HAI, Isengard.GENERIC_URUK_HAI);
        /* [WILD GOBLINS] */
        //register(context, npcTextureDataRegistryEntryLookup, WILD_GOBLIN_GOBLIN, WildGoblin.GENERIC_GOBLIN);
        //register(context, npcTextureDataRegistryEntryLookup, WILD_GOBLIN_HOBGOBLIN, WildGoblin.GENERIC_HOBGOBLIN);
    }

    public static RegistryKey<TexturePresetDataPool> register(Registerable<TexturePresetDataPool> context, RegistryEntryLookup<TexturePresetDataPool> npcTextureDataRegistryEntryLookup, RegistryKey<TexturePresetDataPool> npcTextureDataKey, TexturePresetDataPool texturePresets) {
        Optional<RegistryEntry.Reference<TexturePresetDataPool>> optionalNpcTextureDataReference = npcTextureDataRegistryEntryLookup.getOptional(npcTextureDataKey);
        optionalNpcTextureDataReference.ifPresent(biomeReference -> context.register(npcTextureDataKey, texturePresets));

        return npcTextureDataKey;
    }

    private static RegistryKey<TexturePresetDataPool> of(String idPath) {
        return RegistryKey.of(DynamicRegistriesME.TEXTURE_PRESETS, MiddleEarth.id(idPath));
    }



    private static final class Generic{

    }
    /* [Factions] */
    /*
    private static final class LongbeardsErebor{
        private static final TexturePresetData SHARED_PRESET = new TexturePresetData()
            .withMaterials(NpcTextureType.SKIN, List.of(
                TextureElementData.material(CharacterMaterialsRegistryME.Skin.PALE),
                TextureElementData.material(CharacterMaterialsRegistryME.Skin.BEIGE)
            ))
            .withPatterns(NpcTextureType.NOSE, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Nose.CUBE)
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Ear.SQUARE),
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Ear.NORMAL)
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Eyes.Eye.COMMON)
            ))
            .withMaterials(NpcTextureType.EYE, List.of(
                TextureElementData.material(CharacterMaterialsRegistryME.Eye.BLUE),
                TextureElementData.material(CharacterMaterialsRegistryME.Eye.GREEN),
                TextureElementData.material(CharacterMaterialsRegistryME.Eye.DARK_GREEN),
                TextureElementData.material(CharacterMaterialsRegistryME.Eye.BLACK),
                TextureElementData.material(CharacterMaterialsRegistryME.Eye.NAVY),
                TextureElementData.material(CharacterMaterialsRegistryME.Eye.BROWN)
            ))
            .withMaterials(NpcTextureType.HAIR, List.of(
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.COLD_BLACK_COPPER),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.BLACK_COPPER),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.DARK_BROWN_COPPER),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.BROWN_COPPER),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.BROWN_BEADS),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.GRAY_BEADS),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.GRAY_COPPER)
            ))
            .withPatterns(NpcTextureType.EYEBROW, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Eyebrow.SHORT),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Eyebrow.THICK),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Eyebrow.LONG)
            ))
            .withPatterns(NpcTextureType.HAIR, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Hair.SHARP)
            ))
            .withPatterns(NpcTextureType.BEARD, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.UNCLEAN_ORNAMENTED),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.DUAL_LARGE_ORNAMENTED),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.DUAL_ORNAMENTED),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.LONG_SINGLE_ORNAMENTED)
            ));


        private static final TexturePresetData MALE_PRESET = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                    TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Head.MALE)
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Body.MUSCULAR),
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Body.FAT)
            ))
            .withPatterns(NpcTextureType.EYEBROW, List.of(
                    TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Eyebrow.UNI)
            ))
            .withPatterns(NpcTextureType.HAIR, List.of(
                TexturePresetData.EMPTY_VALUE_KEY.withWeight(3),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Hair.SHORT),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Hair.SIDE_BALDING)
            ))
            .withPatterns(NpcTextureType.BEARD, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.BROAD),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.LARGE),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.VERY_LARGE_MUSTACHE),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.VERY_LONG)
            ));

        private static final TexturePresetData FEMALE_PRESET = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Head.FEMALE)
            ))
            .withPatterns(NpcTextureType.BODY,  List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Body.FEMALE),
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Body.SLIM),
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Body.FAT)
            ));


        private static final TexturePresetData MIGHTY_SHARED_PRESET = SHARED_PRESET.copy()
            .withPatterns(NpcTextureType.BODY, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Body.MUSCULAR),
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Body.FAT)
            ))
            .withPatterns(NpcTextureType.HEAD, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Head.MALE)
            ))
            .clearMaterials(NpcTextureType.HAIR)
            .withMaterials(NpcTextureType.HAIR, List.of(
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.COLD_BLACK_GOLD),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.BLACK_GOLD),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.DARK_BROWN_GOLD),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.BROWN_GOLD),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.GRAY_GOLD),
                TextureElementData.material(CharacterMaterialsRegistryME.Hair.WHITE_GOLD)
            ))
            .clearPatterns(NpcTextureType.BEARD)
            .withPatterns(NpcTextureType.BEARD, List.of(
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.CLEAN),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.VERY_LONG),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.VERY_BROAD),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.DUAL_LARGE_ORNAMENTED),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.VERY_LARGE_MUSTACHE),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.FANCY_MUSTACHE_ORNAMENTED),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.LONG_BRAIDS_ORNAMENTED),
                TextureElementData.pattern(CharacterPatternsRegistryME.Hairs.Beard.CHUNKY_BRAIDS)
            ));

        public static TexturePresetDatas GENERIC_DWARF = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(MALE_PRESET));
                put(EntityCategories.FEMALE, List.of(FEMALE_PRESET));
            }}
        );
        public static TexturePresetDatas MIGHTY_DWARF = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(MIGHTY_SHARED_PRESET));
                put(EntityCategories.MALE, List.of(
                    new TexturePresetData().withWeight(5),
                    new TexturePresetData()
                        .withPatterns(NpcTextureType.EYE, List.of(
                                TextureElementData.pattern(CharacterPatternsRegistryME.Eyes.Eye.BLIND_LEFT)
                        ))
                        .withPatterns(NpcTextureType.SCAR, List.of(
                                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Scar.EYE_LEFT)
                        )),
                    new TexturePresetData()
                        .withPatterns(NpcTextureType.EYE, List.of(
                                TextureElementData.pattern(CharacterPatternsRegistryME.Eyes.Eye.BLIND_RIGHT)
                        ))
                        .withPatterns(NpcTextureType.SCAR, List.of(
                                TextureElementData.pattern(CharacterPatternsRegistryME.Skins.Scar.EYE_RIGHT)
                        ))
                ));
            }}
        );
    }
/*
    private static final class Lothlorien{
        public static TexturePresetDatas GENERIC_ELF = new TexturePresetDatas(
            new HashMap<>(){{
                put(
                    EntityCategories.SHARED,
                    List.of(new TexturePresetData()
                        .withMaterials(NpcTextureType.SKIN, List.of(
                            CharacterMaterialsRegistryME.Skin.TAN,
                            CharacterMaterialsRegistryME.Skin.PALE,
                            CharacterMaterialsRegistryME.Skin.BEIGE
                        ))
                        .withPatterns(NpcTextureType.EAR, List.of(
                            CharacterPatternsRegistryME.Skins.Ear.SMALL_POINTY,
                            CharacterPatternsRegistryME.Skins.Ear.POINTY,
                            CharacterPatternsRegistryME.Skins.Ear.SMALL
                        ))
                        .withMaterials(NpcTextureType.EYE, List.of(
                            CharacterMaterialsRegistryME.Eye.BLUE,
                            CharacterMaterialsRegistryME.Eye.GREEN
                        ))
                        .withPatterns(NpcTextureType.EYE, List.of(
                            CharacterPatternsRegistryME.Eyes.Eye.COMMON
                        ))
                        .withMaterials(NpcTextureType.HAIR, List.of(
                            CharacterMaterialsRegistryME.Hair.BLONDE_BEADS,
                            CharacterMaterialsRegistryME.Hair.BLONDE_SILVER,
                            CharacterMaterialsRegistryME.Hair.BLONDE_COPPER,

                            CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_BEADS,
                            CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_SILVER,
                            CharacterMaterialsRegistryME.Hair.DIRTY_BLONDE_COPPER,

                            CharacterMaterialsRegistryME.Hair.STRAW_BEADS,
                            CharacterMaterialsRegistryME.Hair.STRAW_SILVER,
                            CharacterMaterialsRegistryME.Hair.STRAW_COPPER
                        ))
                        .withPatterns(NpcTextureType.EYEBROW, List.of(
                            CharacterPatternsRegistryME.Hairs.Eyebrow.BASIC,
                            CharacterPatternsRegistryME.Hairs.Eyebrow.SHORT
                        ))
                    )
                );
                put(
                    EntityCategories.MALE,
                    List.of(new TexturePresetData()
                        .withPatterns(NpcTextureType.BODY, List.of(
                            CharacterPatternsRegistryME.Skins.Body.MUSCULAR
                        ))
                        .withPatterns(NpcTextureType.HEAD, List.of(
                            CharacterPatternsRegistryME.Skins.Head.MALE
                        ))
                        .withPatterns(NpcTextureType.HAIR, List.of(
                            CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                            CharacterPatternsRegistryME.Hairs.Hair.SHARP,
                            CharacterPatternsRegistryME.Hairs.Hair.FLAT_LONG,
                            CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG,
                            CharacterPatternsRegistryME.Hairs.Hair.UNCUT
                        ))
                        .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                            //CharacterPatternsME.Clothing.TOGA,
                            //CharacterPatternsME.Clothing.SKIRT,
                            //CharacterPatternsME.Clothing.PANTS
                        ))
                    )
                );
                put(
                    EntityCategories.FEMALE,
                    List.of(
                        new TexturePresetData()
                            .withPatterns(NpcTextureType.BODY, List.of(
                                CharacterPatternsRegistryME.Skins.Body.FEMALE
                            ))
                            .withPatterns(NpcTextureType.HEAD, List.of(
                                CharacterPatternsRegistryME.Skins.Head.FEMALE
                            ))
                            .withPatterns(NpcTextureType.HAIR, List.of(
                                CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                                CharacterPatternsRegistryME.Hairs.Hair.LONG,
                                CharacterPatternsRegistryME.Hairs.Hair.SEMI_LONG,
                                CharacterPatternsRegistryME.Hairs.Hair.VERY_LONG)
                            )
                            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                                //CharacterPatternsME.Clothing.FULL_TOGA,
                                //CharacterPatternsME.Clothing.ROBE
                            ))
                    )
                );
            }}
        );
    }

    private static final class Mordor{
        private static final TexturePresetData SHARED_PRESET = new TexturePresetData()
            .withMaterials(NpcTextureType.SKIN, List.of(
                CharacterMaterialsRegistryME.Skin.GREY,
                CharacterMaterialsRegistryME.Skin.LIGHT_GREY,
                CharacterMaterialsRegistryME.Skin.RED,
                CharacterMaterialsRegistryME.Skin.RUST,
                CharacterMaterialsRegistryME.Skin.WINE
            ))
            .withMaterials(NpcTextureType.EYE, List.of(
                CharacterMaterialsRegistryME.Eye.RED,
                CharacterMaterialsRegistryME.Eye.PALE,
                CharacterMaterialsRegistryME.Eye.YELLOW
            ))
            .withEmissiveEyes(true)
            .withMaterials(NpcTextureType.HAIR, List.of(
                CharacterMaterialsRegistryME.Hair.GREASY_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.GREASY_BEADS,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_BEADS
            ))
            .withPatterns(NpcTextureType.HAIR, List.of(
                CharacterPatternsRegistryME.Hairs.Hair.DIRTY_MOP,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS,
                CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES
            ))
            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                    //CharacterPatternsME.Clothing.PANTS
            ));

        private static final TexturePresetData ORC_PRESET = new TexturePresetData()
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE,
                CharacterPatternsRegistryME.Skins.Body.SLIM
            ))
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.GOBLIN,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SMALL_POINTY
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.COMMON,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL
            ))
            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                    //CharacterPatternsME.Clothing.THONG
            ));

        private static final TexturePresetData URUK_PRESET_A = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_DUMB
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.SQUARE,
                CharacterPatternsRegistryME.Skins.Ear.NORMAL
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE
            ));

        private static final TexturePresetData URUK_PRESET_B = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE
            ));

        public static TexturePresetDatas GENERIC_ORC = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(ORC_PRESET));
            }}
        );
        public static TexturePresetDatas GENERIC_URUK = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(URUK_PRESET_A, URUK_PRESET_B));
            }}
        );
    }

    private static final class HobgoblinTribes{
        private static final TexturePresetData SHARED_PRESET = new TexturePresetData()
            .withMaterials(NpcTextureType.SKIN, List.of(
                CharacterMaterialsRegistryME.Skin.LIGHT_GREY,
                CharacterMaterialsRegistryME.Skin.PINK,
                CharacterMaterialsRegistryME.Skin.PALE_WHITE
            ))
            .withMaterials(NpcTextureType.EYE, List.of(
                CharacterMaterialsRegistryME.Eye.RED,
                CharacterMaterialsRegistryME.Eye.YELLOW
            ))
            .withEmissiveEyes(true)
            .withMaterials(NpcTextureType.HAIR, List.of(
                CharacterMaterialsRegistryME.Hair.GREASY_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.GREASY_BEADS,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_BEADS
            ))
            .withPatterns(NpcTextureType.HAIR, List.of(
                CharacterPatternsRegistryME.Hairs.Hair.DIRTY_MOP,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS,
                CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES
            ))
            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                    //CharacterPatternsME.Clothing.PANTS
            ));

        private static final TexturePresetData GOBLIN_PRESET = new TexturePresetData()
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE,
                CharacterPatternsRegistryME.Skins.Body.SLIM
            ))
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.GOBLIN,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SMALL_POINTY
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.COMMON,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL
            ))
            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                    //CharacterPatternsME.Clothing.THONG
            ));

        private static final TexturePresetData HOBGOBLIN_PRESET_A = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_DUMB
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.SQUARE,
                CharacterPatternsRegistryME.Skins.Ear.NORMAL
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE
            ));

        private static final TexturePresetData HOBGOBLIN_PRESET_B = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE
            ));

        public static TexturePresetDatas GENERIC_GOBLIN = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(GOBLIN_PRESET));
            }}
        );
        public static TexturePresetDatas GENERIC_HOBGOBLIN = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(HOBGOBLIN_PRESET_A, HOBGOBLIN_PRESET_B));
            }}
        );
    }

    private static final class Isengard{
        private static final TexturePresetData SHARED_PRESET = new TexturePresetData()
            .withMaterials(NpcTextureType.SKIN, List.of(
                CharacterMaterialsRegistryME.Skin.BROWN,
                CharacterMaterialsRegistryME.Skin.DARK_PINK,
                CharacterMaterialsRegistryME.Skin.RED,
                CharacterMaterialsRegistryME.Skin.RUST,
                CharacterMaterialsRegistryME.Skin.SLIGHT_BROWN,
                CharacterMaterialsRegistryME.Skin.WINE
            ))
            .withMaterials(NpcTextureType.EYE, List.of(
                CharacterMaterialsRegistryME.Eye.YELLOW
            ))
            .withEmissiveEyes(true)
            .withMaterials(NpcTextureType.HAIR, List.of(
                CharacterMaterialsRegistryME.Hair.GREASY_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.GREASY_BEADS,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_BEADS
            ))
            .withPatterns(NpcTextureType.HAIR, List.of(
                CharacterPatternsRegistryME.Hairs.Hair.DIRTY_MOP,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS,
                CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES
            ))
            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                    //CharacterPatternsME.Clothing.PANTS
            ));

        private static final TexturePresetData ORC_PRESET = new TexturePresetData()
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE,
                CharacterPatternsRegistryME.Skins.Body.SLIM
            ))
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.GOBLIN,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SMALL_POINTY
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.COMMON,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL
            ))
            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                    //CharacterPatternsME.Clothing.THONG
            ));

        private static final TexturePresetData URUK_HAI_PRESET_A = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_DUMB
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.SQUARE,
                CharacterPatternsRegistryME.Skins.Ear.NORMAL
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE
            ));

        private static final TexturePresetData URUK_HAI_PRESET_B = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE
            ));

        public static TexturePresetDatas GENERIC_ORC = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(ORC_PRESET));
            }}
        );
        public static TexturePresetDatas GENERIC_URUK_HAI = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(URUK_HAI_PRESET_A, URUK_HAI_PRESET_B));
            }}
        );
    }

    private static final class WildGoblin {
        private static final TexturePresetData SHARED_PRESET = new TexturePresetData()
            .withMaterials(NpcTextureType.SKIN, List.of(
                CharacterMaterialsRegistryME.Skin.PALE,
                CharacterMaterialsRegistryME.Skin.PINK,
                CharacterMaterialsRegistryME.Skin.TAN_DESATURATED,
                CharacterMaterialsRegistryME.Skin.OLIVE
            ))
            .withMaterials(NpcTextureType.EYE, List.of(
                CharacterMaterialsRegistryME.Eye.RED
            ))
            .withEmissiveEyes(true)
            .withMaterials(NpcTextureType.HAIR, List.of(
                CharacterMaterialsRegistryME.Hair.GREASY_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.GREASY_BEADS,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_ALMANDINE,
                CharacterMaterialsRegistryME.Hair.DIRTY_BROWN_BEADS
            ))
            .withPatterns(NpcTextureType.HAIR, List.of(
                CharacterPatternsRegistryME.Hairs.Hair.DIRTY_MOP,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_DREADLOCKS_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SMALL_DREADLOCKS,
                CharacterPatternsRegistryME.Hairs.Hair.PONYTAIL_SHORT_ORNAMENTED,
                CharacterPatternsRegistryME.Hairs.Hair.TOP_BALDING,
                CharacterPatternsRegistryME.Hairs.Hair.UNCUT,
                CharacterPatternsRegistryME.Hairs.Hair.SHORT,
                CharacterPatternsRegistryME.Hairs.Hair.BALD_SIDES
            ))
            .withPatterns(NpcTextureType.CLOTHE_PRESETS, List.of(
                    //CharacterPatternsME.Clothing.THONG
            ));

        private static final TexturePresetData GOBLIN_PRESET = new TexturePresetData()
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.SKIN_TO_BONE,
                CharacterPatternsRegistryME.Skins.Body.SLIM
            ))
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.GOBLIN,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_THICK_BROW,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_VERY_WIDE,
                CharacterPatternsRegistryME.Skins.Head.GOBLIN_SMALL_WISE
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.WIDE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SQUARE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.LARGE_POINTY,
                CharacterPatternsRegistryME.Skins.Ear.SMALL_POINTY
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.COMMON,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE,
                CharacterPatternsRegistryME.Eyes.Eye.SMALL
            ));

        private static final TexturePresetData HOBGOBLIN_PRESET_A = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_DUMB
            ))
            .withPatterns(NpcTextureType.EAR, List.of(
                CharacterPatternsRegistryME.Skins.Ear.SQUARE,
                CharacterPatternsRegistryME.Skins.Ear.NORMAL
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_WIDE
            ));

        private static final TexturePresetData HOBGOBLIN_PRESET_B = new TexturePresetData()
            .withPatterns(NpcTextureType.HEAD, List.of(
                CharacterPatternsRegistryME.Skins.Head.URUK_TALL_DUMB
            ))
            .withPatterns(NpcTextureType.BODY, List.of(
                CharacterPatternsRegistryME.Skins.Body.MUSCULAR
            ))
            .withPatterns(NpcTextureType.EYE, List.of(
                CharacterPatternsRegistryME.Eyes.Eye.SMALL_HIGH_WIDE
            ));

        public static TexturePresetDatas GENERIC_GOBLIN = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(GOBLIN_PRESET));
            }}
        );
        public static TexturePresetDatas GENERIC_HOBGOBLIN = new TexturePresetDatas(
            new HashMap<>(){{
                put(EntityCategories.SHARED, List.of(SHARED_PRESET));
                put(EntityCategories.MALE, List.of(HOBGOBLIN_PRESET_A, HOBGOBLIN_PRESET_B));
            }}
        );
    }
 */
}
