package net.sevenstars.middleearth.commands;

import net.minecraft.server.network.ServerPlayerEntity;

// named when the command gave the player, otherwise it's about whoever ran it
public record CommandTarget(ServerPlayerEntity player, boolean named) {}
