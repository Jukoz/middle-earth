package net.sevenstars.middleearth.features.generation.ruins;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.world.gen.structure.StructureType;
import net.sevenstars.middleearth.MiddleEarth;

// The code-built First Age ruins of the Beleriand islands.
public final class Ruins {
    public static final StructureType<HimringFortressStructure> HIMRING_FORTRESS = () -> HimringFortressStructure.CODEC;
    public static final StructureType<IslandRuinStructure> ISLAND_RUIN = () -> IslandRuinStructure.CODEC;

    private Ruins() {
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_TYPE, MiddleEarth.id("himring_fortress"), HIMRING_FORTRESS);
        HimringFortressPiece.register();
        HimringBreakthroughPiece.register();
        net.sevenstars.middleearth.entity.ghost.HimringGhostEvents.register();
        RuinSeedProcessor.register();
        DigSpotProcessor.register();
        net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.register();
        Registry.register(Registries.STRUCTURE_TYPE, MiddleEarth.id("island_ruin"), ISLAND_RUIN);
        IslandRuinPiece.register();
    }
}
