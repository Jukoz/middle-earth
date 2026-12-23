package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.sevenstars.middleearth.features.structureedit.BuildSections.Section;

import java.util.List;

// A piece's blocks as the template file stores them, and the world as they are placed in it
class TemplateSnapshot {
    private static final String LOOT_TABLE_SEED = "LootTableSeed";
    // Nothing spills, settles or reacts
    static final int AS_IS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE_AND_SKIP_CALLBACKS_AND_DROPS;

    static BlockBox boxOf(Vec3i size, BlockPos origin, BlockRotation rotation) {
        return BlockBox.create(origin, origin.add(new BlockPos(size.add(-1, -1, -1)).rotate(rotation)));
    }

    static BlockPos originOf(BlockBox box, BlockRotation rotation) {
        Vec3i size = sizeOf(box, rotation);
        return StructureTemplate.applyTransformedOffset(Boxes.cornerOf(box), BlockMirror.NONE, rotation, size.getX(), size.getZ());
    }

    // Before it is turned
    static Vec3i sizeOf(BlockBox box, BlockRotation rotation) {
        Vec3i size = Boxes.sizeOf(box);
        return rotation == BlockRotation.CLOCKWISE_90 || rotation == BlockRotation.COUNTERCLOCKWISE_90 ? new Vec3i(size.getZ(), size.getY(), size.getX()) : size;
    }

    static BlockPos turnedBack(BlockPos pos, BlockRotation rotation) {
        return pos.rotate(back(rotation));
    }

    static BlockRotation back(BlockRotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> BlockRotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> BlockRotation.CLOCKWISE_90;
            default -> rotation;
        };
    }

    static void fill(ServerWorld world, BlockBox box, BlockState state) {
        BlockPos.stream(box).filter(world::isInBuildLimit).forEach(pos -> world.setBlockState(pos, state, AS_IS));
    }

    static void place(ServerWorld world, Identifier id, BlockPos origin, BlockRotation rotation) {
        StructureTemplate template = world.getStructureTemplateManager().getTemplate(id).orElseThrow();
        // Open space is filled with structure void, left out again when saving
        fill(world, boxOf(template.getSize(), origin, rotation), Blocks.STRUCTURE_VOID.getDefaultState());
        // Placed as saved. Left to settle, a door at a piece's edge would fall and fences reach for missing neighbours
        StructurePlacementData placement = new StructurePlacementData().setRotation(rotation).setIgnoreEntities(true).setUpdateNeighbors(true)
                .setLiquidSettings(StructureLiquidSettings.IGNORE_WATERLOGGING);
        template.place(world, origin, origin, placement, world.getRandom(), AS_IS);
    }

    // Chests get a new seed every time a template is placed
    static NbtCompound withoutSeeds(NbtCompound template) {
        NbtList blocks = template.getListOrEmpty(StructureTemplate.BLOCKS_KEY);
        for(int i = 0; i < blocks.size(); i++)
            blocks.getCompoundOrEmpty(i).getCompound(StructureTemplate.BLOCKS_NBT_KEY).ifPresent(data -> data.remove(LOOT_TABLE_SEED));
        return template;
    }

    // Size, palette and blocks as the template stores them, without its entities
    static NbtCompound read(ServerWorld world, BlockBox box, BlockRotation rotation) {
        StructureTemplate taken = new StructureTemplate();
        taken.saveFromWorld(world, Boxes.cornerOf(box), Boxes.sizeOf(box), false, List.of(Blocks.STRUCTURE_VOID));
        NbtCompound template = taken.writeNbt(new NbtCompound());
        boolean cut = clearSections(template);
        if(cut || rotation != BlockRotation.NONE) {
            Registry<Block> blocks = world.getRegistryManager().getOrThrow(RegistryKeys.BLOCK);
            turnBack(blocks, template, box, rotation);
            // Reading sorts the blocks and palette the way the game does
            taken.readNbt(blocks, template);
            template = taken.writeNbt(new NbtCompound());
        }
        return blocksOf(template);
    }

    private static NbtCompound blocksOf(NbtCompound template) {
        NbtCompound blocks = new NbtCompound();
        for(String key : List.of(StructureTemplate.SIZE_KEY, StructureTemplate.PALETTE_KEY, StructureTemplate.BLOCKS_KEY))
            blocks.put(key, template.getListOrEmpty(key));
        return withoutSeeds(blocks);
    }

    // Whether the section's template holds what stands there now, leaving out what BuildSectionEditing.save does
    static boolean isSaved(ServerWorld world, Section section) {
        StructureTemplate saved = world.getStructureTemplateManager().getTemplate(section.template()).orElse(null);
        if(saved == null)
            return false;
        StructureTemplate taken = new StructureTemplate();
        taken.saveFromWorld(world, Boxes.cornerOf(section.box()), Boxes.sizeOf(section.box()), false, List.of(Blocks.STRUCTURE_VOID, Blocks.STRUCTURE_BLOCK));
        // Copied, as the template's own block data is in what it writes
        return blocksOf(taken.writeNbt(new NbtCompound())).equals(blocksOf(saved.writeNbt(new NbtCompound()).copy()));
    }

    // A section cut out of the piece has its structure block in an empty or open cell of it
    private static boolean clearSections(NbtCompound template) {
        NbtList palette = template.getListOrEmpty(StructureTemplate.PALETTE_KEY);
        NbtList blocks = template.getListOrEmpty(StructureTemplate.BLOCKS_KEY);
        int air = palette.size();
        boolean found = false;
        // From the back, as open cells are taken out
        for(int i = blocks.size() - 1; i >= 0; i--) {
            NbtCompound block = blocks.getCompoundOrEmpty(i);
            NbtCompound data = block.getCompoundOrEmpty(StructureTemplate.BLOCKS_NBT_KEY);
            // Other modes are markers that belong to the template
            if(!data.getString("id", "").equals("minecraft:structure_block") || !data.getString("mode", "").equals("SAVE"))
                continue;
            found = true;
            if(data.getString("metadata", "").equals(BuildSectionEditing.OPEN_CELL)) {
                blocks.remove(i);
                continue;
            }
            block.remove(StructureTemplate.BLOCKS_NBT_KEY);
            block.putInt(StructureTemplate.BLOCKS_STATE_KEY, air);
        }
        if(found)
            palette.add(NbtHelper.fromBlockState(Blocks.AIR.getDefaultState()));
        return found;
    }

    private static void turnBack(Registry<Block> known, NbtCompound template, BlockBox box, BlockRotation rotation) {
        NbtList palette = template.getListOrEmpty(StructureTemplate.PALETTE_KEY);
        for(int i = 0; i < palette.size(); i++)
            palette.set(i, NbtHelper.fromBlockState(NbtHelper.toBlockState(known, palette.getCompoundOrEmpty(i)).rotate(back(rotation))));
        BlockPos fromOrigin = Boxes.cornerOf(box).subtract(originOf(box, rotation));
        for(NbtElement element : template.getListOrEmpty(StructureTemplate.BLOCKS_KEY)) {
            NbtCompound block = (NbtCompound) element;
            block.put(StructureTemplate.BLOCKS_POS_KEY, listOf(turnedBack(fromOrigin.add(vectorOf(block.getListOrEmpty(StructureTemplate.BLOCKS_POS_KEY))), rotation)));
        }
        template.put(StructureTemplate.SIZE_KEY, listOf(sizeOf(box, rotation)));
    }

    // Entities keep their place among the blocks when the template's first corner moved. The ones left outside go
    static void moveEntities(NbtCompound template, Vec3i by, Vec3i size) {
        NbtList kept = new NbtList();
        for(NbtElement element : template.getListOrEmpty(StructureTemplate.ENTITIES_KEY)) {
            NbtCompound entity = (NbtCompound) element;
            Vec3i block = vectorOf(entity.getListOrEmpty(StructureTemplate.ENTITIES_BLOCK_POS_KEY)).add(by);
            if(!BlockBox.create(Vec3i.ZERO, size.add(-1, -1, -1)).contains(block))
                continue;
            NbtList pos = entity.getListOrEmpty(StructureTemplate.ENTITIES_POS_KEY);
            for(Direction.Axis axis : Direction.Axis.VALUES)
                pos.set(axis.ordinal(), NbtDouble.of(pos.getDouble(axis.ordinal(), 0) + by.getComponentAlongAxis(axis)));
            entity.put(StructureTemplate.ENTITIES_BLOCK_POS_KEY, listOf(block));
            kept.add(entity);
        }
        template.put(StructureTemplate.ENTITIES_KEY, kept);
    }

    static Vec3i sizeIn(NbtCompound template) {
        return vectorOf(template.getListOrEmpty(StructureTemplate.SIZE_KEY));
    }

    private static Vec3i vectorOf(NbtList list) {
        return new Vec3i(list.getInt(0, 0), list.getInt(1, 0), list.getInt(2, 0));
    }

    private static NbtList listOf(Vec3i vector) {
        NbtList list = new NbtList();
        for(Direction.Axis axis : Direction.Axis.VALUES)
            list.add(NbtInt.of(vector.getComponentAlongAxis(axis)));
        return list;
    }
}
