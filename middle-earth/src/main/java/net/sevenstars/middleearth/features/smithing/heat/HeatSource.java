package net.sevenstars.middleearth.features.smithing.heat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.block.Block;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.wheel.ActionWheel;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A heat source from data ({@code data/<namespace>/middle-earth/heat_source/}): blocks a smith can heat a piece at,
 * holding it in with tongs or setting it down on it. Held, heat climbs from cold to {@code max_heat} in
 * {@code seconds_to_max}; set down, it takes {@code set_down_factor} times as long. A piece keeps at most
 * {@link #KEPT_MAX} once out; a source capped above that (lava) runs on to {@link #BURNT}, where the piece is lost.
 * Synced, so both sides agree on when the tongs start heating.
 */
public record HeatSource(List<Block> blocks, List<TagKey<Block>> blockTags, Map<String, String> properties,
                         int maxHeat, float secondsToMax, float setDownFactor,
                         Optional<ParticleEffect> particle, Optional<Identifier> sound) {
    /** The most heat a piece holds once out of the fire; at BURNT it is gone. */
    public static final int KEPT_MAX = 120, BURNT = 140;

    public static final Codec<HeatSource> CODEC = RecordCodecBuilder.create(i -> i.group(
        Registries.BLOCK.getCodec().listOf().optionalFieldOf("blocks", List.of()).forGetter(HeatSource::blocks),
        TagKey.unprefixedCodec(RegistryKeys.BLOCK).listOf().optionalFieldOf("block_tags", List.of()).forGetter(HeatSource::blockTags),
        Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("properties", Map.of()).forGetter(HeatSource::properties),
        Codec.intRange(1, BURNT).fieldOf("max_heat").forGetter(HeatSource::maxHeat),
        Codec.floatRange(0.05F, 600F).fieldOf("seconds_to_max").forGetter(HeatSource::secondsToMax),
        Codec.floatRange(1F, 100F).optionalFieldOf("set_down_factor", 2.5F).forGetter(HeatSource::setDownFactor),
        ParticleTypes.TYPE_CODEC.optionalFieldOf("particle").forGetter(HeatSource::particle),
        Identifier.CODEC.optionalFieldOf("sound").forGetter(HeatSource::sound)
    ).apply(i, HeatSource::new));

    public static @Nullable HeatSource at(World world, BlockPos pos) {
        return of(world, world.getBlockState(pos));
    }

    // the source each block state matches, per registry (client and server each have one; a reload makes a new one)
    private static final Map<Object, Map<BlockState, java.util.Optional<HeatSource>>> BY_STATE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    public static @Nullable HeatSource of(World world, BlockState state) {
        var registry = world.getRegistryManager().getOrThrow(DynamicRegistriesME.HEAT_SOURCE);
        Map<BlockState, java.util.Optional<HeatSource>> cache = BY_STATE.computeIfAbsent(registry, r -> new java.util.concurrent.ConcurrentHashMap<>());
        return cache.computeIfAbsent(state, s -> {
            for (HeatSource source : registry) {
                if (ActionWheel.blockFits(source.blocks, source.blockTags, source.properties, s)) return java.util.Optional.of(source);
            }
            return java.util.Optional.empty();
        }).orElse(null);
    }

    /** Heat after one more tick here: it climbs toward the cap and never drops. */
    public float heated(float heat, boolean setDown) {
        float perTick = maxHeat / (secondsToMax * 20F) / (setDown ? setDownFactor : 1F);
        return heat >= maxHeat ? heat : Math.min(maxHeat, heat + perTick);
    }

    public static boolean burnsAway(float heat) {
        return heat >= BURNT;
    }

    /** What the piece itself carries: anything past KEPT_MAX is lost the moment it leaves the fire. */
    public static int kept(float heat) {
        return (int) Math.min(heat, KEPT_MAX);
    }

    public void effects(ServerWorld world, Vec3d at, int ticks) {
        if (ticks % 4 == 0) {
            particle.ifPresent(effect -> world.spawnParticles(effect, at.x, at.y, at.z, 2, 0.08, 0.04, 0.08, 0.01));
        }
        if (ticks % 20 == 1) {
            sound.ifPresent(id -> world.playSound(null, at.x, at.y, at.z, SoundEvent.of(id), SoundCategory.BLOCKS, 0.6F, 1.0F));
        }
    }
}
