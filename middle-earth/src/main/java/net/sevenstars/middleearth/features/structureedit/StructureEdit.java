package net.sevenstars.middleearth.features.structureedit;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroups;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import net.sevenstars.middleearth.features.structureedit.server.StructureEditSession;

// Tools for building structures: the /structedit command and the builder's tool. Both need a gamemaster
public class StructureEdit implements Feature {
    @Override
    public void register() {
        Feature.load(StructureEditItems.class);
        BuilderSync.register();
        StructureEditSession.register();
        BuildersToolItem.register();
        // Operators only, like the command blocks
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(entries -> {
            if(entries.shouldShowOpRestrictedItems())
                entries.add(StructureEditItems.BUILDERS_TOOL);
        });
        CommandRegistrationCallback.EVENT.register(CommandStructureEdit::register);
    }
}
