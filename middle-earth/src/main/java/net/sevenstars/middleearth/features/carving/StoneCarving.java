package net.sevenstars.middleearth.features.carving;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;

/**
 * Text cut into one face of a stone block. {@code up} is where the top of the text points: up on side faces, the way the
 * carver faced on tops and bottoms.
 */
public record StoneCarving(BlockPos pos, Direction face, Direction up, CarvingScript script, List<String> lines,
                           boolean ithildin, boolean large) {
    public static final int MAX_LINES = 4;
    public static final int MAX_LARGE_LINES = 2;
    public static final int MAX_CHARS = 20;

    public static final Codec<StoneCarving> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BlockPos.CODEC.fieldOf("pos").forGetter(StoneCarving::pos),
        Direction.CODEC.fieldOf("face").forGetter(StoneCarving::face),
        Direction.CODEC.fieldOf("up").forGetter(StoneCarving::up),
        CarvingScript.CODEC.fieldOf("script").forGetter(StoneCarving::script),
        Codec.STRING.listOf().fieldOf("lines").forGetter(StoneCarving::lines),
        Codec.BOOL.optionalFieldOf("ithildin", false).forGetter(StoneCarving::ithildin),
        Codec.BOOL.optionalFieldOf("large", false).forGetter(StoneCarving::large)
    ).apply(instance, StoneCarving::new));

    public static final PacketCodec<ByteBuf, List<StoneCarving>> LIST_PACKET_CODEC = PacketCodecs.codec(CODEC.listOf());

    public boolean at(BlockPos at, Direction side) {
        return pos.equals(at) && face == side;
    }

    public static int maxLines(boolean large) {
        return large ? MAX_LARGE_LINES : MAX_LINES;
    }

    /** Lines as the server keeps them: no formatting codes or control characters, trimmed to the caps. */
    public static List<String> clean(List<String> lines, boolean large) {
        return lines.stream().limit(maxLines(large)).map(line -> {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < line.length() && out.length() < MAX_CHARS; i++) {
                char c = line.charAt(i);
                if (c == '\u00a7') {
                    i++;
                } else if (!Character.isISOControl(c)) {
                    out.append(c);
                }
            }
            return out.toString().strip();
        }).toList();
    }
}
