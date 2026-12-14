package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcItems;
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// The tagging wand. Click a bed to select it, and click it again to edit it in a dialog (TagWandDialogs). An untagged bed takes the stamp,
// the last tag picked, on the first click. With a bed selected, click any other block to link it or unlink it. Sneak-click a bed to clear it,
// sneak-click the air to drop the selection and the stamp
public class TagWand {
    private static final int STATUS_EVERY = 20;
    // A click's message stays this long before the status line takes the action bar back
    private static final int MESSAGE_TICKS = 60;

    static final SimpleCommandExceptionType NO_SELECTION = new SimpleCommandExceptionType(Text.translatable(key("select_first")));

    // What an untagged bed gets on a click. A watch is per bed, so it is never stamped
    record Stamp(RegistryKey<Place> place, String nest, Optional<RegistryKey<NpcJob>> job) {
        static Stamp of(BedTag tag) {
            return new Stamp(tag.place(), tag.word(), tag.job());
        }

        String summary() {
            return BedTags.summary(new BedTag(place, nest, job, Optional.empty(), List.of(), Optional.empty()));
        }
    }

    // Per player and not saved. Placing is a place picked for the selected bed whose nest is still to be picked
    static class Session {
        RegistryKey<World> world;
        BlockPos bed;
        Optional<Stamp> stamp = Optional.empty();
        Optional<RegistryKey<Place>> placing = Optional.empty();
        long quietUntil;
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    public static void register() {
        UseBlockCallback.EVENT.register(TagWand::use);
        UseItemCallback.EVENT.register(TagWand::useInAir);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SESSIONS.remove(handler.getPlayer().getUuid()));
        ServerTickEvents.END_SERVER_TICK.register(TagWand::status);
        TagLabels.register();
    }

    public static boolean holding(PlayerEntity player) {
        return player.getMainHandStack().isOf(NpcItems.TAG_WAND) || player.getOffHandStack().isOf(NpcItems.TAG_WAND);
    }

    static Session session(PlayerEntity player) {
        return SESSIONS.computeIfAbsent(player.getUuid(), uuid -> new Session());
    }

    // The selected bed, when it is in this world
    static Optional<BlockPos> selected(ServerPlayerEntity player) {
        Session session = SESSIONS.get(player.getUuid());
        return session == null || session.bed == null || !session.world.equals(player.getEntityWorld().getRegistryKey()) ? Optional.empty() : Optional.of(session.bed);
    }

    static String key(String name) {
        return BedTags.key("wand." + name);
    }

    static void say(ServerPlayerEntity player, Text text) {
        player.sendMessage(text, true);
        session(player).quietUntil = player.getEntityWorld().getTime() + MESSAGE_TICKS;
    }

    // Success on both sides, so the client sends the click and nothing else happens: no sleeping, no door or chest opening
    private static ActionResult use(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if(hand != Hand.MAIN_HAND || !player.getStackInHand(hand).isOf(NpcItems.TAG_WAND))
            return ActionResult.PASS;
        if(!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer))
            return ActionResult.SUCCESS;
        if(!player.isCreativeLevelTwoOp()) {
            say(serverPlayer, Text.translatable(key("not_allowed")).formatted(Formatting.RED));
            return ActionResult.SUCCESS;
        }
        try {
            BlockPos pos = hit.getBlockPos();
            if(world.getBlockState(pos).getBlock() instanceof BedBlock)
                clickBed(serverPlayer, serverWorld, pos);
            else
                clickLink(serverPlayer, serverWorld, pos);
        } catch(CommandSyntaxException e) {
            say(serverPlayer, Text.literal(e.getMessage()).formatted(Formatting.RED));
        }
        return ActionResult.SUCCESS;
    }

    private static ActionResult useInAir(PlayerEntity player, World world, Hand hand) {
        if(hand != Hand.MAIN_HAND || !player.getStackInHand(hand).isOf(NpcItems.TAG_WAND))
            return ActionResult.PASS;
        if(player instanceof ServerPlayerEntity serverPlayer && player.isCreativeLevelTwoOp() && player.isSneaking()) {
            SESSIONS.remove(player.getUuid());
            say(serverPlayer, Text.translatable(key("reset")));
        }
        return ActionResult.SUCCESS;
    }

    private static void clickBed(ServerPlayerEntity player, ServerWorld world, BlockPos pos) throws CommandSyntaxException {
        BlockEntity bed = BedTags.bedAt(world, pos);
        Session session = session(player);
        boolean wasSelected = selected(player).filter(bed.getPos()::equals).isPresent();
        session.world = world.getRegistryKey();
        session.bed = bed.getPos();
        session.placing = Optional.empty();
        String at = bed.getPos().toShortString();
        if(player.isSneaking()) {
            BedTags.clear(bed);
            say(player, Text.translatable(key("cleared"), at));
            return;
        }
        Optional<BedTag> tag = BedTags.tag(bed);
        if(tag.isEmpty() && session.stamp.isPresent()) {
            Stamp stamp = session.stamp.get();
            BedTags.place(world, bed, stamp.place(), stamp.nest());
            BedTag stamped = BedTags.edit(bed, old -> old.withJob(stamp.job()));
            say(player, Text.translatable(key("stamped"), at, BedTags.summary(stamped)).formatted(Formatting.GREEN));
        } else if(tag.isPresent() && !wasSelected) {
            // A tagged bed becomes the stamp, so the next beds can be given the same
            session.stamp = Optional.of(Stamp.of(tag.get()));
            say(player, Text.translatable(key("selected"), at, BedTags.summary(tag.get())));
        } else
            TagWandDialogs.open(player, world);
    }

    private static void clickLink(ServerPlayerEntity player, ServerWorld world, BlockPos target) throws CommandSyntaxException {
        Optional<BlockPos> selected = selected(player);
        if(selected.isEmpty()) {
            say(player, Text.translatable(key("select_first")));
            return;
        }
        BlockEntity bed = BedTags.bedAt(world, selected.get());
        BedTag tag = BedTags.tag(bed).orElse(null);
        if(tag == null) {
            say(player, Text.translatable(key("link_untagged"), selected.get().toShortString()).formatted(Formatting.RED));
            return;
        }
        boolean added = BedTags.toggleLink(bed, target);
        Text block = world.getBlockState(target).getBlock().getName();
        // A job with stations, none of which this block looks like: likely a misclick, said but allowed
        List<StationKind> stations = BedTags.stations(world.getRegistryManager(), tag);
        if(added && !stations.isEmpty() && !BedTags.looksLike(stations, world.getBlockState(target).getBlock()))
            say(player, Text.translatable(key("odd_link"), block, BedTags.pretty(tag.job().get()),
                    String.join(", ", stations.stream().map(StationKind::asString).toList())).formatted(Formatting.GOLD));
        else
            say(player, Text.translatable(key(added ? "linked" : "unlinked"), block, target.toShortString(), selected.get().toShortString())
                    .formatted(added ? Formatting.GREEN : Formatting.YELLOW));
    }

    // What the wand is set to, on the action bar while it is held and nothing else was said
    private static void status(MinecraftServer server) {
        if(server.getTicks() % STATUS_EVERY != 0)
            return;
        for(ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if(!holding(player) || !player.isCreativeLevelTwoOp())
                continue;
            Session session = session(player);
            if(player.getEntityWorld().getTime() < session.quietUntil)
                continue;
            Optional<BlockPos> selected = selected(player);
            Optional<BedTag> tag = selected.map(pos -> player.getEntityWorld().getBlockEntity(pos)).flatMap(BedTags::tag);
            MutableText line = Text.empty();
            line.append(selected.isEmpty() ? Text.translatable(key("status_no_bed"))
                    : Text.translatable(key("status_bed"), selected.get().toShortString(), tag.<Text>map(value -> Text.literal(BedTags.summary(value))).orElse(Text.translatable(key("untagged_short")))));
            line.append("   ");
            line.append(session.stamp.<Text>map(stamp -> Text.translatable(key("status_stamp"), stamp.summary())).orElse(Text.translatable(key("status_no_stamp"))));
            player.sendMessage(line.formatted(Formatting.GRAY), true);
        }
    }
}
