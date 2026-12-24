package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.GlowLichenBlock;
import net.minecraft.block.HangingRootsBlock;
import net.minecraft.block.VineBlock;
import net.minecraft.registry.Registries;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.features.farming.stake.StakedCropBlock;
import net.sevenstars.middleearth.perf.StateFlags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * The far view's scan for buildings looks through anything with nothing to stand on (vines, hanging moss and roots),
 * so they never stand in as towers, while walls, bricks and lanterns still count.
 */
public class FarViewScanTests {
    private static final Logger LOG = LoggerFactory.getLogger("FarViewScanTests");

    @GameTest
    public void hangingPlantsAreLookedThrough(TestContext ctx) {
        List<String> wrong = new ArrayList<>();
        int hanging = 0;
        for (Block b : Registries.BLOCK) {
            String path = Registries.BLOCK.getId(b).getPath();
            boolean plant = b instanceof VineBlock || b instanceof HangingRootsBlock || b instanceof GlowLichenBlock
                    || path.contains("hanging_moss") || path.contains("hanging_roots") || path.endsWith("vines") || path.endsWith("vine");
            // staked crops (grape and hop vines) stand on a real post, so they rightly count as solid
            if (!plant || b instanceof StakedCropBlock) continue;
            hanging++;
            if (!StateFlags.hangsLoose(b.getDefaultState())) wrong.add(Registries.BLOCK.getId(b).toString());
        }
        LOG.info("Far view: {} hanging plant blocks checked, {} counted as solid: {}", hanging, wrong.size(), wrong);
        ctx.assertTrue(wrong.isEmpty(), "hanging plants counted as solid: " + wrong);
        for (Block b : new Block[]{Blocks.STONE_BRICKS, Blocks.COBBLESTONE_WALL, Blocks.LANTERN, Blocks.OAK_PLANKS, Blocks.STONE_BRICK_STAIRS}) {
            ctx.assertTrue(!StateFlags.hangsLoose(b.getDefaultState()), Registries.BLOCK.getId(b) + " looked through");
        }
        ctx.complete();
    }
}
