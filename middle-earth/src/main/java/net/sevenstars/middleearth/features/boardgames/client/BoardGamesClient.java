package net.sevenstars.middleearth.features.boardgames.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.boardgames.BoardGames;

/** Client side of the board games: cut-out board models, the piece renderers and the game HUD. */
@Environment(EnvType.CLIENT)
public class BoardGamesClient implements ClientFeature {
    @Override
    public void registerClient() {
        BoardGames.BOARDS.forEach(board -> BlockRenderLayerMap.putBlock(board, BlockRenderLayer.CUTOUT));
        BlockRenderLayerMap.putBlock(BoardGames.KNUCKLEBONES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(BoardGames.BOARD_GAME_PIECE, BlockRenderLayer.CUTOUT);
        BlockEntityRendererFactories.register(BoardGames.BOARD_ENTITY, BoardGameRenderer::new);
        BlockEntityRendererFactories.register(BoardGames.KNUCKLEBONES_ENTITY, KnucklebonesRenderer::new);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, MiddleEarth.id("board_game_hud"), BoardGameHud::render);
    }
}
