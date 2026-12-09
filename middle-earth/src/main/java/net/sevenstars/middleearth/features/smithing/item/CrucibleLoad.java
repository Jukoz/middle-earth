package net.sevenstars.middleearth.features.smithing.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.heat.Cooling;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;

import java.util.List;

/**
 * A crucible's contents, carried or standing: its unmelted load, its metal (mB) and of what, its heat when it left the
 * fire (0..1 of 120) and the world time it did. Out of the fire it cools on the hot-metal curve (Cooling), four minutes
 * from full to cold, and is pourable while any heat is left.
 */
public record CrucibleLoad(List<ItemStack> inputs, int storage, String metal, float heat, long since) {
    public static final CrucibleLoad EMPTY = new CrucibleLoad(List.of(), 0, "empty", 0, 0);
    public static final int FULL = 64 * 144;

    public static final Codec<CrucibleLoad> CODEC = RecordCodecBuilder.create(i -> i.group(
        ItemStack.CODEC.listOf().optionalFieldOf("inputs", List.of()).forGetter(CrucibleLoad::inputs),
        Codec.INT.optionalFieldOf("storage", 0).forGetter(CrucibleLoad::storage),
        Codec.STRING.optionalFieldOf("metal", "empty").forGetter(CrucibleLoad::metal),
        Codec.FLOAT.optionalFieldOf("heat", 0F).forGetter(CrucibleLoad::heat),
        Codec.LONG.optionalFieldOf("since", 0L).forGetter(CrucibleLoad::since)).apply(i, CrucibleLoad::new));
    public static final PacketCodec<RegistryByteBuf, CrucibleLoad> PACKET_CODEC = PacketCodec.tuple(
        ItemStack.PACKET_CODEC.collect(PacketCodecs.toList()), CrucibleLoad::inputs, PacketCodecs.VAR_INT, CrucibleLoad::storage,
        PacketCodecs.STRING, CrucibleLoad::metal, PacketCodecs.FLOAT, CrucibleLoad::heat, PacketCodecs.VAR_LONG, CrucibleLoad::since,
        CrucibleLoad::new);

    public CrucibleLoad(List<ItemStack> inputs, int storage, String metal, float heat) {
        this(inputs, storage, metal, heat, 0L);
    }

    public boolean molten(long now) {
        return storage > 0 && heatAt(now) > 0;
    }

    public CrucibleLoad withoutInputs() {
        return new CrucibleLoad(List.of(), storage, metal, heat, since);
    }

    /** What a broken crucible keeps: cooled, all of it; still molten, the metal is lost and the unmelted load spills. */
    public CrucibleLoad keptOnBreak(World world, BlockPos pos) {
        if (!molten(world.getTime())) return this;
        for (ItemStack in : inputs) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, in.copy());
        world.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.8F, 0.8F);
        return EMPTY;
    }

    public boolean isEmpty() {
        return inputs.isEmpty() && storage == 0;
    }

    /** Its heat at world time {@code now}: what it left the fire with, cooled since on the hot-metal curve. */
    public float heatAt(long now) {
        if (heat <= 0) return 0F;
        return (float) (Cooling.after(heat * HeatSource.KEPT_MAX, (now - since) / 20.0) / HeatSource.KEPT_MAX);
    }

    /** How full it is, molten and unmelted alike, against a full pot of 64 ingots. */
    public float fill() {
        int mb = storage;
        for (ItemStack in : inputs) mb += in.getCount() * 144;
        return Math.min(1F, (float) mb / FULL);
    }
}
