package net.sevenstars.middleearth.features.wildlife.saddlebags;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsage;

/**
 * The bag item. Its contents ride along in the container component, so it may not sit inside other storage,
 * and like a shulker box it spills them when the dropped item is burnt or blown up.
 */
public class SaddlebagsItem extends Item {
    public SaddlebagsItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean canBeNested() {
        return false;
    }

    @Override
    public void onItemEntityDestroyed(ItemEntity entity) {
        ContainerComponent contents = entity.getStack().set(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT);
        if (contents != null) ItemUsage.spawnItemContents(entity, contents.iterateNonEmptyCopy());
    }
}
