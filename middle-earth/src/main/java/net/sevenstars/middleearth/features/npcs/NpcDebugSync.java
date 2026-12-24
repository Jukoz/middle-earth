package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.settlement.BedTag;
import net.sevenstars.middleearth.features.npcs.settlement.BedTags;
import net.sevenstars.middleearth.features.npcs.settlement.Fields;
import net.sevenstars.middleearth.features.npcs.settlement.TagWand;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// Sends nearby npcs, beds and markers to each player holding the tagging wand, for NpcDebugLines to draw
public class NpcDebugSync {
    private static final int EVERY = 5;
    private static final int RANGE = 48;
    private static final int GOOD = 0xFF55FF55;
    private static final int WARNING = 0xFFFFAA00;
    private static final int BAD = 0xFFFF5555;
    private static final int MARKER = 0xFF55FFFF;

    public record Npc(int entity, List<BlockPos> path, Optional<Integer> target, Optional<BlockPos> home, Optional<BlockPos> station,
                      Optional<BlockPos> bed, String label) {
        static final PacketCodec<RegistryByteBuf, Npc> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, Npc::entity,
                BlockPos.PACKET_CODEC.collect(PacketCodecs.toList()), Npc::path,
                PacketCodecs.optional(PacketCodecs.VAR_INT), Npc::target,
                PacketCodecs.optional(BlockPos.PACKET_CODEC), Npc::home,
                PacketCodecs.optional(BlockPos.PACKET_CODEC), Npc::station,
                PacketCodecs.optional(BlockPos.PACKET_CODEC), Npc::bed,
                PacketCodecs.STRING, Npc::label,
                Npc::new);
    }

    // A bed or a marker. Links are grouped by field, nearest first; markers have none. The colour is 0xAARRGGBB.
    public record Spot(BlockPos pos, String label, int color, List<List<BlockPos>> links) {
        static final PacketCodec<RegistryByteBuf, Spot> CODEC = PacketCodec.tuple(
                BlockPos.PACKET_CODEC, Spot::pos,
                PacketCodecs.STRING, Spot::label,
                PacketCodecs.INTEGER, Spot::color,
                BlockPos.PACKET_CODEC.<RegistryByteBuf>cast().collect(PacketCodecs.toList()).collect(PacketCodecs.toList()), Spot::links,
                Spot::new);
    }

    public record Payload(List<Npc> npcs, List<Spot> spots) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(MiddleEarth.id("npc_debug"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.tuple(
                Npc.CODEC.collect(PacketCodecs.toList()), Payload::npcs,
                Spot.CODEC.collect(PacketCodecs.toList()), Payload::spots,
                Payload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(NpcDebugSync::tick);
    }

    private static void tick(MinecraftServer server) {
        if(server.getTicks() % EVERY != 0)
            return;
        for(ServerPlayerEntity player : server.getPlayerManager().getPlayerList())
            if(TagWand.wielding(player) && ServerPlayNetworking.canSend(player, Payload.ID))
                ServerPlayNetworking.send(player, payload(player));
    }

    public static Payload payload(ServerPlayerEntity player) {
        ServerWorld world = player.getEntityWorld();
        List<Npc> npcs = world.getEntitiesByClass(NpcEntity.class, new Box(player.getBlockPos()).expand(RANGE), NpcEntity::isAlive).stream().map(NpcDebugSync::npc).toList();
        Optional<BlockPos> selected = TagWand.selected(player);
        List<Spot> spots = new ArrayList<>();
        for(BlockEntity blockEntity : BedTags.blockEntitiesNear(world, player.getBlockPos(), RANGE))
            if(BedTags.isBedHead(blockEntity))
                spots.add(bed(world, blockEntity, selected.filter(blockEntity.getPos()::equals).isPresent()));
        markers(world, player.getBlockPos(), spots);
        return new Payload(npcs, spots);
    }

    // Only the sections whose palette holds a marker are scanned
    private static void markers(ServerWorld world, BlockPos center, List<Spot> spots) {
        for(int cx = (center.getX() - RANGE) >> 4; cx <= (center.getX() + RANGE) >> 4; cx++)
            for(int cz = (center.getZ() - RANGE) >> 4; cz <= (center.getZ() + RANGE) >> 4; cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                if(chunk == null)
                    continue;
                ChunkSection[] sections = chunk.getSectionArray();
                for(int i = 0; i < sections.length; i++) {
                    if(!sections[i].hasAny(state -> state.isOf(NpcBlocks.STRUCTURE_MARKER)))
                        continue;
                    BlockPos.Mutable pos = new BlockPos.Mutable();
                    for(int y = 0; y < 16; y++)
                        for(int z = 0; z < 16; z++)
                            for(int x = 0; x < 16; x++)
                                if(sections[i].getBlockState(x, y, z).isOf(NpcBlocks.STRUCTURE_MARKER)) {
                                    pos.set((cx << 4) + x, (chunk.sectionIndexToCoord(i) << 4) + y, (cz << 4) + z);
                                    if(pos.isWithinDistance(center, RANGE))
                                        spots.add(new Spot(pos.toImmutable(), "off limits", MARKER, List.of()));
                                }
                }
            }
    }

    private static Spot bed(ServerWorld world, BlockEntity bed, boolean selected) {
        String prefix = selected ? "> " : "";
        Optional<BedTag> tagged = BedTags.tag(bed);
        if(tagged.isEmpty())
            return new Spot(bed.getPos(), prefix + "untagged", BAD, List.of());
        BedTag tag = tagged.get();
        String label = prefix + tag.nest().asString() + tag.job().map(job -> " / " + BedTags.pretty(job)).orElse("");
        List<List<BlockPos>> links = Fields.group(world, bed.getPos(), BedTags.links(bed, tag));
        Optional<String> unusable = BedTags.unusable(world.getRegistryManager(), tag);
        if(unusable.isPresent())
            return new Spot(bed.getPos(), label + ", " + unusable.get(), BAD, links);
        boolean idle = BedTags.needsLinks(world.getRegistryManager(), tag);
        return new Spot(bed.getPos(), idle ? label + ", no links" : label, idle ? WARNING : GOOD, links);
    }

    private static Npc npc(NpcEntity npc) {
        List<BlockPos> path = new ArrayList<>();
        Path current = npc.getNavigation().getCurrentPath();
        if(current != null && !current.isFinished())
            for(int i = current.getCurrentNodeIndex(); i < current.getLength(); i++)
                path.add(current.getNodePos(i));
        return new Npc(npc.getId(), path, Optional.ofNullable(npc.getTarget()).map(LivingEntity::getId),
                npc.hasPositionTarget() ? Optional.of(npc.getPositionTarget()) : Optional.empty(), NpcSchedule.link(npc), npc.household().bed(), label(npc));
    }

    private static String label(NpcEntity npc) {
        String who = npc.identity().npcClass().getKey().map(key -> key.getValue().getPath()).orElse("npc");
        String job = npc.identity().job().flatMap(entry -> entry.getKey()).map(key -> " [" + key.getValue().getPath() + "]").orElse("");
        String activity = npc.isSleeping() ? "sleeping" : Objects.toString(NpcSchedule.activity(npc), "no schedule");
        List<String> goals = npc.goalSelector.getGoals().stream().filter(PrioritizedGoal::isRunning).map(goal -> goal.getGoal().getClass())
                .map(type -> type.isAnonymousClass() ? type.getSuperclass().getSimpleName() : type.getSimpleName()).toList();
        return who + job + ": " + activity + (goals.isEmpty() ? "" : " " + goals);
    }
}
