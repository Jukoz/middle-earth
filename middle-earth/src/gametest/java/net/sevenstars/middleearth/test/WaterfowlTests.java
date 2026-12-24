package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.of_beasts_and_wild_things.entity.EntitiesWT;
import net.sevenstars.of_beasts_and_wild_things.entity.waterfowl.WaterfowlEntity;

// Ducks and geese let go on the bed of a deep pond come up and ride on top, with about a third of the body under.
public class WaterfowlTests {
    private static void pond(TestContext context) {
        for (int x = 0; x <= 4; x++)
            for (int z = 0; z <= 4; z++)
                for (int y = 1; y <= 7; y++) {
                    boolean wall = x == 0 || x == 4 || z == 0 || z == 4 || y == 1;
                    // the rim stands two blocks over the water so a bird can neither step nor hop out
                    if (wall) context.setBlockState(new BlockPos(x, y, z), Blocks.STONE.getDefaultState());
                    else if (y <= 5) context.setBlockState(new BlockPos(x, y, z), Blocks.WATER.getDefaultState());
                }
        context.setBlockState(new BlockPos(1, 2, 1), Blocks.SEAGRASS.getDefaultState());
    }

    private static void assertOnTop(TestContext context, WaterfowlEntity bird, String when) {
        double under = bird.getFluidHeight(FluidTags.WATER) / bird.getHeight();
        context.assertTrue(bird.isTouchingWater(), "left the water " + when);
        context.assertTrue(under > 0.2 && under < 0.5, String.format("%.0f%% of the body under water %s", under * 100, when));
    }

    // let go on the bed of a pond four deep; it has to come up and then stay up
    private static void ridesOnTop(TestContext context, EntityType<? extends WaterfowlEntity> type, boolean baby) {
        pond(context);
        WaterfowlEntity bird = context.spawnEntity(type, new BlockPos(2, 2, 2));
        if (baby) bird.setBaby(true);
        context.runAtTick(120, () -> assertOnTop(context, bird, "after surfacing"));
        context.runAtTick(220, () -> {
            assertOnTop(context, bird, "five seconds later");
            context.complete();
        });
    }

    // a flowing channel a block deep: the current carries the duck along but never pulls it under
    @GameTest(maxTicks = 160)
    public void duckRidesAFlowingChannel(TestContext context) {
        for (int x = 0; x <= 7; x++)
            for (int z = 0; z <= 2; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.STONE.getDefaultState());
                if (z != 1 || x == 0 || x == 7) context.setBlockState(new BlockPos(x, 2, z), Blocks.STONE.getDefaultState());
            }
        context.setBlockState(new BlockPos(1, 2, 1), Blocks.WATER.getDefaultState());
        context.runAtTick(40, () -> {
            WaterfowlEntity duck = context.spawnEntity(EntitiesWT.DUCK, new BlockPos(3, 2, 1));
            context.runAtTick(140, () -> {
                double under = duck.getFluidHeight(FluidTags.WATER) / duck.getHeight();
                context.assertTrue(under < 0.5, String.format("%.0f%% of the body under the current", under * 100));
                context.complete();
            });
        });
    }

    @GameTest(maxTicks = 240)
    public void duckComesUpAndRidesOnTop(TestContext context) {
        ridesOnTop(context, EntitiesWT.DUCK, false);
    }

    @GameTest(maxTicks = 240)
    public void gooseComesUpAndRidesOnTop(TestContext context) {
        ridesOnTop(context, EntitiesWT.GOOSE, false);
    }

    @GameTest(maxTicks = 240)
    public void ducklingComesUpAndRidesOnTop(TestContext context) {
        ridesOnTop(context, EntitiesWT.DUCK, true);
    }
}
