package net.sevenstars.middleearth.features.smithing.heat;

/** A heat source's block entity that a bellows can blow on, heating faster for a short while after each pump. */
public interface BellowsFed {
    boolean bellowsBoosted();
}
