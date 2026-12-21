package net.sevenstars.middleearth.mixin.perf;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import net.minecraft.state.State;
import net.minecraft.state.property.Property;
import net.sevenstars.middleearth.perf.LeanStates;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

// states look up their neighbours in one shared table per block (LeanStates) instead of each keeping a map of arrays
@Mixin(State.class)
public abstract class StateMixin<O, S> {
    @Shadow @Final protected O owner;
    @Shadow @Final @Mutable private Reference2ObjectArrayMap<Property<?>, Comparable<?>> propertyMap;
    @Shadow private Map<Property<?>, S[]> withMap;
    @Unique private LeanStates middleearth$lean;
    @Unique private int middleearth$index;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "createWithMap", at = @At("HEAD"), cancellable = true)
    private void middleearth$leanTable(Map<Map<Property<?>, Comparable<?>>, S> states, CallbackInfo ci) {
        if (withMap != null || middleearth$lean != null) return; // vanilla reports the repeat
        LeanStates lean = LeanStates.forBlock((Map) states, propertyMap);
        if (lean == null) return;
        int index = lean.indexOf(propertyMap);
        if (!lean.holds(index, this)) return;
        Reference2ObjectArrayMap<Property<?>, Comparable<?>> shared = lean.shareKeys(propertyMap);
        if (shared != null) propertyMap = shared;
        middleearth$lean = lean;
        middleearth$index = index;
        ci.cancel();
    }

    /**
     * @author Middle-earth
     * @reason neighbour states come from the block's shared table when it has one; vanilla's map otherwise
     */
    @Overwrite
    @SuppressWarnings("unchecked")
    private <T extends Comparable<T>, V extends T> S with(Property<T> property, V value, Comparable<?> current) {
        if (value.equals(current)) return (S) this;
        int to = property.ordinal(value);
        if (to < 0) throw new IllegalArgumentException("Cannot set property " + property + " to " + value + " on " + this.owner + ", it is not an allowed value");
        if (middleearth$lean != null) return (S) middleearth$lean.with(middleearth$index, property, LeanStates.ordinal(property, current), to);
        return this.withMap.get(property)[to];
    }
}
