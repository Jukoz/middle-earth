package net.sevenstars.middleearth.registries;

import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

// Ids of the pattern sprites in the character atlas
public class CharacterPatternsRegistryME {
    public record Skins() {
        public record Body(){
            public final static Identifier FAT                          = MiddleEarth.id("body_fat");
            public final static Identifier FEMALE                       = MiddleEarth.id("body_female");
            public final static Identifier MUSCULAR                     = MiddleEarth.id("body_muscular");
            public final static Identifier SKIN_TO_BONE                 = MiddleEarth.id("body_skin_to_bone");
            public final static Identifier SLIM                         = MiddleEarth.id("body_slim");
        }

        public record Feet(){
            public final static Identifier NORMAL                       = MiddleEarth.id("feet_normal");
        }

        public record Head(){
            ///  Eyes Level : 4 <br> Type : Normal
            public final static Identifier FEMALE                       = MiddleEarth.id("head_female");
            ///  Eyes Level : 4 <br> Type : Normal
            public final static Identifier MALE                         = MiddleEarth.id("head_male");
            ///  Eyes Level : 4 <br> Type : Normal, Wide
            public final static Identifier GOBLIN                       = MiddleEarth.id("head_goblin");
            ///  Eyes Level : 4 <br> Type : Normal, Wide
            public final static Identifier GOBLIN_SMALL                 = MiddleEarth.id("head_goblin_small");
            ///  Eyes Level : 4 <br> Type : Normal, Small, Wide
            public final static Identifier GOBLIN_SMALL_THICK_BROW      = MiddleEarth.id("head_goblin_thick_brow");
            ///  Eyes Level : 4 <br> Type : Normal, Small, Wide
            public final static Identifier GOBLIN_SMALL_VERY_WIDE       = MiddleEarth.id("head_goblin_very_wide");
            ///  Eyes Level : 4 <br> Type : Normal, Small, Wide
            public final static Identifier GOBLIN_SMALL_WISE            = MiddleEarth.id("head_goblin_wise");
            ///  Eyes Level : 5 <br> Type : Normal, Wide
            public final static Identifier URUK_DUMB                    = MiddleEarth.id("head_uruk_dumb");
            ///  Eyes Level : 6 <br> Type : Wide
            public final static Identifier URUK_TALL_DUMB               = MiddleEarth.id("head_uruk_tall_dumb");
        }

        public record Ear(){
            public final static Identifier LARGE_POINTY                 = MiddleEarth.id("ear_large_pointy");
            public final static Identifier NORMAL                       = MiddleEarth.id("ear_normal");
            public final static Identifier POINTY                       = MiddleEarth.id("ear_pointy");
            public final static Identifier SMALL                        = MiddleEarth.id("ear_small");
            public final static Identifier SMALL_POINTY                 = MiddleEarth.id("ear_small_pointy");
            public final static Identifier SQUARE                       = MiddleEarth.id("ear_square");
            public final static Identifier SQUARE_POINTY                = MiddleEarth.id("ear_square_pointy");
            public final static Identifier WIDE_POINTY                  = MiddleEarth.id("ear_wide_pointy");
        }

        public record Nose(){
            public final static Identifier CUBE                         = MiddleEarth.id("nose_cube");
            public final static Identifier VILLAGER                     = MiddleEarth.id("nose_villager");
            public final static Identifier LARGE_CUBE_CENTER            = MiddleEarth.id("nose_large_center");
            public final static Identifier LARGE_CUBE_HIGH              = MiddleEarth.id("nose_large_high");
        }

        public record Scar(){
            public final static Identifier EYE_RIGHT                    = MiddleEarth.id("scar_eye_right");
            public final static Identifier EYE_LEFT                     = MiddleEarth.id("scar_eye_left");
        }
    }

    public record Eyes() {
        public record Eye() {
            ///  Eyes Level : 4 <br> Type : Normal
            public final static Identifier BLIND_LEFT                   = MiddleEarth.id("eye_blind_left");
            ///  Eyes Level : 4 <br> Type : Normal
            public final static Identifier BLIND_RIGHT                  = MiddleEarth.id("eye_blind_right");
            ///  Eyes Level : 4 <br> Type : Normal
            public final static Identifier COMMON                       = MiddleEarth.id("eye_common");
            ///  Eyes Level : 5 <br> Type : Normal
            public final static Identifier COMMON_HIGH                  = MiddleEarth.id("eye_common_high");
            ///  Eyes Level : 4 <br> Type : Small (Narrow)
            public final static Identifier SMALL                        = MiddleEarth.id("eye_small");
            ///  Eyes Level : 5 <br> Type : Small (Wide)
            public final static Identifier SMALL_HIGH_WIDE              = MiddleEarth.id("eye_small_high_wide");
            ///  Eyes Level : 6 <br> Type : Small (Wide)
            public final static Identifier SMALL_VERY_HIGH_WIDE         = MiddleEarth.id("eye_small_very_high_wide");
            ///  Eyes Level : 4 <br> Type : Small (Wide)
            public final static Identifier SMALL_WIDE                   = MiddleEarth.id("eye_small_wide");
        }
    }

    public record Hairs() {
        public class Hair {
            public final static Identifier BALD_DREADLOCKS_ORNAMENTED   = MiddleEarth.id("hair_bald_dreadlocks_ornamented");
            public final static Identifier BALD_SIDES                   = MiddleEarth.id("hair_bald_sides");
            public final static Identifier BALD_SMALL_DREADLOCKS        = MiddleEarth.id("hair_bald_small_dreadlocks");
            public final static Identifier SIDE_BALDING                 = MiddleEarth.id("hair_side_balding");
            public final static Identifier TOP_BALDING                  = MiddleEarth.id("hair_top_balding");
            public final static Identifier BOWL                         = MiddleEarth.id("hair_bowl");
            public final static Identifier DIRTY_MOP                    = MiddleEarth.id("hair_dirty_mop");
            public final static Identifier FLAT_LONG                    = MiddleEarth.id("hair_flat_long");
            public final static Identifier LONG                         = MiddleEarth.id("hair_long");
            public final static Identifier PONYTAIL_SHORT_ORNAMENTED    = MiddleEarth.id("hair_ponytail_short_ornamented");
            public final static Identifier SHARP                        = MiddleEarth.id("hair_sharp");
            public final static Identifier SHORT                        = MiddleEarth.id("hair_short");
            public final static Identifier UNCUT                        = MiddleEarth.id("hair_uncut");
            public final static Identifier VERY_LONG                    = MiddleEarth.id("hair_very_long");
            public final static Identifier SEMI_LONG                    = MiddleEarth.id("hair_semi_long");
            public final static Identifier SHIRE_SHAG                   = MiddleEarth.id("hair_shire_shag");
        }

        public record Beard() {
            public final static Identifier BROAD                        = MiddleEarth.id("beard_broad");
            public final static Identifier CHUNKY_BRAIDS                = MiddleEarth.id("beard_chunky_braids");
            public final static Identifier CLEAN                        = MiddleEarth.id("beard_clean");
            public final static Identifier DUAL_LARGE_ORNAMENTED        = MiddleEarth.id("beard_dual_large_ornamented");
            public final static Identifier DUAL_ORNAMENTED              = MiddleEarth.id("beard_dual_ornamented");
            public final static Identifier FANCY_MUSTACHE_ORNAMENTED    = MiddleEarth.id("beard_fancy_mustache_ornamented");
            public final static Identifier LARGE                        = MiddleEarth.id("beard_large");
            public final static Identifier LONG_BRAIDS_ORNAMENTED       = MiddleEarth.id("beard_long_braids_ornamented");
            public final static Identifier LONG_SINGLE_ORNAMENTED       = MiddleEarth.id("beard_long_single_ornamented");
            public final static Identifier SHORT                        = MiddleEarth.id("beard_short");
            public final static Identifier SINGLE                       = MiddleEarth.id("beard_single");
            public final static Identifier UNCLEAN_ORNAMENTED           = MiddleEarth.id("beard_unclean_ornamented");
            public final static Identifier VERY_BROAD                   = MiddleEarth.id("beard_very_broad");
            public final static Identifier VERY_LARGE_MUSTACHE          = MiddleEarth.id("beard_very_large_mustache");
            public final static Identifier VERY_LONG                    = MiddleEarth.id("beard_very_long");
            public final static Identifier SEMI_LONG                    = MiddleEarth.id("beard_semi_long");
        }

        public record Eyebrow() {
            public final static Identifier BASIC                        = MiddleEarth.id("eyebrow_basic");
            public final static Identifier LONG                         = MiddleEarth.id("eyebrow_long");
            public final static Identifier SHORT                        = MiddleEarth.id("eyebrow_short");
            public final static Identifier UNI                          = MiddleEarth.id("eyebrow_uni");
            public final static Identifier THICK                        = MiddleEarth.id("eyebrow_thick");
        }
    }
}
