package net.sevenstars.middleearth.features.carving.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.carving.CarvingStore;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;

@Environment(EnvType.CLIENT)
public class CarvingClient implements ClientFeature {
    @Override
    public void registerClient() {
        UseBlockCallback.EVENT.register(CarvingClient::use);
        CarvingRenderer.register();
    }

    private static ActionResult use(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (!world.isClient() || hand != Hand.MAIN_HAND || player.isSpectator() || !CarvingStore.holdsTools(player)) return ActionResult.PASS;
        BlockPos pos = hit.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (!CarvingStore.carvable(state) || CarvingStore.box(world, pos, state) == null) return ActionResult.PASS;
        if (CarvingStore.get(world, pos, hit.getSide()) != null) {
            player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".stone_carving.carved"), true);
            return ActionResult.SUCCESS;
        }
        boolean mithril = player.getOffHandStack().isOf(ToolItemsME.MITHRIL_CHISEL);
        MinecraftClient.getInstance().setScreen(new CarvingScreen(pos.toImmutable(), hit.getSide(), state, mithril,
            player.isCreative() || hasDust(player.getInventory())));
        return ActionResult.SUCCESS;
    }

    private static boolean hasDust(PlayerInventory inventory) {
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i).isOf(ResourceItemsME.ITHILDIN_DUST)) return true;
        }
        return false;
    }
}
