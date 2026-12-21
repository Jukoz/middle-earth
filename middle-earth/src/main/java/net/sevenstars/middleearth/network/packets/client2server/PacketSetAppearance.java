package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.appearance.AppearanceOptions;
import net.sevenstars.middleearth.entity.appearance.PlayerAppearance;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

/**
 * The look chosen on the customisation screen. Taken only from a player the server offered the screen to
 * (onboarding, a kit, the mirror), and only when every part is one their race's NPCs can have.
 */
public class PacketSetAppearance extends ClientToServerPacket<PacketSetAppearance> {
    public static final Id<PacketSetAppearance> ID = new Id<>(MiddleEarth.id("packet_set_appearance"));
    public static final PacketCodec<RegistryByteBuf, PacketSetAppearance> CODEC = PacketCodec.tuple(
        PlayerAppearance.PACKET_CODEC, p -> p.appearance,
        PacketSetAppearance::new);

    private final PlayerAppearance appearance;

    public PacketSetAppearance(PlayerAppearance appearance) {
        this.appearance = appearance;
    }

    @Override
    public Id<PacketSetAppearance> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketSetAppearance> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        ServerPlayerEntity player = context.player();
        player.getEntityWorld().getServer().execute(() -> {
            Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
            if (race == null || !PlayerAppearance.takeCustomising(player)) {
                return;
            }
            if (!AppearanceOptions.of(player.getEntityWorld(), race.getId()).allows(appearance, race)) {
                MiddleEarth.LOGGER.logError("PacketSetAppearance: refused a look " + race.getId() + " players cannot have: " + appearance);
                return;
            }
            player.setAttached(PlayerAppearance.APPEARANCE, appearance);
            PlayerAppearance.applyHeight(player);
            player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SHEEP_SHEAR,
                SoundCategory.PLAYERS, 0.6F, 1.2F);
        });
    }
}
