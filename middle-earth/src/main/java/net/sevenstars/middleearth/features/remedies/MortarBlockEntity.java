package net.sevenstars.middleearth.features.remedies;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** The herbs in the bowl, one of each item dropped in, and how many strokes of the pestle they have had. */
public class MortarBlockEntity extends BlockEntity {
    private final List<ItemStack> herbs = new ArrayList<>();
    private int strokes;

    public MortarBlockEntity(BlockPos pos, BlockState state) {
        super(Remedies.MORTAR_ENTITY, pos, state);
    }

    List<ItemStack> herbs() {
        return herbs;
    }

    int stroke() {
        strokes++;
        markDirty();
        return strokes;
    }

    void add(ItemStack herb) {
        herbs.add(herb.copyWithCount(1));
        markDirty();
    }

    List<ItemStack> takeAll() {
        List<ItemStack> out = new ArrayList<>(herbs);
        herbs.clear();
        strokes = 0;
        markDirty();
        return out;
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) for (ItemStack herb : herbs) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, herb);
        herbs.clear();
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.put("herbs", ItemStack.CODEC.listOf(), herbs);
        view.putInt("strokes", strokes);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        herbs.clear();
        view.read("herbs", ItemStack.CODEC.listOf()).ifPresent(herbs::addAll);
        strokes = view.getInt("strokes", 0);
    }
}
