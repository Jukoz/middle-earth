package net.sevenstars.middleearth.mixin.perf.settings;

import net.minecraft.client.gui.hud.debug.DebugHudEntries;
import net.minecraft.client.gui.hud.debug.DebugHudEntry;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DebugHudEntries.class)
public interface DebugHudEntriesInvoker {
    @Invoker("register")
    static Identifier middleearth$register(Identifier id, DebugHudEntry entry) {
        throw new AssertionError();
    }
}
