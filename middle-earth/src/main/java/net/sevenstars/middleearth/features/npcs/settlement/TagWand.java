package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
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
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcItems;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;
import java.util.Optional;
import java.util.Set;

// The tagging wand. Click a bed to select it, again to edit it in a dialog (TagWandDialogs). An untagged bed takes the stamp, the last tag picked,
// on the first click. With a bed selected, click any other block to link or unlink it, or a field whole.
// Sneak-click a field for one block of it, a bed to clear it, the air to drop the selection and stamp
public class TagWand {
    private static final int STATUS_EVERY = 20;
    // Server ticks, as world time stands still in /structedit. A click's message stays this long
    private static final int MESSAGE_TICKS = 60;

    private static final SimpleCommandExceptionType NO_SELECTION = new SimpleCommandExceptionType(Text.translatable(key("select_first")));
    private static final SimpleCommandExceptionType SELECTION_FAR = new SimpleCommandExceptionType(Text.translatable(key("selection_far")));

    // Per player and not saved. The stamp is what an untagged bed gets on a click: the last tag picked, without what is per bed
    static class Session {
        Optional<GlobalPos> bed = Optional.empty();
        Optional<BedTag> stamp = Optional.empty();
        int quietUntil;
    }

    private static final AttachmentType<Session> SESSION = AttachmentRegistry.create(MiddleEarth.id("tag_wand_session"), builder -> builder.initializer(Session::new));

    public static void register() {
        UseBlockCallback.EVENT.register(TagWand::use);
        UseItemCallback.EVENT.register(TagWand::useInAir);
        ServerTickEvents.END_SERVER_TICK.register(TagWand::status);
    }

    public static boolean holding(PlayerEntity player) {
        return player.getMainHandStack().isOf(NpcItems.TAG_WAND) || player.getOffHandStack().isOf(NpcItems.TAG_WAND);
    }

    public static boolean wielding(PlayerEntity player) {
        return holding(player) && player.isCreativeLevelTwoOp();
    }

    static Session session(PlayerEntity player) {
        return player.getAttachedOrCreate(SESSION);
    }

    // Empty when the bed isn't loaded or is in another world
    public static Optional<BlockPos> selected(ServerPlayerEntity player) {
        World world = player.getEntityWorld();
        return session(player).bed.filter(bed -> bed.dimension().equals(world.getRegistryKey())).map(GlobalPos::pos).filter(world::isPosLoaded);
    }

    static BlockEntity selectedBed(ServerPlayerEntity player) throws CommandSyntaxException {
        if(session(player).bed.isEmpty())
            throw NO_SELECTION.create();
        return BedTags.bedAt(player.getEntityWorld(), selected(player).orElseThrow(SELECTION_FAR::create));
    }

    static String key(String name) {
        return BedTags.key("wand." + name);
    }

    static void say(ServerPlayerEntity player, Text text) {
        player.sendMessage(text, true);
        session(player).quietUntil = player.getEntityWorld().getServer().getTicks() + MESSAGE_TICKS;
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
            player.removeAttached(SESSION);
            say(serverPlayer, Text.translatable(key("reset")));
        }
        return ActionResult.SUCCESS;
    }

    private static void clickBed(ServerPlayerEntity player, ServerWorld world, BlockPos pos) throws CommandSyntaxException {
        BlockEntity bed = BedTags.bedAt(world, pos);
        Session session = session(player);
        boolean wasSelected = selected(player).filter(bed.getPos()::equals).isPresent();
        session.bed = Optional.of(GlobalPos.create(world.getRegistryKey(), bed.getPos()));
        String at = bed.getPos().toShortString();
        if(player.isSneaking()) {
            BedTags.clear(bed);
            say(player, Text.translatable(key("cleared"), at));
            return;
        }
        Optional<BedTag> tag = BedTags.tag(bed);
        if(tag.isEmpty() && session.stamp.isPresent()) {
            BedTag stamp = session.stamp.get();
            BedTags.place(world, bed, stamp.place(), stamp.nest());
            BedTag stamped = BedTags.edit(bed, old -> old.withJob(stamp.job()));
            say(player, Text.translatable(key("stamped"), at, BedTags.summary(stamped)).formatted(Formatting.GREEN));
        } else if(tag.isPresent() && !wasSelected) {
            // A tagged bed becomes the stamp, so the next beds can be given the same
            session.stamp = stampOf(world, tag.get());
            say(player, Text.translatable(key("selected"), at, BedTags.summary(tag.get())));
        } else
            TagWandDialogs.open(player, world);
    }

    private static void clickLink(ServerPlayerEntity player, ServerWorld world, BlockPos target) throws CommandSyntaxException {
        BlockEntity bed = selectedBed(player);
        String at = bed.getPos().toShortString();
        BedTag tag = BedTags.tag(bed).orElse(null);
        if(tag == null) {
            say(player, Text.translatable(key("link_untagged"), at).formatted(Formatting.RED));
            return;
        }
        BlockPos start = Fields.soil(world, target);
        Set<BlockPos> targets = player.isSneaking() ? Set.of(start) : Fields.at(world, start, pos -> BedTags.inReach(bed, pos));
        boolean added = BedTags.toggleLinks(bed, targets);
        Text block = world.getBlockState(start).getBlock().getName();
        Text what = targets.size() == 1 ? block : Text.translatable(key("field"), targets.size(), block);
        say(player, Text.translatable(key(added ? "linked" : "unlinked"), what, start.toShortString(), at)
                .formatted(added ? Formatting.GREEN : Formatting.YELLOW));
    }

    // The tag as a stamp, empty when the data no longer has what it names
    static Optional<BedTag> stampOf(ServerWorld world, BedTag tag) {
        BedTag stamp = tag.withClass(Optional.empty()).withLinks(List.of()).withWatch(Optional.empty());
        return BedTags.unusable(world.getRegistryManager(), stamp).isEmpty() ? Optional.of(stamp) : Optional.empty();
    }

    // What the wand is set to, on the action bar while it is held and nothing else was said
    private static void status(MinecraftServer server) {
        if(server.getTicks() % STATUS_EVERY != 0)
            return;
        for(ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if(!wielding(player))
                continue;
            Session session = session(player);
            if(server.getTicks() < session.quietUntil)
                continue;
            Optional<BlockPos> selected = selected(player);
            Optional<BedTag> tag = selected.map(pos -> player.getEntityWorld().getBlockEntity(pos)).flatMap(BedTags::tag);
            MutableText line = Text.empty();
            line.append(selected.isEmpty() ? Text.translatable(key("status_no_bed"))
                    : Text.translatable(key("status_bed"), selected.get().toShortString(), tag.<Text>map(value -> Text.literal(BedTags.summary(value))).orElse(Text.translatable(key("untagged_short")))));
            line.append("   ");
            line.append(session.stamp.<Text>map(stamp -> Text.translatable(key("status_stamp"), BedTags.summary(stamp))).orElse(Text.translatable(key("status_no_stamp"))));
            player.sendMessage(line.formatted(Formatting.GRAY), true);
        }
    }
}
