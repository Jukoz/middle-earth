package net.sevenstars.middleearth.gui.onboarding.onboarding_faction;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.entity.npcs.NpcEntity;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.gui.utils.widgets.searchbar.SearchBarResult;
import net.sevenstars.middleearth.gui.utils.widgets.searchbar.SearchBarResultType;
import net.sevenstars.middleearth.network.packets.client2server.PacketConfirmOnboarding;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePoolElement;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.common.FactionType;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;
import net.sevenstars.middleearth.resources.datas.npc_types.NpcType;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceStatTooltip;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.joml.Vector2d;
import org.joml.Vector2i;
import org.joml.Vector3i;

import java.util.*;

public class OnboardingFactionScreenController {
    private static OnboardingFactionScreenController limboController;

    World world;
    OnboardingFactionScreen screen;
    OnboardingFactionScreenService service;
    private float currentDelay;
    // Only in limbo, elsewhere the screen closes on confirm
    private boolean confirmSent;
    private boolean shouldBeDetailed;

    private Map<DispositionType, List<Faction>> factions;

    private DispositionType selectedDispositionType;
    private Faction selectedFaction;
    private Faction selectedSubfaction;
    private SpawnData selectedSpawn;
    private Race selectedRace;
    private NpcEntity currentNpcEntity;
    private List<SearchBarResult> searchBarResults;
    private List<AttributePoolElement> playerAttributes;

    public OnboardingFactionScreenController(World world, float delay, List<AttributePoolElement> playerAttributes) {
        screen = new OnboardingFactionScreen(this);
        this.world = world;
        this.currentDelay = delay;
        this.service = new OnboardingFactionScreenService(world);
        this.playerAttributes = playerAttributes;
        setupInitialDatas();
    }

    public void open(){
        MinecraftClient mc = MinecraftClient.getInstance();
        if(mc.currentScreen != null)
            mc.currentScreen.close();
        mc.setScreen(screen);
        if(selectedFaction == null){
            screen.elements.mapWidget.zoom(10);
            screen.elements.mapWidget.isForcingTargetMovement = true;
            setDisposition(factions.keySet().stream().findFirst().orElse(DispositionType.GOOD));
        }
        updateConfirmButton();

        updateScreenInformation();
    }

    // Limbo has nothing else in it, so they can't leave without picking
    public boolean isMandatory(){
        return DimensionRegistryME.isInLimbo(world);
    }

    // Opens once no other screen is up, and again whenever another one closes
    public void keepOpen(){
        if(limboController == null || limboController.world != world)
            limboController = this;
        else // The server refused or asked again, what they had selected stays
            limboController.confirmSent = false;
    }

    public static void keepOpenInLimbo(MinecraftClient client){
        if(limboController == null || limboController.world != client.world){
            limboController = null;
            return;
        }
        if(client.currentScreen == null)
            limboController.open();
    }

    private void setupInitialDatas() {
        factions = new EnumMap<>(DispositionType.class);
        for(DispositionType dispositionType : DispositionType.values()){
            var unfilteredFactions = service.getFactionsByDisposition(dispositionType);
            List<Faction> filteredFactions = new ArrayList<>();
            for(Faction faction : unfilteredFactions){
                if(faction.isJoinable() && faction.getFactionType() == FactionType.FACTION)
                    filteredFactions.add(faction);
            }
            if(!filteredFactions.isEmpty())
                factions.put(dispositionType, filteredFactions);
        }

        this.searchBarResults = fetchAllPossibleSearchBarResults();
    }

    public void updateScreenInformation() {
        updateWidgets();
        updateNpcPreview();
    }

    // The person in the preview stays, updating it picks another one
    public void updateWidgets() {
        if(screen.elements.searchBarWidget.searchIsToggled()){
            screen.elements.dispositionSelectionWidget.enableVisuals(false);
            screen.elements.factionSelectionWidget.enableVisuals(false);
            screen.elements.subfactionSelectionWidget.enableVisuals(false);
            screen.elements.npcRandomizerButton.active = false;
        } else {
            screen.elements.dispositionSelectionWidget.enableVisuals(true);
            screen.elements.factionSelectionWidget.enableVisuals(true);
            screen.elements.subfactionSelectionWidget.enableVisuals(true);
            screen.elements.npcRandomizerButton.active = true;
        }

        this.screen.elements.factionName = (selectedFaction.tryGetShortName()).formatted(Formatting.BOLD).formatted(Formatting.DARK_GRAY);
        if(this.selectedSubfaction != null)
            this.screen.elements.subfactionName = (selectedSubfaction.tryGetShortName());
        else
            this.screen.elements.subfactionName = null;

        if(this.selectedDispositionType != null){
            this.screen.elements.dispositionSelectionWidget.enableVisuals(true);
            this.screen.elements.dispositionSelectionWidget.enableArrows(factions.size() > 1);
            this.screen.elements.dispositionSelectionWidget.setText(selectedDispositionType.getName());
        } else {
            this.screen.elements.dispositionSelectionWidget.enableVisuals(false);
        }

        if(this.selectedFaction != null){
            this.screen.elements.factionSelectionWidget.enableVisuals(true);
            this.screen.elements.factionSelectionWidget.enableArrows(this.factions.get(selectedDispositionType).size() > 1);
            this.screen.elements.factionSelectionWidget.setText(this.selectedFaction.tryGetShortName());
        } else {
            this.screen.elements.factionSelectionWidget.enableVisuals(false);
        }

        if(this.selectedSubfaction != null){
            this.screen.elements.subfactionSelectionWidget.enableVisuals(true);
            this.screen.elements.subfactionSelectionWidget.enableArrows(this.selectedFaction.getSubFactions().size() > 1);
            this.screen.elements.subfactionSelectionWidget.setText(this.selectedSubfaction.tryGetShortName());
        } else {
            this.screen.elements.subfactionSelectionWidget.enableVisuals(false);
        }

        Faction factionToUse = getCurrentFaction();
        if(factionToUse == null){
            this.screen.elements.raceList.setText(null);
            this.screen.elements.descriptionTextBlock.setText(null);
            return;
        }

        screen.elements.mapWidget.setSpawns(factionToUse.getSpawnData().getSpawnList());

        if(this.selectedSpawn != null){
            this.screen.elements.spawnPointSelectionWidget.enableVisuals(true);
            this.screen.elements.spawnPointSelectionWidget.enableArrows(factionToUse.getSpawnAmount() > 1);
            this.screen.elements.spawnPointSelectionWidget.setText(selectedSpawn.getFullName());
        } else {
            this.screen.elements.spawnPointSelectionWidget.enableVisuals(false);
        }


        this.screen.elements.raceList.setText(List.of(getRaceText()));
        this.screen.elements.descriptionTextBlock.setText(factionToUse.getDescription());
        this.screen.elements.bannerComponents = factionToUse.getBannerPatternsWithColors(world);
        this.screen.elements.bannerColor = factionToUse.getBaseBannerColor();

        if(selectedRace != null){
            this.screen.elements.raceSelectionWidget.enableVisuals(true);
            this.screen.elements.raceSelectionWidget.enableArrows(factionToUse.getRaces(world).size() > 1);
            this.screen.elements.raceSelectionWidget.setText(selectedRace.getFullName());
        } else {
            this.screen.elements.raceSelectionWidget.enableVisuals(false);
        }
    }

    //region [Helpers]
    private Text getRaceText() {
        Faction factionToUse = getCurrentFaction();
        if(factionToUse == null) return null;
        StringBuilder raceListStringBuilder = new StringBuilder();

        for(Race race : factionToUse.getRaces(world)){
            if(!raceListStringBuilder.isEmpty())
                raceListStringBuilder.append(", ");
             raceListStringBuilder.append(race.getFullName().getString());
        }

        return Text.of(raceListStringBuilder.toString());
    }

    private Faction getCurrentFaction() {
        if(this.selectedFaction == null)
            return null;
        Faction faction = selectedFaction;
        if(selectedSubfaction != null)
            faction = selectedSubfaction;
        return faction;
    }

    public void updateDisposition(int indexDifference){
        if(factions.keySet().size() == 1) return; // Doesn't change anything

        int currentDispositionIndex = selectedDispositionType.ordinal();
        for(int i = 0; i < factions.keySet().size(); i++){
            if(factions.keySet().stream().toList().get(i) == selectedDispositionType)
                currentDispositionIndex = i;
        }
        currentDispositionIndex += indexDifference;

        if(currentDispositionIndex < 0)
            currentDispositionIndex = factions.keySet().size() - 1;
        if(currentDispositionIndex >= factions.keySet().size())
            currentDispositionIndex = 0;

        setDisposition(factions.keySet().stream().toList().get(currentDispositionIndex));
        updateScreenInformation();
    }

    private void setDisposition(DispositionType dispositionType){
        selectedDispositionType = dispositionType;
        setFaction(0);
    }

    public void updateFaction(int indexDifference){
        int factionListSize = factions.get(selectedDispositionType).size();
        if(factionListSize == 1) return; // Doesn't change anything

        int currentFactionIndex = factions.get(selectedDispositionType).indexOf(selectedFaction);

        currentFactionIndex += indexDifference;

        if(currentFactionIndex < 0)
            currentFactionIndex = factionListSize - 1;
        if(currentFactionIndex >= factionListSize)
            currentFactionIndex = 0;

        setFaction(currentFactionIndex);

        updateScreenInformation();
    }

    public void setFaction(Integer index){
        if(index == null
            || selectedDispositionType == null
            || factions.get(selectedDispositionType).size() <= index){
            selectedFaction = null;
            return;
        }

        selectedFaction = factions.get(selectedDispositionType).get(index);
        setSubfaction(0);
        setSpawnPoint(0);
        setRace(0);
    }

    public void updateSubfaction(int indexDifference){
        if(selectedFaction == null || selectedFaction.getSubFactions() == null || selectedFaction.getSubFactions().isEmpty()){
            setSubfaction(null);
            return;
        }

        int subfactionListSize =  selectedFaction.getSubFactions().size();
        if(subfactionListSize == 1){
            return; // Doesn't change anything
        }

        int currentSubfactionIndex = (selectedSubfaction == null) ? 0
            : selectedFaction.getSubFactions().indexOf(selectedSubfaction.getId());

        currentSubfactionIndex += indexDifference;

        if(currentSubfactionIndex < 0)
            currentSubfactionIndex = subfactionListSize - 1;
        if(currentSubfactionIndex >= subfactionListSize)
            currentSubfactionIndex = 0;

        setSubfaction(currentSubfactionIndex);
        updateScreenInformation();
    }

    public void setSubfaction(Integer index){
        if(index == null
            || selectedFaction == null
            || selectedFaction.getSubFactions() == null
            || selectedFaction.getSubFactions().isEmpty()
            ||  selectedFaction.getSubFactions().size() <= index){
            selectedSubfaction = null;
            return;
        }

        selectedSubfaction = selectedFaction.getSubfaction(world, index);
        setSpawnPoint(0);
        setRace(0);
        updateNpcPreview();
    }

    public void updateRace(int indexDifference){
        Faction factionToUse = getCurrentFaction();

        if(factionToUse == null || factionToUse.getRaces(world) == null || factionToUse.getRaces(world).isEmpty()){
            setRace(null);
            return;
        }

        List<Race> raceList = factionToUse.getRaces(world);
        int currentRaceIndex = (selectedRace == null) ? 0
                : raceList.indexOf(selectedRace);

        currentRaceIndex += indexDifference;

        if(currentRaceIndex < 0)
            currentRaceIndex = raceList.size() - 1;
        if(currentRaceIndex >= raceList.size())
            currentRaceIndex = 0;

        setRace(currentRaceIndex);

        updateScreenInformation();
    }

    private void setRace(Integer index){
        Faction currentFaction = getCurrentFaction();
        if(index == null
                || currentFaction == null
                || currentFaction.getRaces(world).size() <= index) {
            selectedRace = null;
            currentNpcEntity = null;
            return;
        }

        selectedRace = currentFaction.getRaces(world).get(index);
        currentNpcEntity = new NpcEntity(EntitiesME.NPC, world);
        currentNpcEntity.prepareNpcIdentifier(currentFaction.getRandomNpcDataIdentifier());
        currentNpcEntity.prepare();

        updateNpcPreview();
    }

    public void updateNpcPreview() {
        updateNpcPreview(false);
    }

    public void updateNpcPreview(boolean forced){
        Faction currentFaction = getCurrentFaction();

        if(!forced){
            if(currentNpcEntity != null && currentFaction != null && currentNpcEntity.getFactionIdentifier() == currentFaction.getId() && currentNpcEntity.getNpcType().getRace() == selectedRace.getId())
                return;
        }

        if(currentFaction == null)
            return;

        var idList = currentFaction.getAllNpcDatas().values().stream().flatMap(List::stream).toList();

        // filter list by race
        var optionalNpcRegistry = world.getRegistryManager().getOptional(DynamicRegistriesME.NPC_TYPE);
        if(optionalNpcRegistry.isEmpty())
            return;

        var npcRegistry = optionalNpcRegistry.get();

        var filteredList = new ArrayList<Identifier>();
        for(Identifier idToFilter : idList){
            if(filterNpc(npcRegistry, idToFilter))
                filteredList.add(idToFilter);
        }

        if(filteredList.isEmpty())
            return;

        Identifier id = filteredList.get((new Random()).nextInt(filteredList.size()));
        if(world instanceof ClientWorld clientWorld)
            this.screen.elements.npcPreviewWidget.updateEntity(id, selectedRace, clientWorld, false);
    }

    private boolean filterNpc(Registry<NpcType> registry, Identifier elementToFilter){
        NpcType foundData = registry.get(elementToFilter);
        if(foundData == null) return false;

        if(selectedRace == null)
            return true;

        return foundData.getRace().toString().equals(selectedRace.getId().toString());
    }

    public void updateSpawnPoint(int indexDifference){
        Faction factionToUse = getCurrentFaction();

        if(factionToUse == null || factionToUse.getSpawnData().getSpawnList().isEmpty()){
            setSpawnPoint(null);
            return;
        }

        List<SpawnData> spawnDataList = factionToUse.getSpawnData().getSpawnList();
        int currentSpawnPointIndex = (selectedSpawn == null) ? 0
                : spawnDataList.indexOf(selectedSpawn);

        currentSpawnPointIndex += indexDifference;

        if(currentSpawnPointIndex < 0)
            currentSpawnPointIndex = spawnDataList.size() - 1;
        if(currentSpawnPointIndex >= spawnDataList.size())
            currentSpawnPointIndex = 0;

        setSpawnPoint(currentSpawnPointIndex);
    }

    public void setSpawnPoint(Integer index){
        Faction currentFaction = getCurrentFaction();
        if(index == null
            || currentFaction == null
            || currentFaction.getSpawnAmount() <= index) {
            selectedSpawn = null;
            return;
        }

        selectedSpawn = currentFaction.getSpawnData().getSpawnList().get(index);
        screen.elements.mapWidget.updateSelectedSpawn(index);

        moveToCurrentSpawn();
        updateScreenInformation();
    }

    public void moveToCurrentSpawn(){
        if(selectedSpawn != null && screen.elements.mapWidget.isForcingTargetMovement){
            // Not getBlockPos, its height lookup loads map images on the client
            Vector3i position = selectedSpawn.getWorldCoordinates();
            Vector2i point = new Vector2i(position.x, position.z);
            screen.elements.mapWidget.moveTo(point, new Vector2d(3.5, 45.0));
        }
    }

    public void randomizeNpc(){
        updateNpcPreview(true);
    }

    public void randomizeAll(){
        randomize();
        updateScreenInformation();
    }

    private void randomize(){
        Random random = new Random();
        setDisposition(factions.keySet().stream().toList().get(random.nextInt(factions.keySet().size())));
        setFaction(random.nextInt(factions.get(selectedDispositionType).size()));
        if(selectedFaction.getSubFactions() != null && !selectedFaction.getSubFactions().isEmpty())
            setSubfaction(random.nextInt(selectedFaction.getSubFactions().size()));
        else
            selectedSubfaction = null;

        Faction factionToUse = getCurrentFaction();
        int spawnAmount = factionToUse.getSpawnAmount();
        setSpawnPoint(spawnAmount == 0 ? null : random.nextInt(spawnAmount));

        List<Race> races = factionToUse.getRaces(world);
        setRace((races == null || races.isEmpty()) ? 0 : random.nextInt(races.size()));
    }

    public void confirmSelection(){
        Faction faction = getCurrentFaction();
        if(faction == null || selectedSpawn == null) return;

        ClientPlayNetworking.send(new PacketConfirmOnboarding(faction.getId(), selectedSpawn.getIdentifier(),
                Optional.ofNullable(selectedRace).map(Race::getId)));
        if(isMandatory()){
            // Stays up until they are moved, or the server refuses and sends the screen again
            confirmSent = true;
            updateConfirmButton();
        } else {
            screen.close();
        }
    }

    public int getMaxSpawnAmount() {
        final int[] maxMarkerCount = {0};
        this.factions.values().forEach(factionList -> factionList.forEach(faction -> {
            SpawnDataHandler spawnDataHandler = faction.getSpawnData();
            if(spawnDataHandler != null){
                int count = spawnDataHandler.getSpawnList().size();
                if(count > maxMarkerCount[0]){
                    maxMarkerCount[0] = count;
                }
            }
        }));
        return maxMarkerCount[0];
    }

    public int getAllJoinableFactionAmount() {
        int count = 0;
        for(List<Faction> factions : this.factions.values()){
            count += factions.size();
        }
        return count;
    }

    private List<SearchBarResult> fetchAllPossibleSearchBarResults() {
        var newList = new ArrayList<SearchBarResult>();

        for(List<Faction> factions : this.factions.values()){
            for(Faction faction : factions) {
                if(faction.isJoinable()){
                    newList.add(getSearchBarResult(faction));
                    if(faction.getSubFactions() != null){
                        for(Identifier subfacId : faction.getSubFactions()){
                            try{
                                Faction subfac = FactionLookup.getFactionById(world, subfacId);
                                newList.add(getSearchBarResult(faction, subfac));
                            } catch (FactionIdentifierException ignored){
                            }
                        }
                    }
                }
            }
        }
        return newList;
    }

    private SearchBarResult getSearchBarResult(Faction faction) {
        MutableText text = faction.tryGetShortName();
        Identifier factionId = faction.getId();
        SearchBarResultType type = SearchBarResultType.NORMAL;
        return new SearchBarResult(text, factionId, type, button -> selectFactionByIdentifier(factionId, null));
    }

    private SearchBarResult getSearchBarResult(Faction faction, Faction subfaction) {
        MutableText text = subfaction.tryGetShortName();
        Identifier factionId = faction.getId();
        Identifier subfactionId = subfaction.getId();
        SearchBarResultType type = SearchBarResultType.SUB;
        return new SearchBarResult(text, subfactionId, type, button -> selectFactionByIdentifier(factionId, subfactionId));
    }

    public List<SearchBarResult> getAllSearchBarResults(){
        return searchBarResults;
    }

    public void selectFactionByIdentifier(Identifier factionId, Identifier subfactionId){
        try{
            Faction faction = FactionLookup.getFactionById(world, factionId);
            setDisposition(faction.getDisposition());
            setFaction(factions.get(selectedDispositionType).indexOf(faction));
            if(subfactionId != null){
                setSubfaction(selectedFaction.getSubFactions().indexOf(subfactionId));
            }
        } catch (FactionIdentifierException ignored){
        }
    }

    public void tick() {
        this.currentDelay = Math.max(0, this.currentDelay - 1f / 20);
        updateConfirmButton();
    }

    private void updateConfirmButton() {
        screen.elements.spawnConfirmButton.active = currentDelay == 0 && !confirmSent && selectedSpawn != null;
    }

    public float getCurrentDelay(){
        return (Math.round(this.currentDelay * 10f) /10f);
    }

    public Text getCurrentFactionFullName() {
        return selectedFaction.getFullName();
    }

    public void drawRaceTooltip(AbstractClientPlayerEntity player, DrawContext context, TextRenderer textRenderer, int x, int y) {
        if(selectedRace == null)
            return;
        RaceStatTooltip.draw(selectedRace, player, context, textRenderer, x, y, playerAttributes, shouldBeDetailed);
    }

    public void modifyStateDetailed(boolean b) {
        shouldBeDetailed = b;
    }

    //endregion
}
