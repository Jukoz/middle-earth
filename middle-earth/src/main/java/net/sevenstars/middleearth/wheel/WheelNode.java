package net.sevenstars.middleearth.wheel;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A resolved wheel option for one player: what it shows, whether it can be picked, and (server side only) what it
 * runs. A node with children opens a further wheel titled {@code title}. The packet carries everything but the action.
 */
public record WheelNode(String id, ItemStack icon, Text label, Text title, boolean enabled, List<WheelNode> children,
                        @Nullable WheelCall action) {
    public static final int MAX_DEPTH = 4;
    public static final int MAX_OPTIONS = 8;
    public static final int MAX_NODES = 64; // whole wheel, every level counted
    public static final PacketCodec<RegistryByteBuf, WheelNode> PACKET_CODEC = PacketCodec.of(
        (node, buf) -> node.write(buf, 0), buf -> read(buf, 0, new int[]{MAX_NODES + 1}));

    public static WheelNode leaf(String id, ItemStack icon, Text label, boolean enabled, WheelCall action) {
        return new WheelNode(id, icon, label, Text.empty(), enabled, List.of(), action);
    }

    public static WheelNode branch(String id, ItemStack icon, Text label, Text title, boolean enabled, List<WheelNode> children) {
        return new WheelNode(id, icon, label, title, enabled, List.copyOf(children), null);
    }

    public int size() {
        int size = 1;
        for (WheelNode child : children) {
            size += child.size();
        }
        return size;
    }

    public boolean isBranch() {
        return !children.isEmpty();
    }

    public @Nullable WheelNode child(String id) {
        for (WheelNode child : children) {
            if (child.id.equals(id)) {
                return child;
            }
        }
        return null;
    }

    private void write(RegistryByteBuf buf, int depth) {
        buf.writeString(id);
        ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, icon);
        TextCodecs.REGISTRY_PACKET_CODEC.encode(buf, label);
        TextCodecs.REGISTRY_PACKET_CODEC.encode(buf, title);
        buf.writeBoolean(enabled);
        List<WheelNode> sent = depth >= MAX_DEPTH ? List.of() : children;
        buf.writeVarInt(Math.min(sent.size(), MAX_OPTIONS));
        for (int i = 0; i < Math.min(sent.size(), MAX_OPTIONS); i++) {
            sent.get(i).write(buf, depth + 1);
        }
    }

    private static WheelNode read(RegistryByteBuf buf, int depth, int[] left) {
        if (--left[0] < 0) {
            throw new IllegalArgumentException("Action wheel too large");
        }
        String id = buf.readString();
        ItemStack icon = ItemStack.OPTIONAL_PACKET_CODEC.decode(buf);
        Text label = TextCodecs.REGISTRY_PACKET_CODEC.decode(buf);
        Text title = TextCodecs.REGISTRY_PACKET_CODEC.decode(buf);
        boolean enabled = buf.readBoolean();
        int count = buf.readVarInt();
        if (count > MAX_OPTIONS || (count > 0 && depth >= MAX_DEPTH)) {
            throw new IllegalArgumentException("Action wheel too large");
        }
        List<WheelNode> children = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            children.add(read(buf, depth + 1, left));
        }
        return new WheelNode(id, icon, label, title, enabled, children, null);
    }
}
