package net.sevenstars.middleearth.features.remedies;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A stone mortar and pestle. Herbs go in one at a time, up to three; an empty hand works the pestle, and after a few
 * strokes they come out as a herb paste that remembers them, or as the Gondorian Healing Salve if athelas was
 * among them. Sneaking with an empty hand takes the herbs back out.
 */
public class MortarBlock extends BlockWithEntity {
    public static final MapCodec<MortarBlock> CODEC = createCodec(MortarBlock::new);
    public static final int MAX_HERBS = 3;
    public static final IntProperty HERBS = IntProperty.of("herbs", 0, MAX_HERBS);
    private static final int STROKES = 4;
    private static final VoxelShape SHAPE = Block.createCuboidShape(4, 0, 4, 12, 6, 12);

    public MortarBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(HERBS, 0));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HERBS);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new MortarBlockEntity(pos, state);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        // the herb count lives in the block state so the client decides the same way the server does
        if (RemedyHerbs.of(stack.getItem()) == null) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        if (state.get(HERBS) >= MAX_HERBS) return ActionResult.FAIL;
        if (world.isClient()) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof MortarBlockEntity mortar)) return ActionResult.FAIL;
        mortar.add(stack);
        stack.decrementUnlessCreative(1, player);
        world.setBlockState(pos, state.with(HERBS, mortar.herbs().size()));
        world.playSound(null, pos, SoundEvents.BLOCK_AZALEA_LEAVES_PLACE, SoundCategory.BLOCKS, 0.8F, 1.2F);
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (state.get(HERBS) == 0 || !player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        if (world.isClient()) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof MortarBlockEntity mortar) || mortar.herbs().isEmpty()) return ActionResult.PASS;
        if (player.isSneaking()) {
            mortar.takeAll().forEach(herb -> player.getInventory().offerOrDrop(herb));
            world.setBlockState(pos, state.with(HERBS, 0));
            return ActionResult.SUCCESS;
        }
        world.playSound(null, pos, SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.BLOCKS, 0.4F, 1.6F);
        if (world instanceof ServerWorld server) server.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, mortar.herbs().get(0)),
            pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 4, 0.1, 0.05, 0.1, 0.02);
        if (mortar.stroke() < STROKES) return ActionResult.SUCCESS;
        player.getInventory().offerOrDrop(grind(mortar.takeAll()));
        world.setBlockState(pos, state.with(HERBS, 0));
        return ActionResult.SUCCESS;
    }

    private static ItemStack grind(List<ItemStack> herbs) {
        boolean athelas = herbs.stream().anyMatch(h -> RemedyHerbs.isAthelas(h.getItem()));
        ItemStack out = new ItemStack(athelas ? Remedies.SALVE : Remedies.HERB_PASTE);
        // sorted, so the same herbs ground in any order stack together
        List<Identifier> ids = herbs.stream().map(h -> Registries.ITEM.getId(h.getItem())).sorted().toList();
        out.set(Remedies.HERBS, ids);
        return out;
    }
}
