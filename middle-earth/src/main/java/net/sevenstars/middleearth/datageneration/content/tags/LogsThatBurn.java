package net.sevenstars.middleearth.datageneration.content.tags;

import net.minecraft.block.Block;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;

import java.util.ArrayList;
import java.util.List;

public class LogsThatBurn {
    public static List<Block> logsThatBurn = new ArrayList<>() {
        {
            add(NatureBlockRegistryME.PINE_BRANCHES);
        }
    };
}
