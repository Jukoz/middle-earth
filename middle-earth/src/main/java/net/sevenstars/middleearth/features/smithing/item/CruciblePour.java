package net.sevenstars.middleearth.features.smithing.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;

/**
 * A pour under way from Locking Crucible Tongs onto the Casting Bench at {@code bench}, begun at world time {@code start},
 * made from the bench's {@code side} (PourStance). One click runs it all: the smith steps to the stance, raises the
 * crucible level, and is held there while it rolls over to its side, the stream runs, and it rolls back and lowers. The
 * metal lands as the stream begins.
 */
public record CruciblePour(BlockPos bench, long start, Direction side) {
    /** Ticks: walked in by STEP, raised level by RAISE, tipped by POUR_AT (stream starts), stream until STREAM_END, back by TICKS. */
    public static final int STEP = 16, RAISE = 34, POUR_AT = 66, STREAM_END = 100, TICKS = 128;

    public static final Codec<CruciblePour> CODEC = RecordCodecBuilder.create(i -> i.group(
        BlockPos.CODEC.fieldOf("bench").forGetter(CruciblePour::bench),
        Codec.LONG.fieldOf("start").forGetter(CruciblePour::start),
        Direction.CODEC.fieldOf("side").forGetter(CruciblePour::side)).apply(i, CruciblePour::new));
    public static final PacketCodec<ByteBuf, CruciblePour> PACKET_CODEC = PacketCodec.tuple(
        BlockPos.PACKET_CODEC, CruciblePour::bench, PacketCodecs.VAR_LONG, CruciblePour::start, Direction.PACKET_CODEC, CruciblePour::side,
        CruciblePour::new);

    /** How far over the crucible lies at {@code age} ticks, 0 upright to 1 on its side, eased in and out. */
    public static float roll(float age) {
        return ease(age < RAISE ? 0 : age < POUR_AT ? (age - RAISE) / (POUR_AT - RAISE) : back(age));
    }

    /** How far the crucible is raised to level at {@code age} ticks, 0 carried to 1 level. */
    public static float raise(float age) {
        return ease(age < STEP ? 0 : age < RAISE ? (age - STEP) / (RAISE - STEP) : back(age));
    }

    public static boolean streaming(float age) {
        return age >= POUR_AT && age < STREAM_END;
    }

    private static float back(float age) {
        return age < STREAM_END ? 1 : 1 - (age - STREAM_END) / (TICKS - STREAM_END);
    }

    // a heavy pot's ease: slow to get moving and slow to settle, no snap at either end
    private static float ease(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * t * (t * (6 * t - 15) + 10);
    }
}
