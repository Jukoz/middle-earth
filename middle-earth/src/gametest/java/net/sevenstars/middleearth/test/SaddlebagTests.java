package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.HorseScreenHandler;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagScreenHandler;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagSlot;
import net.sevenstars.middleearth.features.wildlife.saddlebags.Saddlebags;

import java.util.List;

public class SaddlebagTests {
    private static HorseEntity tamedHorse(TestContext context) {
        HorseEntity horse = context.spawnEntity(EntityType.HORSE, new BlockPos(1, 1, 1));
        horse.setTame(true);
        return horse;
    }

    private static ItemStack bagsHolding(ItemStack load) {
        ItemStack bags = new ItemStack(Saddlebags.SADDLEBAGS);
        bags.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(List.of(load)));
        return bags;
    }

    private static List<ItemEntity> droppedBags(TestContext context) {
        Box area = new Box(context.getAbsolutePos(BlockPos.ORIGIN)).expand(8);
        return context.getWorld().getEntitiesByClass(ItemEntity.class, area, item -> item.getStack().isOf(Saddlebags.SADDLEBAGS));
    }

    @GameTest
    public void bagsNeedASaddle(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        context.assertFalse(Saddlebags.fit(horse, new ItemStack(Saddlebags.SADDLEBAGS)), "bags went on with no saddle");
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        context.assertTrue(Saddlebags.fit(horse, new ItemStack(Saddlebags.SADDLEBAGS)), "bags did not go on a saddled horse");
        context.assertTrue(Saddlebags.isWorn(horse), "fitted bags not marked as worn");
        context.assertFalse(Saddlebags.fit(horse, new ItemStack(Saddlebags.SADDLEBAGS)), "a second pair of bags went on");
        context.complete();
    }

    @GameTest
    public void contentsComeOffWithTheBags(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        Saddlebags.fit(horse, bagsHolding(new ItemStack(Items.BREAD, 12)));
        Saddlebags.takeOff(context.getWorld(), horse);
        context.assertFalse(Saddlebags.isWorn(horse), "bags still worn after coming off");
        List<ItemEntity> dropped = droppedBags(context);
        context.assertTrue(dropped.size() == 1, "expected one dropped pair of bags, found " + dropped.size());
        ContainerComponent contents = dropped.get(0).getStack().getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT);
        context.assertTrue(contents.streamNonEmpty().anyMatch(stack -> stack.isOf(Items.BREAD) && stack.getCount() == 12), "bread lost from the bags");
        context.complete();
    }

    @GameTest
    public void noNestedStorage(TestContext context) {
        context.assertFalse(SaddlebagScreenHandler.accepts(new ItemStack(Saddlebags.SADDLEBAGS)), "bags accepted inside bags");
        context.assertFalse(SaddlebagScreenHandler.accepts(new ItemStack(Items.SHULKER_BOX)), "shulker box accepted inside bags");
        context.assertTrue(SaddlebagScreenHandler.accepts(new ItemStack(Items.BREAD)), "bread refused");
        context.complete();
    }

    @GameTest
    public void twoViewersShareOneInventory(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        Saddlebags.fit(horse, bagsHolding(new ItemStack(Items.BREAD, 12)));
        ItemStack fitted = horse.getAttached(Saddlebags.BAGS);
        PlayerEntity first = context.createMockPlayer(GameMode.SURVIVAL), second = context.createMockPlayer(GameMode.SURVIVAL);
        SaddlebagScreenHandler a = new SaddlebagScreenHandler(1, first.getInventory(), horse, fitted);
        SaddlebagScreenHandler b = new SaddlebagScreenHandler(2, second.getInventory(), horse, fitted);
        a.getSlot(0).takeStack(12);
        context.assertTrue(b.getSlot(0).getStack().isEmpty(), "second screen still showed bread the first had taken");
        a.onClosed(first);
        b.onClosed(second);
        context.assertFalse(fitted.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).streamNonEmpty().findAny().isPresent(),
                "bread still in the bags after it was taken");
        context.complete();
    }

    @GameTest
    public void bagSlotFitsAndLiftsOneStack(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        SaddlebagSlot slot = new SaddlebagSlot(horse);
        context.assertFalse(slot.canInsert(new ItemStack(Saddlebags.SADDLEBAGS)), "slot took bags with no saddle on");
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        context.assertTrue(slot.canInsert(new ItemStack(Saddlebags.SADDLEBAGS)), "slot refused bags on a saddled horse");
        slot.setStack(bagsHolding(new ItemStack(Items.BREAD, 12)));
        context.assertTrue(Saddlebags.isWorn(horse), "bags placed in the slot were not fitted");
        ItemStack lifted = slot.takeStack(1);
        context.assertFalse(Saddlebags.isWorn(horse), "bags still worn after being lifted from the slot");
        context.assertTrue(lifted.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).streamNonEmpty()
                .anyMatch(stack -> stack.isOf(Items.BREAD) && stack.getCount() == 12), "bread lost when the bags were lifted");
        context.assertTrue(slot.getStack().isEmpty() && droppedBags(context).isEmpty(), "lifting the bags left a second pair behind");
        context.complete();
    }

    /** Player inventory slots 9-35 are main, 0-8 the hotbar; in a horse screen with no chest they follow the two armour slots. */
    private static void shiftClickMatchesVanilla(TestContext context, boolean bags) {
        HorseEntity horse = tamedHorse(context);
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        if (bags) Saddlebags.fit(horse, new ItemStack(Saddlebags.SADDLEBAGS));
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
        player.getInventory().setStack(8, new ItemStack(Items.BREAD));
        player.getInventory().setStack(35, new ItemStack(Items.APPLE));
        HorseScreenHandler handler = new HorseScreenHandler(1, player.getInventory(), new SimpleInventory(0), horse, 0);
        int lastHotbar = 2 + 27 + 8, lastMain = 2 + 26;
        handler.quickMove(player, lastHotbar);
        handler.quickMove(player, lastMain);
        String with = bags ? " with bags fitted" : "";
        context.assertTrue(player.getInventory().getStack(9).isOf(Items.BREAD), "hotbar bread did not go to the first main slot" + with);
        context.assertTrue(player.getInventory().getStack(0).isOf(Items.APPLE), "main apple did not go to the first hotbar slot" + with);
        if (bags) context.assertTrue(Saddlebags.isWorn(horse) && handler.slots.getLast().getStack().isOf(Saddlebags.SADDLEBAGS),
                "shift-clicking moved something into or out of the bag slot");
        horse.discard();
    }

    @GameTest
    public void shiftClickIgnoresTheBagSlot(TestContext context) {
        shiftClickMatchesVanilla(context, false);
        shiftClickMatchesVanilla(context, true);
        context.complete();
    }

    @GameTest
    public void shiftClickLiftsBagsIntoInventory(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        Saddlebags.fit(horse, bagsHolding(new ItemStack(Items.BREAD, 12)));
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
        HorseScreenHandler handler = new HorseScreenHandler(1, player.getInventory(), new SimpleInventory(0), horse, 0);
        handler.quickMove(player, handler.slots.size() - 1);
        context.assertFalse(Saddlebags.isWorn(horse), "bags still worn after shift-clicking them out");
        int held = 0;
        ItemStack lifted = ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(Saddlebags.SADDLEBAGS)) {
                held++;
                lifted = player.getInventory().getStack(i);
            }
        }
        context.assertTrue(held == 1 && droppedBags(context).isEmpty(), "expected exactly one pair of bags in the inventory, found " + held);
        context.assertTrue(lifted.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).streamNonEmpty()
                .anyMatch(stack -> stack.isOf(Items.BREAD) && stack.getCount() == 12), "bread lost when the bags were shift-clicked out");
        context.complete();
    }

    @GameTest
    public void shiftClickKeepsBagsOnWhenInventoryIsFull(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        Saddlebags.fit(horse, bagsHolding(new ItemStack(Items.BREAD, 12)));
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
        for (int i = 0; i < 36; i++) player.getInventory().setStack(i, new ItemStack(Items.DIRT, 64));
        HorseScreenHandler handler = new HorseScreenHandler(1, player.getInventory(), new SimpleInventory(0), horse, 0);
        handler.quickMove(player, handler.slots.size() - 1);
        context.assertTrue(Saddlebags.isWorn(horse), "bags came off with nowhere to go");
        context.assertTrue(droppedBags(context).isEmpty(), "bags dropped when the inventory was full");
        context.complete();
    }

    @GameTest
    public void bagsDropWhenTheSaddleComesOff(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        Saddlebags.fit(horse, new ItemStack(Saddlebags.SADDLEBAGS));
        // equipment changes are compared once a tick, so the saddle has to be seen on before it comes off
        context.runAtTick(2, () -> horse.equipStack(EquipmentSlot.SADDLE, ItemStack.EMPTY));
        context.runAtTick(5, () -> {
            context.assertFalse(Saddlebags.isWorn(horse), "bags stayed on without a saddle");
            context.assertTrue(droppedBags(context).size() == 1, "bags not dropped when the saddle came off");
            context.complete();
        });
    }

    @GameTest
    public void bagsDropWhenTheMountDies(TestContext context) {
        HorseEntity horse = tamedHorse(context);
        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        Saddlebags.fit(horse, new ItemStack(Saddlebags.SADDLEBAGS));
        horse.kill(context.getWorld());
        context.waitAndRun(2, () -> {
            context.assertTrue(droppedBags(context).size() == 1, "bags not dropped when the horse died");
            context.complete();
        });
    }
}
