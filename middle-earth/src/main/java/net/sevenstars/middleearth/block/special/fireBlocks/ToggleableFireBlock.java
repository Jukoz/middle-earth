package net.sevenstars.middleearth.block.special.fireBlocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCollisionHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import org.jetbrains.annotations.Nullable;

public class ToggleableFireBlock extends BlockWithEntity {

    public static final BooleanProperty LIT = Properties.LIT;

    private final VoxelShape shape;

    public ToggleableFireBlock(VoxelShape shape, Settings settings) {
        super(settings);
        this.shape = shape;
        this.setDefaultState(this.stateManager.getDefaultState().with(LIT, true));
    }

    @Override
    protected MapCodec<? extends ToggleableFireBlock> getCodec() {
        return createCodec(settings -> new ToggleableFireBlock(this.shape, settings));
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return this.shape;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ToggleableFireBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (!world.isClient() || !state.get(LIT)) {
            return null;
        }
        return validateTicker(type, BlockEntityRegistryME.TOGGLEABLE_FIRE, ToggleableFireBlockEntity::clientTick);
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld serverWorld && player.getAbilities().allowModifyWorld) {
            if(player.isInCreativeMode()){
                world.setBlockState(pos, state.cycle(LIT));
            } else {
                ItemStack itemStack = player.getMainHandStack();
                if (state.get(LIT) && itemStack.isIn(ItemTags.SHOVELS)) {
                    setLit(world, state, pos, false);
                    world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    spawnSmoke(serverWorld, pos);
                    world.emitGameEvent(null, GameEvent.BLOCK_CHANGE, pos);
                } else if (!state.get(LIT) && (itemStack.isOf(Items.FLINT_AND_STEEL) || itemStack.isOf(Items.TORCH))) {
                    setLit(world, state, pos, true);
                }
            }
        }
        return ActionResult.SUCCESS;
    }

    protected static void setLit(WorldAccess world, BlockState state, BlockPos pos, boolean lit) {
        world.setBlockState(pos, state.with(LIT, lit), 2 | 3);
        if(lit){
            world.playSound(null, pos, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS, 1.5F, 1.0F);
        }
    }

    public static void spawnSmoke(ServerWorld world, BlockPos pos) {
        Random random = world.getRandom();
        for (int i = 0; i < 20; ++i) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - random.nextDouble()) / 3.0;
            double y = pos.getY() + random.nextDouble() + random.nextDouble();
            double z = pos.getZ() + 0.5 + (random.nextDouble() - random.nextDouble()) / 3.0;
            // A count of 0 sends one particle, with the offset as its velocity
            world.spawnParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, x, y, z, 0, 0.0, 0.07, 0.0, 1.0);
        }
        world.spawnParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 20, 0.125, 0.0, 0.125, 0.005);
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{LIT});
    }

    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, EntityCollisionHandler handler, boolean bl) {
        super.onEntityCollision(state, world, pos, entity, handler, bl);
        if (state.get(LIT) && entity instanceof LivingEntity) {
            if (!world.isClient()) {
                ServerWorld serverWorld = (ServerWorld)world;
                if (isEntityAbove(pos, entity)) {
                    entity.damage(serverWorld, world.getDamageSources().campfire(), (float) 1);
                }
            }
        }
    }

    protected void onProjectileHit(World world, BlockState state, BlockHitResult hit, ProjectileEntity projectile) {
        BlockPos blockPos = hit.getBlockPos();
        if (!world.isClient() && projectile.isOnFire()) {
            ServerWorld serverWorld = (ServerWorld)world;
            if (projectile.canModifyAt(serverWorld, blockPos) && !(Boolean)state.get(LIT)){
                world.setBlockState(blockPos, (BlockState)state.with(Properties.LIT, true), 11);
            }
        }
    }

    public static boolean isLitFireBlock(BlockState state) {
        return state.contains(LIT) && (Boolean)state.get(LIT) && state.getBlock() instanceof ToggleableFireBlock;
    }

    private static boolean isEntityAbove(BlockPos pos, Entity entity) {
        return entity.isOnGround() && entity.getEntityPos().y > (double)((float)pos.getY() + 0.51F);
    }
}
