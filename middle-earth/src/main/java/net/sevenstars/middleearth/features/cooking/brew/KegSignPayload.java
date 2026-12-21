package net.sevenstars.middleearth.features.cooking.brew;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;

/** The name typed into a keg's sign box; the server checks the player still stands by the keg holding a sign. */
public record KegSignPayload(BlockPos pos, String name) implements CustomPayload {
    public static final int MAX_LENGTH = 32;
    public static final Id<KegSignPayload> ID = new Id<>(MiddleEarth.id("keg_sign"));
    public static final PacketCodec<RegistryByteBuf, KegSignPayload> CODEC = PacketCodec.tuple(
        BlockPos.PACKET_CODEC, KegSignPayload::pos,
        PacketCodecs.string(MAX_LENGTH), KegSignPayload::name,
        KegSignPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (player.squaredDistanceTo(payload.pos().toCenterPos()) > 64) return;
            if (!player.getMainHandStack().isIn(ItemTags.SIGNS)) return;
            if (!(player.getEntityWorld().getBlockEntity(payload.pos()) instanceof KegBlockEntity keg)) return;
            if (keg.sign(player, payload.name()) && !player.isCreative()) player.getMainHandStack().decrement(1);
        });
    }
}
