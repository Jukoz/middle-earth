package net.sevenstars.middleearth.registries;

import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

// Palette names of the character atlas
public class CharacterMaterialsRegistryME {
    public record Skin(){
        public final static Identifier BEIGE = MiddleEarth.id("beige");
        public final static Identifier BROWN = MiddleEarth.id("brown");
        public final static Identifier DARK_BEIGE = MiddleEarth.id("dark_beige");
        public final static Identifier DARK_GREEN = MiddleEarth.id("dark_green");
        public final static Identifier DARK_PINK = MiddleEarth.id("dark_pink");
        public final static Identifier GREEN = MiddleEarth.id("green");
        public final static Identifier GREY = MiddleEarth.id("grey");
        public final static Identifier LIGHT_GREY = MiddleEarth.id("light_grey");
        public final static Identifier MURKY_GREEN = MiddleEarth.id("murky_green");
        public final static Identifier OLIVE = MiddleEarth.id("olive");
        public final static Identifier PALE = MiddleEarth.id("pale");
        public final static Identifier PALE_GREEN = MiddleEarth.id("pale_green");
        public final static Identifier PALE_WHITE = MiddleEarth.id("pale_white");
        public final static Identifier PINK = MiddleEarth.id("pink");
        public final static Identifier RED = MiddleEarth.id("red");
        public final static Identifier RUST = MiddleEarth.id("rust");
        public final static Identifier SANDY_GREEN = MiddleEarth.id("sandy_green");
        public final static Identifier SLIGHT_BROWN = MiddleEarth.id("slight_brown");
        public final static Identifier SWAMPY_GREEN = MiddleEarth.id("swampy_green");
        public final static Identifier TAN = MiddleEarth.id("tan");
        public final static Identifier TAN_DESATURATED = MiddleEarth.id("tan_desaturated");
        public final static Identifier WINE = MiddleEarth.id("wine");
        public final static Identifier YELLOWISH_GREEN = MiddleEarth.id("yellowish_green");
    }

    public record Eye() {
        public final static Identifier BLACK = MiddleEarth.id("black");
        public final static Identifier BLUE = MiddleEarth.id("blue");
        public final static Identifier BROWN = MiddleEarth.id("brown");
        public final static Identifier DARK_GREEN = MiddleEarth.id("dark_green");
        public final static Identifier DEEP_BLUE = MiddleEarth.id("deep_blue");
        public final static Identifier GREEN = MiddleEarth.id("green");
        public final static Identifier ICE = MiddleEarth.id("ice");
        public final static Identifier NAVY = MiddleEarth.id("navy");
        public final static Identifier PALE = MiddleEarth.id("pale");
        public final static Identifier RED = MiddleEarth.id("red");
        public final static Identifier YELLOW = MiddleEarth.id("yellow");
    }
    public record Hair() {
        public final static Identifier BLACK_ALMANDINE = MiddleEarth.id("black_and_almandine");
        public final static Identifier BLACK_BEADS = MiddleEarth.id("black_and_beads");
        public final static Identifier BLACK_COPPER = MiddleEarth.id("black_and_copper");
        public final static Identifier BLACK_GOLD = MiddleEarth.id("black_and_gold");
        public final static Identifier BLACK_SILVER = MiddleEarth.id("black_and_silver");
        public final static Identifier COLD_BLACK_ALMANDINE = MiddleEarth.id("cold_black_and_almandine");
        public final static Identifier COLD_BLACK_BEADS = MiddleEarth.id("cold_black_and_beads");
        public final static Identifier COLD_BLACK_COPPER = MiddleEarth.id("cold_black_and_copper");
        public final static Identifier COLD_BLACK_GOLD = MiddleEarth.id("cold_black_and_gold");
        public final static Identifier COLD_BLACK_SILVER = MiddleEarth.id("cold_black_and_silver");
        public final static Identifier BROWN_ALMANDINE = MiddleEarth.id("brown_and_almandine");
        public final static Identifier BROWN_BEADS = MiddleEarth.id("brown_and_beads");
        public final static Identifier BROWN_COPPER = MiddleEarth.id("brown_and_copper");
        public final static Identifier BROWN_GOLD = MiddleEarth.id("brown_and_gold");
        public final static Identifier BROWN_SILVER = MiddleEarth.id("brown_and_silver");
        public final static Identifier DARK_BROWN_ALMANDINE = MiddleEarth.id("dark_brown_and_almandine");
        public final static Identifier DARK_BROWN_BEADS = MiddleEarth.id("dark_brown_and_beads");
        public final static Identifier DARK_BROWN_COPPER = MiddleEarth.id("dark_brown_and_copper");
        public final static Identifier DARK_BROWN_GOLD = MiddleEarth.id("dark_brown_and_gold");
        public final static Identifier DARK_BROWN_SILVER = MiddleEarth.id("dark_brown_and_silver");
        public final static Identifier BLONDE_ALMANDINE = MiddleEarth.id("blonde_and_almandine");
        public final static Identifier BLONDE_BEADS = MiddleEarth.id("blonde_and_beads");
        public final static Identifier BLONDE_COPPER = MiddleEarth.id("blonde_and_copper");
        public final static Identifier BLONDE_GOLD = MiddleEarth.id("blonde_and_gold");
        public final static Identifier BLONDE_SILVER = MiddleEarth.id("blonde_and_silver");
        public final static Identifier DIRTY_BLONDE_ALMANDINE = MiddleEarth.id("dirty_blonde_and_almandine");
        public final static Identifier DIRTY_BLONDE_BEADS = MiddleEarth.id("dirty_blonde_and_beads");
        public final static Identifier DIRTY_BLONDE_COPPER = MiddleEarth.id("dirty_blonde_and_copper");
        public final static Identifier DIRTY_BLONDE_GOLD = MiddleEarth.id("dirty_blonde_and_gold");
        public final static Identifier DIRTY_BLONDE_SILVER = MiddleEarth.id("dirty_blonde_and_silver");
        public final static Identifier DIRTY_BROWN_ALMANDINE = MiddleEarth.id("dirty_brown_and_almandine");
        public final static Identifier DIRTY_BROWN_BEADS = MiddleEarth.id("dirty_brown_and_beads");
        public final static Identifier DIRTY_BROWN_COPPER = MiddleEarth.id("dirty_brown_and_copper");
        public final static Identifier DIRTY_BROWN_GOLD = MiddleEarth.id("dirty_brown_and_gold");
        public final static Identifier DIRTY_BROWN_SILVER = MiddleEarth.id("dirty_brown_and_silver");
        public final static Identifier GREASY_ALMANDINE = MiddleEarth.id("greasy_and_almandine");
        public final static Identifier GREASY_BEADS = MiddleEarth.id("greasy_and_beads");
        public final static Identifier GREASY_COPPER = MiddleEarth.id("greasy_and_copper");
        public final static Identifier GREASY_GOLD = MiddleEarth.id("greasy_and_gold");
        public final static Identifier GREASY_SILVER = MiddleEarth.id("greasy_and_silver");
        public final static Identifier STRAW_ALMANDINE = MiddleEarth.id("straw_and_almandine");
        public final static Identifier STRAW_BEADS = MiddleEarth.id("straw_and_beads");
        public final static Identifier STRAW_COPPER = MiddleEarth.id("straw_and_copper");
        public final static Identifier STRAW_GOLD = MiddleEarth.id("straw_and_gold");
        public final static Identifier STRAW_SILVER = MiddleEarth.id("straw_and_silver");
        public final static Identifier WHITE_ALMANDINE = MiddleEarth.id("white_and_almandine");
        public final static Identifier WHITE_BEADS = MiddleEarth.id("white_and_beads");
        public final static Identifier WHITE_COPPER = MiddleEarth.id("white_and_copper");
        public final static Identifier WHITE_GOLD = MiddleEarth.id("white_and_gold");
        public final static Identifier WHITE_SILVER = MiddleEarth.id("white_and_silver");
        public final static Identifier GRAY_ALMANDINE = MiddleEarth.id("gray_and_almandine");
        public final static Identifier GRAY_BEADS = MiddleEarth.id("gray_and_beads");
        public final static Identifier GRAY_COPPER = MiddleEarth.id("gray_and_copper");
        public final static Identifier GRAY_GOLD = MiddleEarth.id("gray_and_gold");
        public final static Identifier GRAY_SILVER = MiddleEarth.id("gray_and_silver");
        public final static Identifier GINGER_ALMANDINE = MiddleEarth.id("ginger_and_almandine");
        public final static Identifier GINGER_BEADS = MiddleEarth.id("ginger_and_beads");
        public final static Identifier GINGER_COPPER = MiddleEarth.id("ginger_and_copper");
        public final static Identifier GINGER_GOLD = MiddleEarth.id("ginger_and_gold");
        public final static Identifier GINGER_SILVER = MiddleEarth.id("ginger_and_silver");
        public final static Identifier RED_ALMANDINE = MiddleEarth.id("red_and_almandine");
        public final static Identifier RED_BEADS = MiddleEarth.id("red_and_beads");
        public final static Identifier RED_COPPER = MiddleEarth.id("red_and_copper");
        public final static Identifier RED_GOLD = MiddleEarth.id("red_and_gold");
        public final static Identifier RED_SILVER = MiddleEarth.id("red_and_silver");
    }
}
