package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.HorseScreenHandler;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.wildlife.animals.StoutsnoutEntity;
import net.sevenstars.middleearth.features.wildlife.animals.StoutsnoutTrim;
import net.sevenstars.middleearth.features.wildlife.animals.Stoutsnouts;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagSlot;
import net.sevenstars.middleearth.features.wildlife.saddlebags.Saddlebags;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

// Stoutsnouts answer to Dwarves only, wear trims that shears take off before the saddle, and carry saddlebags.
public class StoutsnoutTests {
    private static StoutsnoutEntity boar(TestContext context, boolean tame) {
        StoutsnoutEntity boar = context.spawnEntity(Stoutsnouts.STOUTSNOUT_BOAR, new BlockPos(1, 1, 1));
        boar.setTame(tame);
        return boar;
    }

    private static PlayerEntity player(TestContext context, String race, Item held) {
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
        context.assertTrue(PlayerDataService.setRace(player, context.getWorld(), MiddleEarth.id(race)), "no race " + race);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(held, held.getMaxCount()));
        return player;
    }

    @GameTest
    public void onlyDwarvesFeedAWildStoutsnout(TestContext context) {
        StoutsnoutEntity wild = boar(context, false);
        PlayerEntity man = player(context, "human", Items.CARROT);
        wild.interactMob(man, Hand.MAIN_HAND);
        context.assertTrue(man.getMainHandStack().getCount() == Items.CARROT.getMaxCount() && !wild.isTame(), "a Man fed or tamed a Stoutsnout");
        PlayerEntity dwarf = player(context, "dwarf", Items.CARROT);
        wild.interactMob(dwarf, Hand.MAIN_HAND);
        context.assertTrue(dwarf.getMainHandStack().getCount() == Items.CARROT.getMaxCount() - 1, "a Dwarf could not feed a wild Stoutsnout");
        context.complete();
    }

    @GameTest
    public void trimsFitFromTheirMaterial(TestContext context) {
        StoutsnoutEntity tame = boar(context, true);
        PlayerEntity dwarf = player(context, "dwarf", ResourceItemsME.KHAZAD_STEEL_INGOT);
        tame.interactMob(dwarf, Hand.MAIN_HAND);
        context.assertTrue(tame.getTrim() == StoutsnoutTrim.KHAZAD_STEEL, "khazad steel did not fit a trim, got " + tame.getTrim());
        context.assertTrue(dwarf.getMainHandStack().getCount() == ResourceItemsME.KHAZAD_STEEL_INGOT.getMaxCount() - 1, "the ingot was not used up");
        PlayerEntity man = player(context, "human", Items.GOLD_NUGGET);
        tame.interactMob(man, Hand.MAIN_HAND);
        context.assertTrue(tame.getTrim() == StoutsnoutTrim.KHAZAD_STEEL, "a Man changed the trim");
        context.complete();
    }

    @GameTest
    public void shearsTakeTheTrimBeforeTheSaddle(TestContext context) {
        StoutsnoutEntity tame = boar(context, true);
        tame.setTrim(StoutsnoutTrim.GOLD);
        tame.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        PlayerEntity dwarf = player(context, "dwarf", Items.SHEARS);
        tame.interact(dwarf, Hand.MAIN_HAND);
        context.assertTrue(tame.getTrim() == StoutsnoutTrim.NONE, "shears left the trim on");
        context.assertFalse(tame.getEquippedStack(EquipmentSlot.SADDLE).isEmpty(), "shears took the saddle along with the trim");
        context.complete();
    }

    @GameTest
    public void stoutsnoutsCarrySaddlebags(TestContext context) {
        StoutsnoutEntity tame = boar(context, true);
        tame.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        context.assertTrue(Saddlebags.fit(tame, new ItemStack(Saddlebags.SADDLEBAGS)), "bags did not go on a saddled Stoutsnout");
        PlayerEntity dwarf = player(context, "dwarf", Items.STICK);
        HorseScreenHandler handler = new HorseScreenHandler(1, dwarf.getInventory(), new SimpleInventory(0), tame, 0);
        context.assertTrue(handler.slots.getLast() instanceof SaddlebagSlot, "no bag slot on the Stoutsnout's screen");
        context.complete();
    }

    @GameTest
    public void breedsOnRootsWithItsOwnKind(TestContext context) {
        StoutsnoutEntity tame = boar(context, true);
        context.assertTrue(tame.isBreedingItem(new ItemStack(Items.CARROT)) && tame.isBreedingItem(new ItemStack(Items.POTATO)), "carrots or potatoes refused");
        context.assertFalse(tame.isBreedingItem(new ItemStack(Items.WHEAT)), "wheat accepted");
        PigEntity pig = context.spawnEntity(EntityType.PIG, new BlockPos(2, 1, 1));
        context.assertFalse(tame.canBreedWith(pig), "bred with a pig");
        context.complete();
    }
}
