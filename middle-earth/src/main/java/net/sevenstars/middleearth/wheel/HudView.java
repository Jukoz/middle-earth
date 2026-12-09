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
 * What a crosshair hud shows: a row of items with their counts, then an arrow and the outcome (items, or a gui sprite in
 * their place), a progress bar (0 to 1; below 0 for none) and a line of text under them. Any part may be empty.
 */
public record HudView(List<ItemStack> items, List<ItemStack> outcome, @Nullable Identifier outcomeSprite, float progress, Text text) {
    public static final int MAX_ITEMS = 9, MAX_OUTCOME = 3;
    public static final PacketCodec<RegistryByteBuf, HudView> PACKET_CODEC = PacketCodec.of(HudView::write, HudView::read);

    public HudView {
        items = List.copyOf(items.size() > MAX_ITEMS ? items.subList(0, MAX_ITEMS) : items);
        outcome = List.copyOf(outcome.size() > MAX_OUTCOME ? outcome.subList(0, MAX_OUTCOME) : outcome);
    }

    public HudView(List<ItemStack> items, List<ItemStack> outcome, @Nullable Identifier outcomeSprite, Text text) {
        this(items, outcome, outcomeSprite, -1F, text);
    }

    public boolean hasProgress() {
        return progress >= 0F;
    }

    public boolean isEmpty() {
        return items.isEmpty() && outcome.isEmpty() && outcomeSprite == null && !hasProgress() && text.getString().isEmpty();
    }

    private void write(RegistryByteBuf buf) {
        writeStacks(buf, items);
        writeStacks(buf, outcome);
        buf.writeNullable(outcomeSprite, Identifier.PACKET_CODEC);
        buf.writeFloat(progress);
        TextCodecs.REGISTRY_PACKET_CODEC.encode(buf, text);
    }

    private static HudView read(RegistryByteBuf buf) {
        List<ItemStack> items = readStacks(buf, MAX_ITEMS);
        List<ItemStack> outcome = readStacks(buf, MAX_OUTCOME);
        Identifier sprite = buf.readNullable(Identifier.PACKET_CODEC);
        float progress = Math.min(1F, buf.readFloat());
        return new HudView(items, outcome, sprite, progress, TextCodecs.REGISTRY_PACKET_CODEC.decode(buf));
    }

    private static void writeStacks(RegistryByteBuf buf, List<ItemStack> stacks) {
        buf.writeVarInt(stacks.size());
        for (ItemStack stack : stacks) {
            ItemStack.PACKET_CODEC.encode(buf, stack);
        }
    }

    private static List<ItemStack> readStacks(RegistryByteBuf buf, int max) {
        int count = buf.readVarInt();
        if (count < 0 || count > max) {
            throw new IllegalArgumentException("Crosshair hud too large");
        }
        List<ItemStack> stacks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            stacks.add(ItemStack.PACKET_CODEC.decode(buf));
        }
        return stacks;
    }
}
