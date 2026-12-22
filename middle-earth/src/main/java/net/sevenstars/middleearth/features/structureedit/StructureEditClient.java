package net.sevenstars.middleearth.features.structureedit;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.StructureBlockBlockEntity;
import net.minecraft.block.enums.StructureBlockMode;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.ActionResult;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.event.KeyInputHandler;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolRenderer;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolSelection;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import org.lwjgl.glfw.GLFW;

public class StructureEditClient implements ClientFeature {
    // Used by the builder's tool while picking corners
    public static KeyBinding cancelBoundsKey;

    @Override
    public void registerClient() {
        cancelBoundsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.%s.cancel_bounds".formatted(MiddleEarth.MOD_ID),
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, KeyInputHandler.ME_KEY_CATEGORY));
        BuildersToolRenderer.register();
        BuildersToolSelection.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if(client.world == null || !client.world.hasAttached(BuilderSync.PAUSED))
                return;
            // Particles don't tick in a paused world, so they would hang in the air
            client.particleManager.clearParticles();
            // Displays set themselves up on their first tick, and would stay unseen
            for(Entity entity : client.world.getEntities()) {
                if(entity instanceof DisplayEntity && entity.age == 0)
                    client.world.tickEntity(entity);
            }
        });
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, world) -> forget());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(StructureEditClient::forget));
        // The server side of the click is in BuildersToolItem
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if(!world.isClient() || !BuildersToolItem.isInHand(player, hand))
                return ActionResult.PASS;
            BlockState state = world.getBlockState(hit.getBlockPos());
            if(state.isOf(Blocks.JIGSAW) && player.isCreativeLevelTwoOp())
                return player.isSneaking() ? ActionResult.SUCCESS : ActionResult.PASS;
            // A section's structure block opens the tool's section screen instead of its own, which limits the box to 48
            if(player.isCreativeLevelTwoOp() && state.isOf(Blocks.STRUCTURE_BLOCK) && world.getBlockEntity(hit.getBlockPos()) instanceof StructureBlockBlockEntity block
                    && block.getMode() == StructureBlockMode.SAVE && block.hasStructureName())
                BuildersToolSelection.openSectionScreen(hit.getBlockPos().toImmutable());
            return player.isCreativeLevelTwoOp() ? ActionResult.SUCCESS : ActionResult.FAIL;
        });
    }

    private static void forget() {
        BuildersToolRenderer.forget();
        BuildersToolSelection.unselect();
    }
}
