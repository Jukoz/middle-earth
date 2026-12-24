package net.sevenstars.middleearth.features.wildlife;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;

import static net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.*;

/**
 * Wild horse coats of the steppe: a horse first loaded in Rhûn or the eastern Rhovanion plains or Khand may be dun or grullo.
 * The coat is rolled once (0 = its own vanilla coat) and kept on the horse, so taming and leading it away keep it.
 */
public class SteppeHorses {
    public static final int OWN = 0, DUN = 1, GRULLO = 2;
    public static final AttachmentType<Integer> COAT = AttachmentRegistry.create(MiddleEarth.id("steppe_coat"),
            builder -> builder.persistent(Codec.INT).syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.all()));

    private static final List<RegistryKey<Biome>> STEPPE = List.of(RHUN, RHUN_FIELD, EASTERN_RHOVANION, SOUTHEAST_RHOVANION,
            SOUTHEAST_RHOVANION_FIELD, KHAND, KHAND_SCRUB, KHAND_UPLANDS, KHAND_GROVES);

    static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(entity instanceof HorseEntity horse) || horse.hasAttached(COAT)) return;
            RegistryEntry<Biome> biome = world.getBiome(horse.getBlockPos());
            int coat = OWN;
            if (STEPPE.stream().anyMatch(biome::matchesKey)) {
                float roll = horse.getRandom().nextFloat();
                coat = roll < 0.4F ? DUN : roll < 0.65F ? GRULLO : OWN;
            }
            horse.setAttached(COAT, coat);
        });
    }
}
