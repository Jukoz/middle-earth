package net.sevenstars.middleearth.wheel;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A resolved wheel option for one player: what it shows, whether it can be picked, and (server side only) what it
 * runs. A node with children opens a further wheel titled {@code title}. Up to {@link #MAX_ICONS} icons are drawn
 * overlapping; a longer list shows only its first. A {@code sprite} is drawn in place of the icons.
 * The packet carries everything but the action. A {@code stay} leaf keeps the wheel open when picked: the server runs
 * it and sends the wheel again, freshly resolved, so the same pick can be made again (loading 1, 5, ... at a time).
 */
public record WheelNode(String id, List<ItemStack> icons, @Nullable Identifier sprite, Text label, Text title, boolean enabled,
                        List<WheelNode> children, @Nullable WheelCall action, boolean stay) {
    public static final int MAX_DEPTH = 4;
    public static final int MAX_OPTIONS = 8;
    public static final int MAX_NODES = 64; // whole wheel, every level counted
    public static final int MAX_ICONS = 3;
    public static final PacketCodec<RegistryByteBuf, WheelNode> PACKET_CODEC = PacketCodec.of(
        (node, buf) -> node.write(buf, 0), buf -> read(buf, 0, new int[]{MAX_NODES + 1}));

    public static WheelNode leaf(String id, ItemStack icon, Text label, boolean enabled, WheelCall action) {
        return new WheelNode(id, icons(List.of(icon)), null, label, Text.empty(), enabled, List.of(), action, false);
    }

    public static WheelNode branch(String id, ItemStack icon, Text label, Text title, boolean enabled, List<WheelNode> children) {
        return new WheelNode(id, icons(List.of(icon)), null, label, title, enabled, List.copyOf(children), null, false);
    }

    private static List<ItemStack> icons(List<ItemStack> icons) {
        List<ItemStack> shown = icons.stream().filter(stack -> !stack.isEmpty()).toList();
        return shown.size() > MAX_ICONS ? shown.subList(0, 1) : shown;
    }

    public WheelNode withSprite(@Nullable Identifier sprite) {
        return new WheelNode(id, icons, sprite, label, title, enabled, children, action, stay);
    }

    public WheelNode withStay(boolean stay) {
        return new WheelNode(id, icons, sprite, label, title, enabled, children, action, stay);
    }

    public WheelNode withIcons(List<ItemStack> icons) {
        return new WheelNode(id, icons(icons), sprite, label, title, enabled, children, action, stay);
    }

    public ItemStack icon() {
        return icons.isEmpty() ? ItemStack.EMPTY : icons.getFirst();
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
        buf.writeVarInt(icons.size());
        for (ItemStack icon : icons) {
            ItemStack.PACKET_CODEC.encode(buf, icon);
        }
        buf.writeNullable(sprite, Identifier.PACKET_CODEC);
        TextCodecs.REGISTRY_PACKET_CODEC.encode(buf, label);
        TextCodecs.REGISTRY_PACKET_CODEC.encode(buf, title);
        buf.writeBoolean(enabled);
        buf.writeBoolean(stay);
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
        int iconCount = buf.readVarInt();
        if (iconCount > MAX_ICONS) {
            throw new IllegalArgumentException("Action wheel option has too many icons");
        }
        List<ItemStack> icons = new ArrayList<>(iconCount);
        for (int i = 0; i < iconCount; i++) {
            icons.add(ItemStack.PACKET_CODEC.decode(buf));
        }
        Identifier sprite = buf.readNullable(Identifier.PACKET_CODEC);
        Text label = TextCodecs.REGISTRY_PACKET_CODEC.decode(buf);
        Text title = TextCodecs.REGISTRY_PACKET_CODEC.decode(buf);
        boolean enabled = buf.readBoolean();
        boolean stay = buf.readBoolean();
        int count = buf.readVarInt();
        if (count > MAX_OPTIONS || (count > 0 && depth >= MAX_DEPTH)) {
            throw new IllegalArgumentException("Action wheel too large");
        }
        List<WheelNode> children = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            children.add(read(buf, depth + 1, left));
        }
        return new WheelNode(id, List.copyOf(icons), sprite, label, title, enabled, children, null, stay);
    }
}
