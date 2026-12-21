package net.sevenstars.middleearth.features.cooking.brew.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.features.cooking.brew.BrewBlocks;
import net.sevenstars.middleearth.features.cooking.brew.BrewEffects;
import net.sevenstars.middleearth.features.cooking.brew.KegBlock;

/**
 * The keg's sign box, drinks set down on tables, and the Merry sway: from Merry II up the view drifts slowly in yaw and pitch, a degree and a
 * half per level, never the lurching of nausea.
 */
public final class BrewClient {
    private static final float SWAY_PER_LEVEL = 1.5F;
    private static float lastYaw, lastPitch;

    private BrewClient() {}

    public static void register() {
        BlockRenderLayerMap.putBlock(BrewBlocks.RED_GRAPE_BUSH, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(BrewBlocks.WHITE_GRAPE_BUSH, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(BrewBlocks.KEG, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(net.sevenstars.middleearth.features.cooking.showpiece.Showpieces.ALCOHOL_TABLE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(net.sevenstars.middleearth.features.cooking.showpiece.Showpieces.WEAPON_RACK, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(net.sevenstars.middleearth.features.cooking.showpiece.Showpieces.WEAPON_RACK_DOUBLE, BlockRenderLayer.CUTOUT);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(net.sevenstars.middleearth.features.cooking.showpiece.Showpieces.WEAPON_RACK_ENTITY,
                net.sevenstars.middleearth.features.cooking.showpiece.WeaponRackRenderer::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(net.sevenstars.middleearth.features.cooking.CookingBlockEntities.SET_DRINKS, SetDrinksRenderer::new);
        KegBlock.openSignScreen = pos -> MinecraftClient.getInstance().setScreen(new KegSignScreen(pos));
        ClientTickEvents.END_CLIENT_TICK.register(BrewClient::sway);
        DorwinionClient.register();
        // a placed cheese wheel: tint 0 its cut paste, 1 its rind, kept on its block entity
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, view, pos, tint) ->
            view != null && pos != null && view.getBlockEntity(pos) instanceof net.sevenstars.middleearth.features.cooking.cheese.CheeseWheelBlockEntity wheel
                ? wheel.color(tint) : (tint == 0 ? 0xF0D890 : 0xC8A050), net.sevenstars.middleearth.features.cooking.cheese.Cheese.WHEEL_BLOCK);
    }

    private static void sway(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        StatusEffectInstance merry = player == null ? null : player.getStatusEffect(BrewEffects.MERRY);
        int level = merry == null ? 0 : merry.getAmplifier();
        float amount = level * SWAY_PER_LEVEL;
        float yaw = 0, pitch = 0;
        if (player != null && amount > 0 && !client.isPaused()) {
            float t = player.age;
            yaw = MathHelper.sin(t * 0.05F) * amount;
            pitch = MathHelper.sin(t * 0.083F + 1.3F) * amount * 0.5F;
            player.setYaw(player.getYaw() + yaw - lastYaw);
            player.setPitch(MathHelper.clamp(player.getPitch() + pitch - lastPitch, -90, 90));
        }
        lastYaw = yaw;
        lastPitch = pitch;
    }
}
