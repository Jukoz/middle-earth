package net.sevenstars.middleearth.features.titles;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

// The sound starts with the title, not when it is queued
public record TitleMessage(Text title, Text subtitle, TitleDivider divider, TitleTheme theme, SoundEvent sound) {
    public static final PacketCodec<RegistryByteBuf, TitleMessage> PACKET_CODEC = PacketCodec.tuple(
            TextCodecs.REGISTRY_PACKET_CODEC, TitleMessage::title,
            TextCodecs.REGISTRY_PACKET_CODEC, TitleMessage::subtitle,
            TitleDivider.PACKET_CODEC, TitleMessage::divider,
            TitleTheme.PACKET_CODEC, TitleMessage::theme,
            PacketCodecs.registryValue(RegistryKeys.SOUND_EVENT), TitleMessage::sound,
            TitleMessage::new
    );
}
