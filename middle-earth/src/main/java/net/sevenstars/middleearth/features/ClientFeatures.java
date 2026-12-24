package net.sevenstars.middleearth.features;

import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.smithing.SmithingClient;
import net.sevenstars.middleearth.features.cooking.CookingClient;
import net.sevenstars.middleearth.features.storage.StorageClient;
import net.sevenstars.middleearth.features.inscription.InscriptionClient;
import net.sevenstars.middleearth.features.artisan.ArtisanClient;
import net.sevenstars.middleearth.features.world.WorldUpdateClient;
import net.sevenstars.middleearth.features.crystals.LuminousCrystalsClient;

import java.util.List;

public class ClientFeatures {
    public static final List<ClientFeature> ALL = List.of(
            new SmithingClient(),
            new CookingClient(),
            new StorageClient(),
            new InscriptionClient(),
            new ArtisanClient(),
            new WorldUpdateClient(),
            new LuminousCrystalsClient(),
            new net.sevenstars.middleearth.features.wildlife.WildlifeClient(),
            new net.sevenstars.middleearth.features.deepcreatures.client.DeepCreaturesClient(),
            new net.sevenstars.middleearth.features.carving.client.CarvingClient(),
            new net.sevenstars.middleearth.features.water.ice.WaterIceClient(),
            new net.sevenstars.middleearth.features.entjars.EntJarsClient(),
            new net.sevenstars.middleearth.features.drinks.DrinksClient(),
            new net.sevenstars.middleearth.features.instruments.client.InstrumentsClient(),
            new net.sevenstars.middleearth.features.boardgames.client.BoardGamesClient()
    );
}
