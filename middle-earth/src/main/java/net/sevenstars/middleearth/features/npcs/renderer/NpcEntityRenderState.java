package net.sevenstars.middleearth.features.npcs.renderer;

import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class NpcEntityRenderState extends BipedEntityRenderState {
    public Map<NpcRenderedPart, Identifier> parts = Map.of();
    public boolean simplified;
    public boolean emissiveEyes;
    public boolean blinking;
    public boolean speaking;
    // Near enough to draw the features past the body
    public boolean detailed;
    public boolean canShowEars;
    public boolean canShowFeet;
    public boolean canShowHair;
    public boolean canShowBeard;

    // The sprite to draw for the part
    public @Nullable Identifier id(NpcRenderedPart part) {
        if(blinking && (part == NpcRenderedPart.EYE || part == NpcRenderedPart.EYE_EMISSIVE))
            return null;
        if(part == NpcRenderedPart.EYE_EMISSIVE && !emissiveEyes)
            return null;
        NpcRenderedPart drawn = simplified ? part.simplified() : part;
        Identifier id = drawn == null ? null : parts.get(drawn);
        return id == null ? null : drawn.sprite(id);
    }

    public boolean within(int blocks) {
        return squaredDistanceToCamera <= (double) blocks * blocks;
    }
}
