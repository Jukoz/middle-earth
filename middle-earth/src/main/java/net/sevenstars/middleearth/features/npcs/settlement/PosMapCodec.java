package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

// A map by cell saved as a list of rows, as a map key in nbt is a string. It reads back as one that can be changed
class PosMapCodec {
    static <T> Codec<Map<BlockPos, T>> of(String pos, String value, Codec<T> codec) {
        return Codec.mapPair(BlockPos.CODEC.fieldOf(pos), codec.fieldOf(value)).codec().listOf().xmap(
                rows -> rows.stream().collect(Collectors.toMap(Pair::getFirst, Pair::getSecond, (first, second) -> second, HashMap::new)),
                map -> map.entrySet().stream().map(row -> Pair.of(row.getKey(), row.getValue())).toList());
    }
}
