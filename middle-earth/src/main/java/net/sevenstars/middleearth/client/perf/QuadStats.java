package net.sevenstars.middleearth.client.perf;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BlockModelPart;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Measurement only, off unless -Dmiddleearth.quadStats=true: once the first world is open, counts the baked block-model
 * quads every block state reaches and how many of them are equal copies, to size a quad-sharing pass before building one.
 */
@Environment(EnvType.CLIENT)
public final class QuadStats {
    private static final Logger LOG = LoggerFactory.getLogger("middle-earth/quads");
    private static boolean done;

    private QuadStats() {
    }

    public static void register() {
        if (!Boolean.getBoolean("middleearth.quadStats")) return;
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (done || client.world == null) return;
            done = true;
            count(client);
        });
    }

    private static void count(MinecraftClient client) {
        long start = System.nanoTime();
        Set<BakedQuad> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<BakedQuad> distinct = new HashSet<>();
        Set<BlockStateModel> models = Collections.newSetFromMap(new IdentityHashMap<>());
        Direction[] faces = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        List<BlockModelPart> parts = new ArrayList<>();
        int states = 0;
        for (Block block : Registries.BLOCK) {
            for (BlockState state : block.getStateManager().getStates()) {
                states++;
                BlockStateModel model = client.getBlockRenderManager().getModel(state);
                if (!models.add(model)) continue;
                // several draws, so weighted models show more of their variants
                for (int seed = 0; seed < 4; seed++) {
                    parts.clear();
                    model.addParts(Random.create(seed), parts);
                    for (BlockModelPart part : parts) {
                        for (Direction face : faces) {
                            for (BakedQuad quad : part.getQuads(face)) {
                                if (seen.add(quad)) distinct.add(quad);
                            }
                        }
                    }
                }
            }
        }
        long copies = seen.size() - distinct.size();
        LOG.info("Block quads: {} states, {} distinct models, {} quad objects reached, {} distinct, {} equal copies (~{} MB) in {} ms",
                states, models.size(), seen.size(), distinct.size(), copies, copies * 104 >> 20, (System.nanoTime() - start) / 1_000_000);
    }
}
