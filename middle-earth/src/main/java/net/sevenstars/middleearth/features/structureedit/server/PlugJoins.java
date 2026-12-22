package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.JigsawBlock;
import net.minecraft.block.entity.JigsawBlockEntity;
import net.minecraft.block.enums.Orientation;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePools;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.EditTarget;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// The jigsaw blocks that join one section or piece to another
public class PlugJoins {
    // The asker's piece asks for the answerer's. Two plugs tie as they are, however far apart,
    // two plain blocks side by side become plugs that revert on generation
    public static void join(ServerWorld world, ServerPlayerEntity player, BlockPos asker, BlockPos answerer) throws CommandSyntaxException {
        EditTarget asking = EditTargets.at(world, player, asker);
        EditTarget answering = EditTargets.at(world, player, answerer);
        if(asking == null || answering == null)
            throw refuse("no_section");
        boolean plugs = world.getBlockState(asker).isOf(Blocks.JIGSAW) && world.getBlockState(answerer).isOf(Blocks.JIGSAW);
        if(!plugs) {
            if(asker.getManhattanDistance(answerer) != 1 || asking.template().equals(answering.template()))
                throw refuse("apart");
            if(holdsData(world, asker) || holdsData(world, answerer))
                throw refuse("holds_data");
            Direction side = Direction.fromVector(answerer.subtract(asker), null);
            if(facesAway(world, asker, side) || facesAway(world, answerer, side.getOpposite()))
                throw refuse("faces_away");
            plug(world, asker, side);
            plug(world, answerer, side.getOpposite());
        }
        if(!(world.getBlockEntity(asker) instanceof JigsawBlockEntity from) || !(world.getBlockEntity(answerer) instanceof JigsawBlockEntity to))
            throw refuse("no_section");

        // Both plugs: another piece the asker may get there, so it takes the asker's target name
        boolean another = plugs && !from.getPool().equals(StructurePools.EMPTY) && !from.getTarget().equals(JigsawBlockEntity.DEFAULT_NAME) && to.getName().equals(JigsawBlockEntity.DEFAULT_NAME);
        if(another)
            to.setName(from.getTarget());
        if(to.getName().equals(JigsawBlockEntity.DEFAULT_NAME))
            to.setName(freeName(world, answering, answerer));
        if(!to.getName().equals(from.getTarget()) || from.getPool().equals(StructurePools.EMPTY)) {
            StructurePool offered = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL).get(from.getPool());
            if(offered == null || !StructureAssembly.offers(offered, answering.template()))
                from.setPool(RegistryKey.of(RegistryKeys.TEMPLATE_POOL, answering.template()));
            from.setTarget(to.getName());
        }
        for(JigsawBlockEntity changed : List.of(from, to)) {
            changed.markDirty();
            world.updateListeners(changed.getPos(), changed.getCachedState(), changed.getCachedState(), Block.NOTIFY_ALL);
        }
        StructureEditing.log("%s at %s now asks for %s at %s: pool %s, target %s%s".formatted(asking.template(), asker.toShortString(), answering.template(), answerer.toShortString(),
                from.getPool().getValue(), to.getName(), plugs ? "" : ", both plugs new"));
        StructureEditing.tell(player, StructureEditing.text(another ? "section_join.another" : "section_join.made", asking.template().getPath(), answering.template().getPath()));
    }

    public static void unplug(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        if(!(world.getBlockEntity(pos) instanceof JigsawBlockEntity plug))
            return;
        Direction facing = world.getBlockState(pos).get(JigsawBlock.ORIENTATION).getFacing();
        BlockPos beside = pos.offset(facing);
        boolean pair = world.getBlockEntity(beside) instanceof JigsawBlockEntity other && world.getBlockState(beside).get(JigsawBlock.ORIENTATION).getFacing() == facing.getOpposite()
                && (asksFor(plug, other) || asksFor(other, plug));
        restore(world, pos);
        if(pair)
            restore(world, beside);
        StructureEditing.log("the plug at %s turned back into its block%s".formatted(pos.toShortString(), pair ? ", and the one it met at " + beside.toShortString() : ""));
        StructureEditing.tell(player, StructureEditing.text("section_join.undone"));
    }

    // Stands for the block it replaces. Leaves a plug that is there already as it is
    public static void plug(ServerWorld world, BlockPos pos, Direction facing) {
        BlockState before = world.getBlockState(pos);
        if(before.isOf(Blocks.JIGSAW))
            return;
        // Plugs meeting up and down share a top direction, so the pieces join as built
        Direction top = facing.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
        world.setBlockState(pos, Blocks.JIGSAW.getDefaultState().with(JigsawBlock.ORIENTATION, Orientation.byDirections(facing, top)), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        if(!(world.getBlockEntity(pos) instanceof JigsawBlockEntity jigsaw))
            return;
        // A structure void here leaves the cell open when the game generates the piece
        jigsaw.setFinalState(BlockArgumentParser.stringifyBlockState(before));
        jigsaw.setJoint(facing.getAxis().isVertical() ? JigsawBlockEntity.Joint.ALIGNED : JigsawBlockEntity.Joint.ROLLABLE);
        jigsaw.markDirty();
    }

    // Mid-side at floor height, named after the section for another piece's plug to target
    public static BlockPos entrance(ServerWorld world, BuildSections.Section section, Direction out) {
        BlockBox box = section.box();
        int x = out.getOffsetX() < 0 ? box.getMinX() : out.getOffsetX() > 0 ? box.getMaxX() : box.getMinX() + box.getBlockCountX() / 2;
        int z = out.getOffsetZ() < 0 ? box.getMinZ() : out.getOffsetZ() > 0 ? box.getMaxZ() : box.getMinZ() + box.getBlockCountZ() / 2;
        BlockPos pos = new BlockPos(x, box.getMinY(), z);
        plug(world, pos, out);
        if(world.getBlockEntity(pos) instanceof JigsawBlockEntity jigsaw) {
            jigsaw.setName(section.template());
            jigsaw.markDirty();
            world.updateListeners(pos, jigsaw.getCachedState(), jigsaw.getCachedState(), Block.NOTIFY_ALL);
        }
        return pos;
    }

    private static CommandSyntaxException refuse(String why) {
        return StructureEditing.refuse(StructureEditing.text("section_join." + why));
    }

    private static boolean asksFor(JigsawBlockEntity asker, JigsawBlockEntity answerer) {
        return !asker.getTarget().equals(JigsawBlockEntity.DEFAULT_NAME) && asker.getTarget().equals(answerer.getName());
    }

    private static void restore(ServerWorld world, BlockPos pos) {
        if(!(world.getBlockEntity(pos) instanceof JigsawBlockEntity plug))
            return;
        BlockState state = Blocks.AIR.getDefaultState();
        try {
            state = BlockArgumentParser.block(world.getRegistryManager().getOrThrow(RegistryKeys.BLOCK), plug.getFinalState(), true).blockState();
        } catch (CommandSyntaxException e) {
            StructureEditing.log("the plug at %s stands for %s, which is no block: air is set".formatted(pos.toShortString(), plug.getFinalState()));
        }
        world.removeBlockEntity(pos);
        world.setBlockState(pos, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    private static boolean holdsData(ServerWorld world, BlockPos pos) {
        return !world.getBlockState(pos).isOf(Blocks.JIGSAW) && world.getBlockEntity(pos) != null;
    }

    private static boolean facesAway(ServerWorld world, BlockPos pos, Direction side) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(Blocks.JIGSAW) && state.get(JigsawBlock.ORIENTATION).getFacing() != side;
    }

    private static Identifier freeName(ServerWorld world, EditTarget target, BlockPos but) {
        Set<Identifier> taken = new HashSet<>();
        for(ChunkPos chunk : target.box().streamChunkPos().toList()) {
            for(JigsawBlockEntity jigsaw : BuildSections.blockEntities(world, chunk, JigsawBlockEntity.class)) {
                if(target.box().contains(jigsaw.getPos()) && !jigsaw.getPos().equals(but))
                    taken.add(jigsaw.getName());
            }
        }
        Identifier name = target.template();
        for(int number = 2; taken.contains(name); number++)
            name = target.template().withSuffixedPath("_" + number);
        return name;
    }
}
