package net.sevenstars.middleearth.features.npcs.settlement;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// Floating text over the beds and markers near a player holding the wand: what each bed is tagged with, or that it is untagged,
// and the selected bed's links. Labels are text display entities, so the client needs nothing; they are never kept:
// any found on load is left over from a save while they were up
public class TagLabels {
    private static final String TAG = "middle-earth.tag_label";
    private static final int RADIUS = 40;
    private static final int EVERY = 10;
    private static final float SMALL = 0.6f;

    // What one label should say. Beds get full-size labels; links and markers, often right beside the builder, small ones
    private record Wanted(Text text, boolean small) {
    }

    private record Label(Entity entity, Wanted wanted) {
    }

    // One set per world, whoever holds a wand there, so two builders side by side do not double them
    private static final Map<RegistryKey<World>, Map<BlockPos, Label>> SHOWN = new HashMap<>();
    private static final Set<UUID> LIVE = new HashSet<>();

    static void register() {
        ServerTickEvents.END_WORLD_TICK.register(TagLabels::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if(entity.getCommandTags().contains(TAG) && !LIVE.contains(entity.getUuid()))
                entity.discard();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            SHOWN.values().forEach(shown -> shown.values().forEach(label -> remove(label.entity())));
            SHOWN.clear();
        });
    }

    private static void tick(ServerWorld world) {
        if(world.getTime() % EVERY != 0)
            return;
        Map<BlockPos, Wanted> wanted = new HashMap<>();
        for(ServerPlayerEntity player : world.getPlayers())
            if(TagWand.holding(player) && player.isCreativeLevelTwoOp())
                wanted(player, world).forEach(wanted::putIfAbsent);
        Map<BlockPos, Label> shown = SHOWN.computeIfAbsent(world.getRegistryKey(), key -> new HashMap<>());
        shown.entrySet().removeIf(entry -> {
            Label label = entry.getValue();
            boolean keep = label.entity().isAlive() && label.entity().getEntityWorld() == world && label.wanted().equals(wanted.get(entry.getKey()));
            if(!keep)
                remove(label.entity());
            return !keep;
        });
        wanted.forEach((pos, label) -> {
            if(!shown.containsKey(pos))
                shown.put(pos, new Label(spawn(world, pos, label), label));
        });
    }

    private static Map<BlockPos, Wanted> wanted(ServerPlayerEntity player, ServerWorld world) {
        Map<BlockPos, Wanted> wanted = new HashMap<>();
        Optional<BlockPos> selected = TagWand.selected(player);
        for(BlockEntity blockEntity : BedTags.blockEntitiesNear(world, player.getBlockPos(), RADIUS)) {
            if(BedTags.isBedHead(blockEntity))
                wanted.put(blockEntity.getPos(), new Wanted(bed(world, blockEntity, selected.filter(blockEntity.getPos()::equals).isPresent()), false));
            else if(blockEntity instanceof MarkerBlockEntity marker)
                wanted.put(marker.getPos(), new Wanted(marker.kind().<Text>map(kind -> Text.literal("marker: " + kind.asString()).formatted(Formatting.AQUA))
                        .orElse(Text.literal("marker: no kind").formatted(Formatting.RED)), true));
        }
        // The selected bed's links, while it is near. A link on a marker says both
        selected.filter(pos -> pos.isWithinDistance(player.getBlockPos(), RADIUS)).map(world::getBlockEntity).ifPresent(bed ->
                BedTags.tag(bed).ifPresent(tag -> BedTags.links(bed, tag).forEach(link -> {
                    Wanted under = wanted.get(link);
                    MutableText text = Text.literal(under == null ? "link" : "link, ").formatted(Formatting.YELLOW);
                    wanted.put(link, new Wanted(under == null ? text : text.append(under.text()), true));
                })));
        return wanted;
    }

    private static Text bed(ServerWorld world, BlockEntity bed, boolean selected) {
        MutableText text = Text.literal(selected ? "> " : "");
        Optional<BedTag> tag = BedTags.tag(bed);
        if(tag.isEmpty())
            return text.append("untagged").formatted(Formatting.RED);
        text.append(tag.get().word());
        tag.get().job().ifPresent(job -> text.append(" / " + BedTags.pretty(job)));
        if(BedTags.needsLinks(world.getRegistryManager(), tag.get()))
            return text.append(", no links").formatted(Formatting.GOLD);
        return text.formatted(Formatting.GREEN);
    }

    // As /summon would make it. Seen through walls, so a bed behind one is still labelled
    private static Entity spawn(ServerWorld world, BlockPos pos, Wanted label) {
        NbtCompound nbt = new NbtCompound();
        nbt.put("text", TextCodecs.CODEC.encodeStart(world.getRegistryManager().getOps(NbtOps.INSTANCE), label.text()).getOrThrow());
        nbt.putString("billboard", "center");
        nbt.putBoolean("see_through", true);
        if(label.small()) {
            NbtCompound transformation = new NbtCompound();
            transformation.put("translation", floats(0, 0, 0));
            transformation.put("left_rotation", floats(0, 0, 0, 1));
            transformation.put("scale", floats(SMALL, SMALL, SMALL));
            transformation.put("right_rotation", floats(0, 0, 0, 1));
            nbt.put("transformation", transformation);
        }
        Entity entity = EntityType.loadEntityWithPassengers(EntityType.TEXT_DISPLAY, nbt, world, SpawnReason.COMMAND, loaded -> {
            loaded.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0);
            return loaded;
        });
        entity.addCommandTag(TAG);
        LIVE.add(entity.getUuid());
        world.spawnEntity(entity);
        return entity;
    }

    private static NbtList floats(float... values) {
        NbtList list = new NbtList();
        for(float value : values)
            list.add(NbtFloat.of(value));
        return list;
    }

    private static void remove(Entity entity) {
        LIVE.remove(entity.getUuid());
        entity.discard();
    }
}
