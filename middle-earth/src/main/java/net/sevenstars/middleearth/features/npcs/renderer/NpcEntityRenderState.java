package net.sevenstars.middleearth.features.npcs.renderer;

import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;

import java.util.Map;

public class NpcEntityRenderState extends BipedEntityRenderState {
    // The atlas sprite of each part
    public Map<NpcRenderedPart, Identifier> sprites = Map.of();
    public boolean simplified;
    public boolean emissiveEyes;
    public boolean blinking;
    // Near enough to draw the features past the body
    public boolean detailed;
    public boolean canShowEars;
    public boolean canShowFeet;
    public boolean canShowHair;
    public boolean canShowBeard;

    // The sprite to draw for the part, null if there is none
    public Identifier id(NpcRenderedPart part) {
        if(blinking && (part == NpcRenderedPart.EYE || part == NpcRenderedPart.EYE_EMISSIVE))
            return null;
        if(part == NpcRenderedPart.EYE_EMISSIVE && !emissiveEyes)
            return null;
        NpcRenderedPart drawn = simplified ? part.simplified() : part;
        return drawn == null ? null : sprites.get(drawn);
    }

    public boolean within(int blocks) {
        return squaredDistanceToCamera <= (double) blocks * blocks;
    }
}
