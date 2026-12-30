package net.sevenstars.middleearth.resources.datas.factions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.entity.BannerPattern;
import net.minecraft.component.type.BannerPatternsComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryElementCodec;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.common.FactionType;
import net.sevenstars.middleearth.resources.datas.factions.data.BannerData;
import net.sevenstars.middleearth.resources.datas.factions.data.InitialDiplomacy;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;

import java.util.*;


public class Faction {
    private static HashMap<DispositionType, List<Integer>> FactionSelectionOrderIndexPerDisposition;

    public static final Codec<Faction> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(Faction::getIdValue),
            Codec.INT.fieldOf("faction_selection_order_index").forGetter(Faction::getFactionSelectionOrderIndex),
            Codec.BOOL.fieldOf("joinable").forGetter(Faction::getJoinable),
            Codec.STRING.fieldOf("disposition").forGetter(Faction::getDispositionString),
            Codec.STRING.fieldOf("faction_type").forGetter(Faction::getFactionTypeString),
            Identifier.CODEC.optionalFieldOf("parent_faction").forGetter(Faction::getParentFactionIdentifier),
            Codec.list(Identifier.CODEC).optionalFieldOf("subfaction").forGetter(Faction::getSubfactionIds),
            NbtCompound.CODEC.optionalFieldOf("banner").forGetter(Faction::getBannerNbt),
            NbtCompound.CODEC.optionalFieldOf("spawns").forGetter(Faction::getSpawnDataNbt),
            Codec.list(Codec.STRING, 0, 5).optionalFieldOf("command_join").forGetter(Faction::getJoinCommands),
            Codec.list(Codec.STRING, 0, 5).optionalFieldOf("command_leave").forGetter(Faction::getLeaveCommands),
            Codec.list(InitialDiplomacy.CODEC).fieldOf("initial_diplomacy").forGetter(Faction::getInitialDiplomaciesNbtList),
            TagKey.codec(RegistryKeys.ENTITY_TYPE).optionalFieldOf("friendly_creatures").forGetter(faction -> faction.friendlyCreatures)
    ).apply(instance, Faction::new));

    public static final PacketCodec<ByteBuf, Faction> PACKET_CODEC = PacketCodecs.codec(CODEC);
    public static final Codec<RegistryEntry<Faction>> ENTRY_CODEC = RegistryElementCodec.of(DynamicRegistriesME.FACTION, CODEC);
    public static final PacketCodec<RegistryByteBuf, RegistryEntry<Faction>> ENTRY_PACKET_CODEC = PacketCodecs.registryEntry(DynamicRegistriesME.FACTION, PACKET_CODEC);

    private final Identifier id;
    private final Integer factionSelectionOrderIndex;
    private final String translatableKey;
    private final boolean joinable;
    private final DispositionType dispositionType;
    private final FactionType factionType;
    private final Identifier parentFactionId;
    private final BannerData bannerData;
    private final SpawnDataHandler spawnDataHandler;
    private final List<InitialDiplomacy> initialDiplomacies;
    private final Optional<TagKey<EntityType<?>>> friendlyCreatures;

    private List<Identifier> subFactions = null;
    private List<String> joinCommands;
    private List<String> leaveCommands;
    private List<Text> descriptions = null;

    public Faction(String id, Integer factionSelectionOrderIndex, Boolean joinable, String disposition, String factionType,
                   Optional<Identifier> parentFaction, Optional<List<Identifier>> newSubFactions,
                   Optional<NbtCompound> bannerDataNbt, Optional<NbtCompound> spawnsNbt, Optional<List<String>> joinCommands, Optional<List<String>> leaveCommands, List<InitialDiplomacy> initialDiplomaciesNbt,
                   Optional<TagKey<EntityType<?>>> friendlyCreatures) {
        this.id = MiddleEarth.ofId(id);
        this.friendlyCreatures = friendlyCreatures;

        this.factionSelectionOrderIndex = factionSelectionOrderIndex; // TODO : Validation, rework this part in the future

        this.translatableKey = "faction.".concat(this.id.toTranslationKey());
        this.joinable = joinable;
        this.dispositionType = DispositionType.valueOf(disposition.toUpperCase(Locale.ROOT));

        this.factionType = FactionType.valueOf(factionType.toUpperCase(Locale.ROOT));
        this.parentFactionId = parentFaction.orElse(null);

        this.initialDiplomacies = initialDiplomaciesNbt;

        if(newSubFactions.isPresent()){
            this.subFactions = new ArrayList<>();
            this.subFactions.addAll(newSubFactions.get());
        }

        this.bannerData = (bannerDataNbt.isEmpty()) ? null : new BannerData(bannerDataNbt);
        this.spawnDataHandler = new SpawnDataHandler(spawnsNbt);

        this.joinCommands = new ArrayList<>();
        joinCommands.ifPresent(nbtCompound -> this.joinCommands.addAll(nbtCompound));
        this.leaveCommands = new ArrayList<>();
        leaveCommands.ifPresent(nbtCompound -> this.leaveCommands.addAll(nbtCompound));

        this.descriptions = null;

        verifyData();
    }

    public Faction(RegistryKey<Faction> faction, Boolean joinable, DispositionType dispositionType, FactionType factionType, Identifier parentFactionId,
                   List<Identifier> subFactions, BannerData bannerData, SpawnDataHandler spawnDataHandler,
                   List<String> joinCommand, List<String> leaveCommand,
                   Optional<TagKey<EntityType<?>>> friendlyCreatures)
    {
        this.id = faction.getValue();

        if(FactionSelectionOrderIndexPerDisposition == null)
            FactionSelectionOrderIndexPerDisposition = new HashMap<>();
        if(FactionSelectionOrderIndexPerDisposition.containsKey(dispositionType)){
            this.factionSelectionOrderIndex = FactionSelectionOrderIndexPerDisposition.get(dispositionType).size();
            List<Integer> orderList = new ArrayList<>(FactionSelectionOrderIndexPerDisposition.get(dispositionType));
            orderList.add(this.factionSelectionOrderIndex);
            FactionSelectionOrderIndexPerDisposition.put(dispositionType, orderList);
        }
        else {
            int initialIndex = 0;
            this.factionSelectionOrderIndex = initialIndex;
            FactionSelectionOrderIndexPerDisposition.put(dispositionType, List.of(initialIndex));
        }
        this.initialDiplomacies = FactionRegistry.diplomacyOf(faction);
        this.friendlyCreatures = friendlyCreatures;

        this.translatableKey = "faction.".concat(this.id.toTranslationKey());
        this.joinable = joinable;
        this.dispositionType = dispositionType;
        this.factionType = factionType;
        this.parentFactionId = parentFactionId;
        this.subFactions = subFactions;
        this.bannerData = bannerData;;
        this.spawnDataHandler = spawnDataHandler;
        this.joinCommands = joinCommand;
        this.leaveCommands = leaveCommand;
        this.descriptions = null;

        verifyData();
    }

    private void verifyData(){
        if(this.id.toString().contains("dorwinion")){
            throw new RuntimeException("There is no dorwinion in Middle-earth");
        }
        if(this.id.toString().toLowerCase(Locale.ROOT).contains("dorw")){
            throw new RuntimeException("Do not even try... We are watching you");
        }

        // Need these data for a functional faction
        if((this.factionType == FactionType.SUBFACTION) || (this.factionType == FactionType.FACTION) && (subFactions == null || subFactions.isEmpty())){
            if(this.bannerData == null){
                //throw new RuntimeException("PlayerFactionPayload [%s] is missing their banner data, make sure they have one.".formatted(id));
            }
        }
    }

    private String getIdValue() {
        return this.id.toString();
    }

    public Integer getFactionSelectionOrderIndex() {
        return this.factionSelectionOrderIndex;
    }

    private Boolean getJoinable() {
        return joinable;
    }

    private Optional<Identifier> getParentFactionIdentifier() {
        if(this.parentFactionId == null)
            return Optional.empty();
        return Optional.of(this.parentFactionId);
    }

    public Faction getParentFaction(World world){
        if(world == null || factionType != FactionType.SUBFACTION || parentFactionId == null)
            return null;
        try{
            return FactionLookup.getFactionById(world, parentFactionId);
        } catch (FactionIdentifierException e){
            return null;
        }
    }

    public Faction getParentFaction(RegistryWrapper.WrapperLookup lookup){
        if(factionType != FactionType.SUBFACTION || parentFactionId == null)
            return null;
        try{
            Faction test = lookup.getOrThrow(DynamicRegistriesME.FACTION).getOrThrow(RegistryKey.of(DynamicRegistriesME.FACTION, this.parentFactionId)).value();
            return test;
        } catch (Exception e){
            return null;
        }
    }

    private Optional<List<Identifier>> getSubfactionIds() {
        if(this.subFactions == null)
            return Optional.empty();
        return Optional.of(subFactions);
    }
    private Optional<NbtCompound> getBannerNbt() {
        if(this.bannerData == null)
            return Optional.empty();
        return this.bannerData.getNbt();
    }
    private Optional<NbtCompound> getSpawnDataNbt() {
        if(this.spawnDataHandler == null)
            return Optional.empty();

        return this.spawnDataHandler.serializeNbt();
    }

    private List<InitialDiplomacy> getInitialDiplomaciesNbtList() {
        return initialDiplomacies;
    }

    public Optional<List<String>> getJoinCommands() {
        if(this.joinCommands == null)
            return Optional.empty();
        return Optional.of(this.joinCommands);
    }

    public Optional<List<String>> getLeaveCommands() {
        if(this.leaveCommands == null)
            return Optional.empty();
        return Optional.of(this.leaveCommands);
    }

    @Override
    public String toString() {
        return id.toString();
    }

    public DyeColor getBaseBannerColor(){
        if(bannerData == null) return BannerData.DEFAULT_DYE;
        return bannerData.getBaseDye();
    }

    public List<BannerData.BannerPatternWithColor> getBannerPatternsWithColors(World world) {
        if(bannerData == null) return null;
        return bannerData.getBannerPatternsWithColors(world);
    }

    public ItemStack getBannerItem(RegistryWrapper.WrapperLookup wrapper){
        if(bannerData == null) return ItemStack.EMPTY;
        return bannerData.getBannerItem(wrapper, Text.translatable("block.%s.faction_banner".formatted(MiddleEarth.MOD_ID), getFullName()).formatted(Formatting.GOLD));
    }

    public List<Identifier> getSubFactions(){
        return subFactions;
    }

    public Faction getSubfaction(World world, int index){
        if(world == null || this.subFactions == null || index >= this.subFactions.size())
            return null;
        return getSubfactionById(world, subFactions.get(index));
    }

    public DispositionType getDisposition(){
        return dispositionType;
    }
    public String getDispositionString(){
        return dispositionType.name();
    }
    public String getFactionTypeString(){
        return factionType.name();
    }

    public FactionType getFactionType(){
        return factionType;
    }

    public SpawnDataHandler getSpawnData() {
        return spawnDataHandler; }

    public Identifier getId() {
        return id;
    }

    public String getName() {
        return id.getPath();
    }

    public MutableText getFullName() {
        return MutableText.of(new TranslatableTextContent(translatableKey, "", TranslatableTextContent.EMPTY_ARGUMENTS));
    }

    public MutableText tryGetShortName() {
        String target = translatableKey.concat(".fallback");
        String fallback = Text.translatable(translatableKey).getString();
        return MutableText.of(new TranslatableTextContent(target, fallback, TranslatableTextContent.EMPTY_ARGUMENTS));
    }

    public Faction getSubfactionById(World world, Identifier id) {
        if(subFactions == null)
            return null;
        return world.getRegistryManager().getOrThrow(DynamicRegistriesME.FACTION).get(id);
    }

    public boolean isJoinable() {
        return joinable;
    }

    public List<Text> getDescription() {
        descriptions = new ArrayList<>();
        boolean hasDescription = true;

        String base = MiddleEarth.stringAggregate('.', "description", MiddleEarth.MOD_ID, id.getPath(), "description_%s");

        while(hasDescription){
            String langPath = base.formatted(descriptions.size());
            Text text = Text.translatable(langPath);
            if(!Objects.equals(text.getString(), langPath)){
                descriptions.add(text);
            } else {
                hasDescription = false;
            }
        }

        return descriptions;
    }

    public int getSpawnAmount(){
        if(spawnDataHandler == null)
            return 0;
        return spawnDataHandler.getSpawnList().size();
    }

    public BannerPatternsComponent getBannerPatternComponents(RegistryEntryLookup<BannerPattern> bannerPatternLookup) {
        if(bannerData == null)
            return null;
        return bannerData.getBannerPatternComponents(bannerPatternLookup);
    }

    public boolean isFriendlyTo(EntityType<?> type) {
        return friendlyCreatures.map(type::isIn).orElse(false);
    }

    public AffinityLevel affinityToward(Identifier faction) {
        if(getId().equals(faction))
            return AffinityLevel.ALLY;
        return initialDiplomacies.stream().filter(diplomacy -> diplomacy.faction().getValue().equals(faction)).findFirst().map(InitialDiplomacy::affinity).orElse(AffinityLevel.NEUTRAL);
    }
}
