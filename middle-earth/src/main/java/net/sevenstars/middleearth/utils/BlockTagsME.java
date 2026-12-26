package net.sevenstars.middleearth.utils;

import net.minecraft.block.Block;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.MiddleEarth;

public class BlockTagsME {
    public static TagKey<Block> CURTAINS = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("curtains"));
    public static TagKey<Block> SMALL_CURTAINS = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("small_curtains"));
    public static TagKey<Block> FARMLANDS = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("farmlands"));
    public static TagKey<Block> COBWEBS = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("cobwebs"));
    public static TagKey<Block> TABLE = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("table"));
    // What a resident with no station busies itself at, about the house and out on the land
    public static TagKey<Block> NPC_CHORES = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("npc_chores"));
    public static TagKey<Block> NPC_FORAGE = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("npc_forage"));
    public static TagKey<Block> NOT_MINEABLE_WITH_PICKAXE = TagKey.of(RegistryKeys.BLOCK, MiddleEarth.id("not_mineable_with_pickaxe"));
}
