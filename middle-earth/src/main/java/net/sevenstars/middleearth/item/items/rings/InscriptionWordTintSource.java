package net.sevenstars.middleearth.item.items.rings;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.item.tint.TintSource;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.ColorHelper;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.InscriptionScrollDataComponent;
import net.sevenstars.middleearth.registries.content.rings.RingWordRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingWord;
import org.jetbrains.annotations.Nullable;

/** Client tint: an inscription scroll's tie takes its word's colour (the tier's plain string while unread). */
public class InscriptionWordTintSource implements TintSource {
    public static final MapCodec<InscriptionWordTintSource> CODEC = MapCodec.unit(new InscriptionWordTintSource());

    @Override
    public int getTint(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity user) {
        InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
        if (scroll == null) {
            return -1;
        }
        ClientWorld lookup = world != null ? world : MinecraftClient.getInstance().world;
        int color = scroll.word()
                .flatMap(word -> RingWordRegistry.get(lookup == null ? null : lookup.getRegistryManager(), word))
                .map(RingWord::color).orElse(scroll.tier().tieColor());
        return ColorHelper.fullAlpha(color);
    }

    @Override
    public MapCodec<InscriptionWordTintSource> getCodec() {
        return CODEC;
    }
}
