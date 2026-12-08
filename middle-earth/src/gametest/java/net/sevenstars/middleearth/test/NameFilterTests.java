package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.MinecraftServer;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.features.world.names.NameFilter;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.features.world.settlement.SettlementType;

import java.util.List;

/** World Update name filter tests. */
public class NameFilterTests {
    @GameTest
    public void badNamesAreBlocked(TestContext context) {
        for (String name : List.of("Fuck Hall", "Fuuuck", "F u c k", "F-U-C-K Keep", "Shithole", "Ass Town", "Big-Ass Hill",
                "Asssss", "Cuntmere", "Bitchford", "Nazi Keep", "Whoreton", "Retardia", "Dick Hall", "Fâggot"))
            context.assertTrue(NameFilter.blocked(name), "should be blocked: " + name);
        context.complete();
    }

    @GameTest
    public void normalWordsPass(TestContext context) {
        for (String name : List.of("Scunthorpe", "Brass Hall", "Grasshopper", "Cockburn", "Peacock Hill", "Assassin's Rest",
                "Essex", "Dickens Lane", "Offa's Dyke", "Penistone", "Shiitake Farm", "Hancock", "Raccoon Hollow", "Cumberland",
                "Titan's Gate", "Spice Market", "Classic", "Arsenal", "Bastard Sword", "Mississippi", "Glasshouse",
                "Pussy Willow", "Passage Tomb", "Therapist", "Grapeshot", "Hitchcock", "Kibilnâr", "A Sea Mill"))
            context.assertTrue(!NameFilter.blocked(name), "should pass: " + name);
        context.complete();
    }

    @GameTest
    public void nameRules(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        context.assertEquals(NameFilter.Result.TOO_SHORT, NameFilter.check(server, "Ab"), "two letters");
        context.assertEquals(NameFilter.Result.TOO_LONG, NameFilter.check(server, "Abcdefghijklmnopqrstuvwxy"), "25 letters");
        context.assertEquals(NameFilter.Result.BAD_CHARACTERS, NameFilter.check(server, "Hall 2"), "digit");
        context.assertEquals(NameFilter.Result.BAD_CHARACTERS, NameFilter.check(server, " Hall"), "leading space");
        context.assertEquals(NameFilter.Result.BAD_CHARACTERS, NameFilter.check(server, "Old  Hall"), "double space");
        context.assertEquals(NameFilter.Result.NOT_ALLOWED, NameFilter.check(server, "Shit Hall"), "blocked");
        context.assertEquals(NameFilter.Result.OK, NameFilter.check(server, "Offa's Dyke"), "fine name");
        context.assertEquals(NameFilter.Result.OK, NameFilter.check(server, "Khazad-dûm"), "accented name");
        context.complete();
    }

    @GameTest
    public void settlementNamesPassTheFilter(TestContext context) {
        int checked = 0;
        for (SettlementType type : context.getWorld().getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_TYPE)) {
            for (String name : type.names()) {
                context.assertTrue(!NameFilter.blocked(name), "hand-made name blocked: " + name);
                checked++;
            }
            for (String start : type.nameParts().starts())
                for (String end : type.nameParts().ends()) {
                    context.assertTrue(!NameFilter.blocked(start + end), "joined name blocked: " + start + end);
                    checked++;
                }
        }
        context.assertTrue(checked > 400, "names checked: " + checked);
        context.complete();
    }
}
