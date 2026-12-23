package net.sevenstars.middleearth.features.structureedit.net;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.server.BuildSectionEditing;
import net.sevenstars.middleearth.features.structureedit.server.JigsawFits;
import net.sevenstars.middleearth.features.structureedit.server.PlugJoins;

import java.util.List;

// All the builder's tool asks of the server, so what every request needs is checked once
public class PacketBuilderEdit extends ClientToServerPacket<PacketBuilderEdit> {
    // In blocks. The builder may drift while the section screen is open
    private static final double REACH_SLACK = 4;
    private static final PacketCodec<ByteBuf, String> NAME = PacketCodecs.string(BuildSections.MAXIMUM_NAME_LENGTH);

    public sealed interface Edit {
        // The block the builder is at
        BlockPos at();

        Kind kind();

        void run(ServerWorld world, ServerPlayerEntity player) throws CommandSyntaxException;
    }

    // Box between two corners becomes the build's saved part; with a name, a new section instead
    public record Bounds(BlockPos anchor, BlockPos first, BlockPos second, String name) implements Edit {
        private static final PacketCodec<ByteBuf, Bounds> CODEC = PacketCodec.tuple(BlockPos.PACKET_CODEC, Bounds::anchor, BlockPos.PACKET_CODEC, Bounds::first,
                BlockPos.PACKET_CODEC, Bounds::second, NAME, Bounds::name, Bounds::new);

        @Override
        public BlockPos at() {
            return second;
        }

        @Override
        public Kind kind() {
            return Kind.BOUNDS;
        }

        @Override
        public void run(ServerWorld world, ServerPlayerEntity player) throws CommandSyntaxException {
            BuildSectionEditing.setBounds(world, player, anchor, first, second, name);
        }
    }

    // An empty name takes the section away
    public record EditSection(BlockPos at, String name) implements Edit {
        private static final PacketCodec<ByteBuf, EditSection> CODEC = PacketCodec.tuple(BlockPos.PACKET_CODEC, EditSection::at, NAME, EditSection::name, EditSection::new);

        @Override
        public Kind kind() {
            return Kind.EDIT_SECTION;
        }

        @Override
        public void run(ServerWorld world, ServerPlayerEntity player) throws CommandSyntaxException {
            BuildSectionEditing.edit(world, player, at, name);
        }
    }

    // The builder is at the answerer, the last one clicked
    public record Join(BlockPos asker, BlockPos answerer) implements Edit {
        private static final PacketCodec<ByteBuf, Join> CODEC = PacketCodec.tuple(BlockPos.PACKET_CODEC, Join::asker, BlockPos.PACKET_CODEC, Join::answerer, Join::new);

        @Override
        public BlockPos at() {
            return answerer;
        }

        @Override
        public Kind kind() {
            return Kind.JOIN;
        }

        @Override
        public void run(ServerWorld world, ServerPlayerEntity player) throws CommandSyntaxException {
            PlugJoins.join(world, player, asker, answerer);
            sendFits(world, player, asker);
        }
    }

    public record Fits(BlockPos at) implements Edit {
        private static final PacketCodec<ByteBuf, Fits> CODEC = BlockPos.PACKET_CODEC.xmap(Fits::new, Fits::at);

        @Override
        public Kind kind() {
            return Kind.FITS;
        }

        @Override
        public void run(ServerWorld world, ServerPlayerEntity player) {
            List<BlockPos> fits = sendFits(world, player, at);
            StructureEditing.tell(player, StructureEditing.text(fits.isEmpty() ? "jigsaw_fits.none" : "jigsaw_fits.some", fits.size()));
        }
    }

    public enum Kind {
        BOUNDS(Bounds.CODEC), EDIT_SECTION(EditSection.CODEC), JOIN(Join.CODEC), FITS(Fits.CODEC);

        private final PacketCodec<ByteBuf, ? extends Edit> codec;

        Kind(PacketCodec<ByteBuf, ? extends Edit> codec) {
            this.codec = codec;
        }
    }

    public static final Id<PacketBuilderEdit> ID = new Id<>(MiddleEarth.id("builder_edit"));

    public static final PacketCodec<RegistryByteBuf, PacketBuilderEdit> CODEC = PacketCodecs.<Kind>indexed(index -> Kind.values()[index], Kind::ordinal)
            .<Edit>dispatch(Edit::kind, kind -> kind.codec).<PacketBuilderEdit>xmap(PacketBuilderEdit::new, packet -> packet.edit).cast();

    private final Edit edit;

    public PacketBuilderEdit(Edit edit) {
        this.edit = edit;
    }

    private static List<BlockPos> sendFits(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        List<BlockPos> fits = JigsawFits.of(world, player, pos);
        ServerPlayNetworking.send(player, new PacketJigsawFits(pos, fits));
        return fits;
    }

    @Override
    public Id<PacketBuilderEdit> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketBuilderEdit> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        ServerPlayerEntity player = context.player();
        // Not logged, or any player could fill the log
        if(!player.isCreativeLevelTwoOp())
            return;
        try {
            if(!player.canInteractWithBlockAt(edit.at(), REACH_SLACK))
                throw StructureEditing.refuse(StructureEditing.text("builder_edit.far"));
            edit.run(player.getEntityWorld(), player);
        } catch (CommandSyntaxException e) {
            Text why = Texts.toText(e.getRawMessage());
            StructureEditing.log("%s refused: %s".formatted(edit, why.getString()));
            StructureEditing.tell(player, why);
        }
    }
}
