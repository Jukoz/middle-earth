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
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.gui.utils.widgets.searchbar.SearchBarResult;
import net.sevenstars.middleearth.gui.utils.widgets.searchbar.SearchBarResultType;
import net.sevenstars.middleearth.network.packets.client2server.PacketConfirmOnboarding;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.common.FactionType;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;
import net.sevenstars.middleearth.resources.datas.npc_types.NpcType;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2d;
import org.joml.Vector2i;
import org.joml.Vector3i;

import java.util.*;

public class OnboardingFactionScreenController {
    private static OnboardingFactionScreenController limboController;

    private final ClientWorld world = MinecraftClient.getInstance().world;
    OnboardingFactionScreen screen;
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

    public OnboardingFactionScreenController(float delay) {
        screen = new OnboardingFactionScreen(this);
        this.currentDelay = delay;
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
        List<Faction> joinable = FactionLookup.getAllJoinableFaction(world);
        for(DispositionType dispositionType : DispositionType.values()){
            List<Faction> found = joinable.stream()
                    .filter(faction -> faction.getDisposition() == dispositionType && faction.getFactionType() == FactionType.FACTION)
                    .sorted(Comparator.comparingInt(Faction::getFactionSelectionOrderIndex))
                    .toList();
            if(!found.isEmpty())
                factions.put(dispositionType, found);
        }
        if(factions.isEmpty())
            MiddleEarth.LOGGER.logError("There is no faction to join, the faction screen can't open.");

        this.searchBarResults = fetchAllPossibleSearchBarResults();
    }

    private void updateScreenInformation() {
        updateWidgets();
        randomizeNpc();
    }

    // The person in the preview stays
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

    // Wraps around at both ends
    private static <T> int step(List<T> options, T current, int difference){
        return Math.floorMod(options.indexOf(current) + difference, options.size());
    }

    public void updateDisposition(int indexDifference){
        List<DispositionType> dispositions = List.copyOf(factions.keySet());
        setDisposition(dispositions.get(step(dispositions, selectedDispositionType, indexDifference)));
        updateScreenInformation();
    }

    private void setDisposition(DispositionType dispositionType){
        selectedDispositionType = dispositionType;
        setFaction(0);
    }

    public void updateFaction(int indexDifference){
        setFaction(step(factions.get(selectedDispositionType), selectedFaction, indexDifference));
        updateScreenInformation();
    }

    private void setFaction(int index){
        selectedFaction = factions.get(selectedDispositionType).get(index);
        setSubfaction(0);
    }

    public void updateSubfaction(int indexDifference){
        setSubfaction(step(selectedFaction.getSubFactions(), selectedSubfaction.getId(), indexDifference));
        updateScreenInformation();
    }

    // Past the end means none, same for race and spawn
    private void setSubfaction(int index){
        selectedSubfaction = selectedFaction.getSubfaction(world, index);
        setRace(0);
        setSpawnPoint(0);
    }

    public void updateRace(int indexDifference){
        setRace(step(getCurrentFaction().getRaces(world), selectedRace, indexDifference));
        updateScreenInformation();
    }

    private void setRace(int index){
        List<Race> races = getCurrentFaction().getRaces(world);
        selectedRace = index < races.size() ? races.get(index) : null;
    }

    public void randomizeNpc(){
        var idList = getCurrentFaction().getAllNpcDatas().values().stream().flatMap(List::stream).toList();

        // filter list by race
        var npcRegistry = world.getRegistryManager().getOrThrow(DynamicRegistriesME.NPC_TYPE);

        var filteredList = new ArrayList<Identifier>();
        for(Identifier idToFilter : idList){
            if(filterNpc(npcRegistry, idToFilter))
                filteredList.add(idToFilter);
        }

        if(filteredList.isEmpty())
            return;

        Identifier id = filteredList.get((new Random()).nextInt(filteredList.size()));
        this.screen.elements.npcPreviewWidget.updateEntity(id, selectedRace, world, false);
    }

    private boolean filterNpc(Registry<NpcType> registry, Identifier elementToFilter){
        NpcType foundData = registry.get(elementToFilter);
        if(foundData == null) return false;

        if(selectedRace == null)
            return true;

        return foundData.getRace().toString().equals(selectedRace.getId().toString());
    }

    public void updateSpawnPoint(int indexDifference){
        selectSpawnPoint(step(getCurrentFaction().getSpawnData().getSpawnList(), selectedSpawn, indexDifference));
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
        SearchBarResultType type = SearchBarResultType.NORMAL;
        return new SearchBarResult(text, faction.getId(), type, button -> selectFaction(faction, null));
    }

    private SearchBarResult getSearchBarResult(Faction faction, Faction subfaction) {
        MutableText text = subfaction.tryGetShortName();
        SearchBarResultType type = SearchBarResultType.SUB;
        return new SearchBarResult(text, subfaction.getId(), type, button -> selectFaction(faction, subfaction));
    }

    public List<SearchBarResult> getAllSearchBarResults(){
        return searchBarResults;
    }

    private void selectFaction(Faction faction, @Nullable Faction subfaction){
        selectedDispositionType = faction.getDisposition();
        setFaction(factions.get(selectedDispositionType).indexOf(faction));
        if(subfaction != null)
            setSubfaction(selectedFaction.getSubFactions().indexOf(subfaction.getId()));
        updateScreenInformation();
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
        RaceStatTooltip.draw(selectedRace, player, context, textRenderer, x, y, shouldBeDetailed);
    }

    public void modifyStateDetailed(boolean b) {
        shouldBeDetailed = b;
    }

    //endregion
}
