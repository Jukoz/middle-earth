package net.sevenstars.middleearth.features.npcs.texturepresets;

import net.minecraft.registry.Registerable;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.brigand.BrigandTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.dale.DaleTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.goblintown.GoblinTownTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.gondor.GondorTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.hobgoblintribes.GundabadTexturePresetsPool.GundabadTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.isengard.IsengardTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.longbeards.erebor.EreborTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.lothlorien.LothlorienTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.mordor.MordorTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.moria.MoriaTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.rohan.RohanTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.shire.ShireTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.wildgoblin.WildGoblinTexturePresetsPool;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.woodlandrealm.WoodlandRealmTexturePresetsPool;

import java.util.List;

public class TexturePresetsRegistry {
    public static void bootstrap(Registerable<TexturePresetDataPool> context) {
        List<TexturePresetPool> pools = List.of(
                BrigandTexturePresetsPool.POOL,
                WildGoblinTexturePresetsPool.POOL,
                EreborTexturePresetsPool.POOL,
                DaleTexturePresetsPool.POOL,
                GondorTexturePresetsPool.POOL,
                RohanTexturePresetsPool.POOL,
                ShireTexturePresetsPool.POOL,
                LothlorienTexturePresetsPool.POOL,
                WoodlandRealmTexturePresetsPool.POOL,
                MordorTexturePresetsPool.POOL,
                GundabadTexturePresetsPool.POOL,
                GoblinTownTexturePresetsPool.POOL,
                MoriaTexturePresetsPool.POOL,
                IsengardTexturePresetsPool.POOL
        );
        pools.forEach(pool -> pool.presets().forEach(context::register));
    }
}
