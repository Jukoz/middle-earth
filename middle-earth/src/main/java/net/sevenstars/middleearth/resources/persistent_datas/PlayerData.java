package net.sevenstars.middleearth.resources.persistent_datas;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public class PlayerData {
    private static final String FACTION_KEY = "faction";
    private static final String SPAWN_KEY = "spawn";
    private static final String RACE_KEY = "race";
    private static final String ORIGIN_POS_KEY = "origin_pos";
    private static final String DELVERS_FEAR_COUNT_KEY = "delversFearCountInSeconds";

    private Identifier faction;
    private Identifier spawn;
    private Identifier race;
    private BlockPos posOrigin;

    private int delversFearCountInSeconds = 0;

    public NbtCompound createNbt() {
        NbtCompound nbtCompound = new NbtCompound();
        if(faction != null)
            nbtCompound.putString(FACTION_KEY, faction.toString());
        if(spawn != null)
            nbtCompound.putString(SPAWN_KEY, spawn.toString());
        if(race != null)
            nbtCompound.putString(RACE_KEY, race.toString());
        if(posOrigin != null)
            nbtCompound.putIntArray(ORIGIN_POS_KEY, new int[]{posOrigin.getX(), posOrigin.getY(), posOrigin.getZ()});

        nbtCompound.putInt(DELVERS_FEAR_COUNT_KEY, delversFearCountInSeconds);

        return nbtCompound;
    }
    public PlayerData() {}

    public PlayerData(NbtCompound nbtCompound) {
        if(nbtCompound.getString(FACTION_KEY).isPresent())
            faction = Identifier.of(nbtCompound.getString(FACTION_KEY).get());
        if(nbtCompound.getString(SPAWN_KEY).isPresent())
            spawn = Identifier.of(nbtCompound.getString(SPAWN_KEY).get());
        if(nbtCompound.getString(RACE_KEY).isPresent())
            race = Identifier.of(nbtCompound.getString(RACE_KEY).get());
        if(nbtCompound.getIntArray(ORIGIN_POS_KEY).isPresent()){
            var intArray = nbtCompound.getIntArray(ORIGIN_POS_KEY).get();
            posOrigin = new BlockPos(intArray[0], intArray[1], intArray[2]);
        }

        if(nbtCompound.getInt(DELVERS_FEAR_COUNT_KEY).isPresent())
            delversFearCountInSeconds = nbtCompound.getInt(DELVERS_FEAR_COUNT_KEY).get();
        else
            delversFearCountInSeconds = 0;
    }
    public boolean assignNewFactionInformation(Identifier factionId, Identifier spawnId){
        this.faction = factionId;
        this.spawn = spawnId;
        return true;
    }

    public boolean assignNewRace(Identifier raceId){
        this.race = raceId;
        return true;
    }

    public boolean assignNewOrigin(BlockPos newBlockPos){
        this.posOrigin = newBlockPos;
        return true;
    }
    public Identifier getFaction(){
        return this.faction;
    }
    public Identifier getRace(){
        return this.race;
    }
    public Identifier getSpawn(){
        return this.spawn;
    }

    public BlockPos getOriginPos(){
        return this.posOrigin;
    }


    public int getDelversFearCountInSeconds(){
        return this.delversFearCountInSeconds;
    }
    public void addToDelversFearCountInSeconds(){
         this.delversFearCountInSeconds += 1;
    }
    public void resetDelversFearCount() {
        this.delversFearCountInSeconds = 0;
    }
}
