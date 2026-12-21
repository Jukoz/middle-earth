package net.sevenstars.middleearth.datageneration.content.models;

import net.minecraft.block.Block;

import java.util.ArrayList;
import java.util.List;

public class BranchModel {
    public record Branch(Block log, Block branch) {}
    public static List<Branch> blocks = new ArrayList<>();
}
