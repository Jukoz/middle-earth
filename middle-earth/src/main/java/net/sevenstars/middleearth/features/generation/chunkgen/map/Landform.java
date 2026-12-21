package net.sevenstars.middleearth.features.generation.chunkgen.map;

import java.util.ArrayList;
import java.util.List;

// One lowland landform as read from data/middle-earth/worldgen/landforms.json: its shape, its numbers and the biomes
// that use it. All heights are blocks above the biome's own base height; top is where the soft ceiling starts.
final class Landform {
    String name = "";
    String shape = "downs";
    List<String> biomes = new ArrayList<>();
    int salt = 0;
    double scale = 256;        // blocks across one hill or valley
    double amp = 12;           // main relief
    double detail = 0.15;      // small bumps, as a share of amp
    double warp = 0.4;         // how far the pattern is bent, as a share of scale
    double rugged = 0;         // ridged crags on top, as a share of amp
    double top = 18;           // soft ceiling
    double lift = 0;           // flat raise of the whole landform
    double step = 6;           // terrace height
    double gully = 0;          // gully depth
    double crack = 0;          // fissure depth
    double wind = 30;          // dune wind direction, degrees
    double wavelength = 40;    // dune spacing
}
