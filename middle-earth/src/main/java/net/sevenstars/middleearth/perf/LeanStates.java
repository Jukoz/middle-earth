package net.sevenstars.middleearth.perf;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import net.minecraft.state.State;
import net.minecraft.state.property.Property;

import java.util.Map;

/**
 * One shared lookup table per block (or fluid) in place of a neighbour table in every state.
 *
 * Vanilla gives each state a map from property to an array of neighbour states, so "this state with X = Y" is a
 * map lookup. Here the block's states sit in one array in mixed-radix order (each property is a digit), so the same
 * answer is states[index + (newValue - oldValue) * stride]. A block whose states do not form the full grid keeps the
 * vanilla table.
 */
public final class LeanStates {
    private final Property<?>[] properties;
    private final int[] strides;
    private final State<?, ?>[] states;
    private final Object[] keys; // shared key array for every state's property map

    // the last block's table: createWithMap is called for all states of one block in a row, with the same map
    private static Map<?, ?> lastSource;
    private static LeanStates lastTable;

    private LeanStates(Property<?>[] properties, int[] strides, State<?, ?>[] states) {
        this.properties = properties;
        this.strides = strides;
        this.states = states;
        this.keys = properties.clone();
    }

    public static synchronized LeanStates forBlock(Map<Map<Property<?>, Comparable<?>>, ? extends State<?, ?>> all, Map<Property<?>, Comparable<?>> sample) {
        if (all == lastSource) return lastTable;
        lastSource = all;
        lastTable = build(all, sample);
        return lastTable;
    }

    private static LeanStates build(Map<Map<Property<?>, Comparable<?>>, ? extends State<?, ?>> all, Map<Property<?>, Comparable<?>> sample) {
        if (sample.isEmpty()) return null;
        Property<?>[] properties = sample.keySet().toArray(new Property<?>[0]);
        int[] strides = new int[properties.length];
        long size = 1;
        for (int i = properties.length - 1; i >= 0; i--) {
            strides[i] = (int) size;
            size *= properties[i].getValues().size();
            if (size > Integer.MAX_VALUE) return null;
        }
        if (size != all.size()) return null;
        State<?, ?>[] states = new State<?, ?>[(int) size];
        LeanStates table = new LeanStates(properties, strides, states);
        for (State<?, ?> state : all.values()) {
            int index = table.indexOf(state.getEntries());
            if (index < 0 || states[index] != null) return null;
            states[index] = state;
        }
        return table;
    }

    public int indexOf(Map<Property<?>, Comparable<?>> values) {
        if (values.size() != properties.length) return -1;
        int index = 0;
        for (int i = 0; i < properties.length; i++) {
            Comparable<?> value = values.get(properties[i]);
            int ordinal = value == null ? -1 : ordinal(properties[i], value);
            if (ordinal < 0) return -1;
            index += ordinal * strides[i];
        }
        return index;
    }

    public boolean holds(int index, Object state) {
        return index >= 0 && index < states.length && states[index] == state;
    }

    // the state at index with one property changed; the property must belong to the block
    public Object with(int index, Property<?> property, int from, int to) {
        for (int i = 0; i < properties.length; i++) {
            if (properties[i] == property) return states[index + (to - from) * strides[i]];
        }
        return null;
    }

    // the same map, but with the key array shared across the block's states; null if the key order differs.
    // A full array map copies both arrays before adding a key, so the shared keys are never written.
    public Reference2ObjectArrayMap<Property<?>, Comparable<?>> shareKeys(Reference2ObjectArrayMap<Property<?>, Comparable<?>> map) {
        if (map.size() != keys.length) return null;
        Object[] values = new Object[keys.length];
        int i = 0;
        for (Map.Entry<Property<?>, Comparable<?>> entry : map.reference2ObjectEntrySet()) {
            if (entry.getKey() != keys[i]) return null;
            values[i++] = entry.getValue();
        }
        return new Reference2ObjectArrayMap<>(keys, values, keys.length);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int ordinal(Property property, Comparable value) {
        return property.ordinal(value);
    }
}
