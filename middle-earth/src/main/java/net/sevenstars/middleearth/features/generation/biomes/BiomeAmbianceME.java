package net.sevenstars.middleearth.features.generation.biomes;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.BiomeAdditionsSound;
import net.minecraft.sound.BiomeMoodSound;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBiomeData;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.Optional;

// The mood of a biome. Each biome picks one of the shared moods below where it is defined,
// and can change a single part of it for itself: MIRKWOOD.withFog(0.05f, 0.45f)
public final class BiomeAmbianceME {
    public static final BiomeAmbianceME CLEAR = sky(0x78A7FF, 0xC0D8FF);
    public static final BiomeAmbianceME HIGHLAND = sky(0x7DA2FF, 0xC0D8FF);
    public static final BiomeAmbianceME WATER = sky(0x7BA4FF, 0xC0D8FF);
    public static final BiomeAmbianceME SOUTHERN = sky(0x6EB1FF, 0xC4DFFF);
    // The Shire & the downs around it
    public static final BiomeAmbianceME GENTLE = sky(0x84ACF5, 0xC0D4F2);
    // Lindon, the Blue Mountains, Eregion & Rhun
    public static final BiomeAmbianceME LUMINOUS = sky(0x86B0FE, 0xC2DFFF);
    public static final BiomeAmbianceME DALE = sky(0x7D97FF, 0xB9D2FF);
    public static final BiomeAmbianceME FROZEN = sky(0x83A7FF, 0xA1BDE6);
    public static final BiomeAmbianceME DUNLAND = sky(0x7290E9, 0xC5D1C6);
    // Empty lands of Enedwaith & Rhudaur
    public static final BiomeAmbianceME SUBDUED = sky(0x7290E9, 0xA5C1EE);
    // Shaded vales & the eastern plains
    public static final BiomeAmbianceME SOFT = sky(0x7590E4, 0xBCCDEC);
    // Emyn Muil & old forests
    public static final BiomeAmbianceME DUSKY = sky(0x6A82C8, 0x9EB8E0);
    // Angmar, Nurn & the northern wilds
    public static final BiomeAmbianceME COLD_HAZE = sky(0x88A0DD, 0xB3C4DF);
    // Lands spoiled by Mordor
    public static final BiomeAmbianceME BLIGHTED = sky(0x86A0CA, 0xA8B7C2);
    // Marshes, troll country & the pools of the wastes under cloud
    public static final BiomeAmbianceME OVERCAST = sky(0x9CA8AB, 0x8D999B)
            .withParticles(Particles.MIST);
    // the whiteout comes only with the storm; under a clear sky the summit keeps a light high haze and its view
    public static final BiomeAmbianceME SNOWSTORM = sky(0xB4C0CC, 0xC6D0D8).withWeatherFog(0.0f, 0.35f, 0.5f, 1.0f)
            .withParticles(Particles.SNOW_HEAVY);
    public static final BiomeAmbianceME GREY = sky(0xB9B9B9, 0x817770);
    public static final BiomeAmbianceME GUNDABAD = sky(0xACA9B1, 0xA5A5B1);
    public static final BiomeAmbianceME DEAD_MARSHES = sky(0xB5B5B3, 0x6C767A).withFog(0.0f, 0.45f)
            .withParticles(Particles.MIST_THICK)
            .withSounds(Sounds.HAUNTED);
    public static final BiomeAmbianceME LORIEN_GOLD = sky(0x78A7FF, 0xD1CA75);
    public static final BiomeAmbianceME LORIEN_EDGE = sky(0x78A7FF, 0xAECA81);
    public static final BiomeAmbianceME WOODLAND_REALM = sky(0x86AEFE, 0xBACEC5);
    public static final BiomeAmbianceME WOODLAND_AUTUMN = sky(0x86AEFE, 0x7E8B80);
    public static final BiomeAmbianceME MIRKWOOD_EDGE = sky(0x73A4B0, 0x78827C).withFog(0.15f, 0.8f)
            .withParticles(Particles.MOTES_SPARSE);
    public static final BiomeAmbianceME MIRKWOOD = sky(0x6883A6, 0x677468);
    public static final BiomeAmbianceME DARK_MIRKWOOD = sky(0x50698C, 0x49584B);
    public static final BiomeAmbianceME MIRKWOOD_MARSH = sky(0x6A87A0, 0x869CA2)
            .withParticles(Particles.MIST);
    // Taur-nu-Fuin: Sauron's mist lies on the pines always, rain or none
    public static final BiomeAmbianceME TAUR_NU_FUIN = sky(0x3A4250, 0x262C2A).withFog(-0.05f, 0.3f)
            .withParticles(Particles.MIST_THICK)
            .withSounds(Sounds.MIRKWOOD)
            .withGloom(0.55f);
    public static final BiomeAmbianceME DOL_GULDUR = sky(0x383A70, 0x4D4955)
            .withParticles(Particles.CINDERS)
            .withSounds(Sounds.HAUNTED);
    public static final BiomeAmbianceME DAGORLAD = sky(0x6E76A0, 0x747581)
            .withParticles(Particles.DUST);
    // Brown Lands & the wastes before Mordor
    public static final BiomeAmbianceME WASTELAND = sky(0x535050, 0x4C4848);
    public static final BiomeAmbianceME MORGUL = sky(0x445A52, 0x38513D).withFog(0.0f, 0.5f)
            .withParticles(Particles.MIST_THICK)
            .withSounds(Sounds.HAUNTED);
    // Plains of Mordor
    public static final BiomeAmbianceME ASH = sky(0x292023, 0x1D151B).withFog(0.15f, 0.7f)
            .withParticles(Particles.ASHFALL_LIGHT)
            .withSounds(Sounds.MORDOR);
    // Mountains of Mordor & Udun
    public static final BiomeAmbianceME ASH_MOUNTAINS = sky(0x3F3636, 0x2F2727)
            .withParticles(Particles.CINDERS)
            .withSounds(Sounds.MORDOR);
    // The caves of the Misty Mountains from the top to the mithril: dark, so the fog of the depths reads as haze
    public static final BiomeAmbianceME MISTY_CAVE = sky(0x0D1014, 0x12161B);
    // The caves below the Dwarves' delvings
    public static final BiomeAmbianceME NAMELESS_DEEPS = sky(0x0A0D12, 0x05070A);
    // The dry deeps, pale with dust
    public static final BiomeAmbianceME GNAWED_TUNNELS = sky(0x4A463E, 0x5A564D)
            .withParticles(Particles.DUSTFALL);
    public static final BiomeAmbianceME GLOWWORM_GROTTO = sky(0x0A1A1D, 0x0A1F22)
            .withParticles(Particles.GLINTS);
    // Aglarond: dark until a torch is lit, and the drip of water into still pools
    public static final BiomeAmbianceME GLITTERING_CAVES = sky(0x0B0D10, 0x0E1014)
            .withSounds(Sounds.DRIPS);
    // the lava tubes of Gorgoroth: dark and dry, with the far rumble of the Mountain
    public static final BiomeAmbianceME LAVA_TUBES = sky(0x120C0B, 0x160E0C)
            .withSounds(Sounds.EMBERS);

    // Caves with fog of their own, in blocks from the camera and no matter the view distance: nothing is seen further than a ravine is wide
    public static final float UNDERGROUND_FOG_START = 50;
    public static final float UNDERGROUND_FOG_END = 105;
    private static final Set<RegistryKey<Biome>> UNDERGROUND_FOG = Set.of(
            BiomeKeyRegistryME.ICE_CAVE, BiomeKeyRegistryME.DRIPSTONE_CAVE, BiomeKeyRegistryME.MOUNTAIN_CAVE, BiomeKeyRegistryME.IZHERABAN_CAVE,
            BiomeKeyRegistryME.LIMESTONE_CAVE, BiomeKeyRegistryME.DOLOMITE_CAVE, BiomeKeyRegistryME.BASIC_CAVE, BiomeKeyRegistryME.LUSH_CAVE,
            BiomeKeyRegistryME.FUNGUS_CAVE, BiomeKeyRegistryME.MITHRIL_CAVE, BiomeKeyRegistryME.NAMELESS_DEEPS, BiomeKeyRegistryME.GNAWED_TUNNELS,
            BiomeKeyRegistryME.GLOWWORM_GROTTO);

    // their particles fall from the ceiling
    public static boolean fallsFromCeiling(RegistryKey<Biome> biome) {
        return biome == BiomeKeyRegistryME.GNAWED_TUNNELS;
    }

    public static boolean hasUndergroundFog(RegistryKey<Biome> biome) {
        return UNDERGROUND_FOG.contains(biome);
    }

    private final int skyColor;
    private final int fogColor;
    @Nullable
    private final Fog fog;
    @Nullable
    private final Particles particles;
    @Nullable
    private final Sounds sounds;

    // share of the daylight that reaches the ground under a lasting shroud, 1 for none
    private final float gloom;

    private BiomeAmbianceME(int skyColor, int fogColor, @Nullable Fog fog, @Nullable Particles particles, @Nullable Sounds sounds) {
        this(skyColor, fogColor, fog, particles, sounds, 1);
    }

    private BiomeAmbianceME(int skyColor, int fogColor, @Nullable Fog fog, @Nullable Particles particles, @Nullable Sounds sounds, float gloom) {
        this.skyColor = requireColor("sky", skyColor);
        this.fogColor = requireColor("fog", fogColor);
        this.fog = fog;
        this.particles = particles;
        this.sounds = sounds;
        if(!(gloom > 0 && gloom <= 1))
            throw new IllegalArgumentException("The gloom %s must be above 0 and at most 1".formatted(gloom));
        this.gloom = gloom;
    }

    public static BiomeAmbianceME sky(int skyColor, int fogColor) {
        return new BiomeAmbianceME(skyColor, fogColor, null, null, null);
    }

    public BiomeAmbianceME withSky(int skyColor, int fogColor) {
        return new BiomeAmbianceME(skyColor, fogColor, fog, particles, sounds, gloom);
    }

    // Both values are fractions of the view distance. A negative start thickens the fog at the camera
    public BiomeAmbianceME withFog(float start, float end) {
        return new BiomeAmbianceME(skyColor, fogColor, new Fog(start, end), particles, sounds, gloom);
    }

    public BiomeAmbianceME withWeatherFog(float start, float end, float clearStart, float clearEnd) {
        return new BiomeAmbianceME(skyColor, fogColor, new Fog(start, end, clearStart, clearEnd), particles, sounds, gloom);
    }

    public BiomeAmbianceME withoutFog() {
        return new BiomeAmbianceME(skyColor, fogColor, null, particles, sounds, gloom);
    }

    public BiomeAmbianceME withParticles(Particles particles) {
        return new BiomeAmbianceME(skyColor, fogColor, fog, particles, sounds, gloom);
    }

    public BiomeAmbianceME withoutParticles() {
        return new BiomeAmbianceME(skyColor, fogColor, fog, null, sounds, gloom);
    }

    public BiomeAmbianceME withSounds(Sounds sounds) {
        return new BiomeAmbianceME(skyColor, fogColor, fog, particles, sounds, gloom);
    }

    // dims the light of the sky on the ground, by day and night alike; the block light of torches is untouched
    public BiomeAmbianceME withGloom(float gloom) {
        return new BiomeAmbianceME(skyColor, fogColor, fog, particles, sounds, gloom);
    }

    public BiomeAmbianceME withoutSounds() {
        return new BiomeAmbianceME(skyColor, fogColor, fog, particles, null, gloom);
    }

    public int getSkyColor() {
        return skyColor;
    }

    public int getFogColor() {
        return fogColor;
    }

    @Nullable
    public Fog getFog() {
        return fog;
    }

    @Nullable
    public Particles getParticles() {
        return particles;
    }

    @Nullable
    public Sounds getSounds() {
        return sounds;
    }

    // The fog distance is not part of the biome file, the fog mixin reads it through of()
    public void applyTo(Biome.Builder biome) {
        biome.setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, ColorHelper.fullAlpha(skyColor))
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, ColorHelper.fullAlpha(fogColor));
        if(gloom < 1)
            biome.setEnvironmentAttribute(EnvironmentAttributes.SKY_LIGHT_FACTOR_VISUAL, gloom);
        if(particles != null)
            biome.setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, AmbientParticle.of(particles.particle(), particles.probability()));
        if(sounds == null) {
            biome.setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_SOUNDS_AUDIO, AmbientSounds.CAVE);
        } else {
            biome.setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_SOUNDS_AUDIO, new AmbientSounds(
                    Optional.ofNullable(sounds.loop()),
                    Optional.of(new BiomeMoodSound(sounds.mood(), Sounds.MOOD_TICK_DELAY, Sounds.MOOD_BLOCK_SEARCH_EXTENT, Sounds.MOOD_OFFSET)),
                    List.of(new BiomeAdditionsSound(sounds.additions(), Sounds.ADDITIONS_TICK_CHANCE))));
        }
    }

    // Null for caves & biomes of other dimensions
    @Nullable
    public static BiomeAmbianceME of(RegistryKey<Biome> biome) {
        return MapBiomeData.findAmbiance(biome);
    }

    private static int requireColor(String name, int color) {
        if(color < 0 || color > 0xFFFFFF)
            throw new IllegalArgumentException("The %s colour 0x%X is not a RGB colour".formatted(name, color));
        return color;
    }

    public record Fog(float start, float end, float clearStart, float clearEnd) {
        public Fog(float start, float end) {
            this(start, end, start, end);
        }

        public Fog {
            if(!(end > 0 && end <= 1))
                throw new IllegalArgumentException("The fog end %s must be above 0 and at most 1".formatted(end));
            if(!(start < end && start >= -1))
                throw new IllegalArgumentException("The fog start %s must be at least -1 and below the end %s".formatted(start, end));
            if(!(clearEnd > 0 && clearEnd <= 1) || !(clearStart < clearEnd && clearStart >= -1))
                throw new IllegalArgumentException("The clear fog %s to %s is out of range".formatted(clearStart, clearEnd));
        }
    }

    // The probability is the chance for each air block around the player to spawn a particle, every tick
    // Under cover means below trees & roofs only, which the biome particle mixin enforces
    public record Particles(ParticleEffect particle, float probability, boolean underCover) {
        public static final Particles ASHFALL_HEAVY = new Particles(ParticleTypes.WHITE_ASH, 0.1f);
        public static final Particles ASHFALL = new Particles(ParticleTypes.WHITE_ASH, 0.07f);
        public static final Particles ASHFALL_LIGHT = new Particles(ParticleTypes.WHITE_ASH, 0.04f);
        public static final Particles CINDERS = new Particles(ParticleTypes.ASH, 0.03f);
        public static final Particles DUST = new Particles(ParticleTypes.ASH, 0.015f);

        public static final Particles MIST_THICK = new Particles(ParticleTypeRegistryME.BIOME_FOG_PARTICLE, 0.004f);
        public static final Particles MIST = new Particles(ParticleTypeRegistryME.BIOME_FOG_PARTICLE, 0.003f);

        public static final Particles MOTES_THICK = new Particles(ParticleTypes.MYCELIUM, 0.02f).onlyUnderCover();
        public static final Particles MOTES = new Particles(ParticleTypes.MYCELIUM, 0.012f).onlyUnderCover();
        public static final Particles MOTES_SPARSE = new Particles(ParticleTypes.MYCELIUM, 0.006f).onlyUnderCover();
        public static final Particles STUFFY_AIR = new Particles(ParticleTypes.SPORE_BLOSSOM_AIR, 0.006f).onlyUnderCover();

        // rolled for every air block near the camera, but only the ones under a ceiling count (see ClientWorldMixin)
        public static final Particles DUSTFALL = new Particles(ParticleTypes.WHITE_ASH, 0.025f);
        public static final Particles GLINTS = new Particles(ParticleTypes.GLOW, 0.0015f);

        public static final Particles SNOW_HEAVY = new Particles(ParticleTypes.SNOWFLAKE, 0.05f);
        public static final Particles SNOW = new Particles(ParticleTypes.SNOWFLAKE, 0.025f);

        public Particles {
            if(!(probability > 0 && probability <= 1))
                throw new IllegalArgumentException("The particle probability %s must be above 0 and at most 1".formatted(probability));
        }

        public Particles(ParticleEffect particle, float probability) {
            this(particle, probability, false);
        }

        public Particles onlyUnderCover() {
            return new Particles(particle, probability, true);
        }
    }

    public record Sounds(RegistryEntry<SoundEvent> loop, RegistryEntry<SoundEvent> mood, RegistryEntry<SoundEvent> additions) {
        private static final int MOOD_TICK_DELAY = 6000;
        private static final int MOOD_BLOCK_SEARCH_EXTENT = 8;
        private static final double MOOD_OFFSET = 2.0;
        private static final double ADDITIONS_TICK_CHANCE = 0.0111;

        public static final Sounds MOUNT_DOOM = new Sounds(SoundEvents.AMBIENT_BASALT_DELTAS_LOOP, SoundEvents.AMBIENT_BASALT_DELTAS_MOOD, SoundEvents.AMBIENT_BASALT_DELTAS_ADDITIONS);
        public static final Sounds MORDOR = new Sounds(SoundEvents.AMBIENT_NETHER_WASTES_LOOP, SoundEvents.AMBIENT_NETHER_WASTES_MOOD, SoundEvents.AMBIENT_NETHER_WASTES_ADDITIONS);
        public static final Sounds HAUNTED = new Sounds(SoundEvents.AMBIENT_SOUL_SAND_VALLEY_LOOP, SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD, SoundEvents.AMBIENT_SOUL_SAND_VALLEY_ADDITIONS);
        public static final Sounds MIRKWOOD = new Sounds(SoundEvents.AMBIENT_WARPED_FOREST_LOOP, SoundEvents.AMBIENT_WARPED_FOREST_MOOD, SoundEvents.AMBIENT_WARPED_FOREST_ADDITIONS);
        public static final Sounds EMBERS = new Sounds(null, SoundEvents.AMBIENT_BASALT_DELTAS_MOOD, SoundEvents.AMBIENT_BASALT_DELTAS_ADDITIONS);
        public static final Sounds DRIPS = new Sounds(null, SoundEvents.AMBIENT_CAVE, RegistryEntry.of(SoundEvents.BLOCK_POINTED_DRIPSTONE_DRIP_WATER));
        public static final Sounds SPIDER_NESTS = new Sounds(SoundEvents.AMBIENT_CRIMSON_FOREST_LOOP, SoundEvents.AMBIENT_CRIMSON_FOREST_MOOD, SoundEvents.AMBIENT_CRIMSON_FOREST_ADDITIONS);
    }
}
