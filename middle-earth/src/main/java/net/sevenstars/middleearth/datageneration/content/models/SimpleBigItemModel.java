package net.sevenstars.middleearth.datageneration.content.models;

import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.List;

public class SimpleBigItemModel {
    public static List<Item> items = new ArrayList<>() {
        {
        }
    };

    // Also in items
    public static List<Item> staffs = new ArrayList<>();

    public static List<Item> bigBows = new ArrayList<>() {
        {
        }
    };
    /**
        Generic items/not weapoons. Pipes- etc. For in GUI 2d sprite- not in GUI 3d model as json.
    */
    public static List<Item> genericItems = new ArrayList<>(){

    };
}
