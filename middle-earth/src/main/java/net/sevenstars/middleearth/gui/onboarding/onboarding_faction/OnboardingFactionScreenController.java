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
    // Never null once the screen is open
    private Faction selectedFaction;
    private Faction selectedSubfaction;
    private SpawnData selectedSpawn;
    private Race selectedRace;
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
        if(factions.isEmpty()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if(mc.currentScreen != null)
            mc.currentScreen.close();
        mc.setScreen(screen);
        if(selectedFaction == null){
            screen.elements.mapWidget.zoom(10);
            screen.elements.mapWidget.isForcingTargetMovement = true;
            setDisposition(factions.keySet().iterator().next());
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

    private void updateScreenInformation() {
        updateWidgets();
        updateNpcPreview();
    }

    // The person in the preview stays, updating it picks another one
    public void updateWidgets() {
        this.screen.elements.factionName = (selectedFaction.tryGetShortName()).formatted(Formatting.BOLD).formatted(Formatting.DARK_GRAY);
        if(this.selectedSubfaction != null)
            this.screen.elements.subfactionName = (selectedSubfaction.tryGetShortName());
        else
            this.screen.elements.subfactionName = null;

        this.screen.elements.dispositionSelectionWidget.show(selectedDispositionType.getName(), factions.size() > 1);
        this.screen.elements.factionSelectionWidget.show(selectedFaction.tryGetShortName(), factions.get(selectedDispositionType).size() > 1);

        if(this.selectedSubfaction != null)
            this.screen.elements.subfactionSelectionWidget.show(selectedSubfaction.tryGetShortName(), selectedFaction.getSubFactions().size() > 1);
        else
            this.screen.elements.subfactionSelectionWidget.hide();

        Faction factionToUse = getCurrentFaction();
        screen.elements.mapWidget.setSpawns(factionToUse.getSpawnData().getSpawnList());

        if(this.selectedSpawn != null)
            this.screen.elements.spawnPointSelectionWidget.show(selectedSpawn.getFullName(), factionToUse.getSpawnAmount() > 1);
        else
            this.screen.elements.spawnPointSelectionWidget.hide();

        this.screen.elements.raceList.setText(List.of(getRaceText()));
        this.screen.elements.descriptionTextBlock.setText(factionToUse.getDescription());
        this.screen.elements.bannerComponents = factionToUse.getBannerPatternsWithColors(world);
        this.screen.elements.bannerColor = factionToUse.getBaseBannerColor();

        if(selectedRace != null)
            this.screen.elements.raceSelectionWidget.show(selectedRace.getFullName(), factionToUse.getRaces(world).size() > 1);
        else
            this.screen.elements.raceSelectionWidget.hide();
    }

    //region [Helpers]
    private Text getRaceText() {
        Faction factionToUse = getCurrentFaction();
        StringBuilder raceListStringBuilder = new StringBuilder();

        for(Race race : factionToUse.getRaces(world)){
            if(!raceListStringBuilder.isEmpty())
                raceListStringBuilder.append(", ");
             raceListStringBuilder.append(race.getFullName().getString());
        }

        return Text.of(raceListStringBuilder.toString());
    }

    private Faction getCurrentFaction() {
        return selectedSubfaction != null ? selectedSubfaction : selectedFaction;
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

    private void setFaction(int index){
        selectedFaction = factions.get(selectedDispositionType).get(index);
        setSubfaction(0);
    }

    public void updateSubfaction(int indexDifference){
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

    // Past the end means none, same for race and spawn
    private void setSubfaction(int index){
        selectedSubfaction = selectedFaction.getSubfaction(world, index);
        setRace(0);
        setSpawnPoint(0);
    }

    public void updateRace(int indexDifference){
        List<Race> raceList = getCurrentFaction().getRaces(world);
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

    private void setRace(int index){
        List<Race> races = getCurrentFaction().getRaces(world);
        selectedRace = index < races.size() ? races.get(index) : null;
    }

    private void updateNpcPreview(){
        var idList = getCurrentFaction().getAllNpcDatas().values().stream().flatMap(List::stream).toList();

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
        List<SpawnData> spawnDataList = getCurrentFaction().getSpawnData().getSpawnList();
        int currentSpawnPointIndex = (selectedSpawn == null) ? 0
                : spawnDataList.indexOf(selectedSpawn);

        currentSpawnPointIndex += indexDifference;

        if(currentSpawnPointIndex < 0)
            currentSpawnPointIndex = spawnDataList.size() - 1;
        if(currentSpawnPointIndex >= spawnDataList.size())
            currentSpawnPointIndex = 0;

        selectSpawnPoint(currentSpawnPointIndex);
    }

    public void selectSpawnPoint(int index){
        setSpawnPoint(index);
        updateScreenInformation();
    }

    private void setSpawnPoint(int index){
        Faction currentFaction = getCurrentFaction();
        if(currentFaction.getSpawnAmount() <= index) {
            selectedSpawn = null;
            return;
        }

        selectedSpawn = currentFaction.getSpawnData().getSpawnList().get(index);
        screen.elements.mapWidget.updateSelectedSpawn(index);

        moveToCurrentSpawn();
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
        updateNpcPreview();
    }

    public void randomizeAll(){
        randomize();
        updateScreenInformation();
    }

    private void randomize(){
        Random random = new Random();
        selectedDispositionType = factions.keySet().stream().toList().get(random.nextInt(factions.keySet().size()));
        setFaction(random.nextInt(factions.get(selectedDispositionType).size()));
        if(selectedFaction.getSubFactions() != null && !selectedFaction.getSubFactions().isEmpty())
            setSubfaction(random.nextInt(selectedFaction.getSubFactions().size()));

        Faction factionToUse = getCurrentFaction();
        setSpawnPoint(random.nextInt(Math.max(1, factionToUse.getSpawnAmount())));
        setRace(random.nextInt(Math.max(1, factionToUse.getRaces(world).size())));
    }

    public void confirmSelection(){
        if(selectedSpawn == null) return;

        ClientPlayNetworking.send(new PacketConfirmOnboarding(getCurrentFaction().getId(), selectedSpawn.getIdentifier(),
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
            selectedDispositionType = faction.getDisposition();
            setFaction(factions.get(selectedDispositionType).indexOf(faction));
            if(subfactionId != null){
                setSubfaction(selectedFaction.getSubFactions().indexOf(subfactionId));
            }
            updateScreenInformation();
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
