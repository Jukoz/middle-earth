package net.sevenstars.of_beasts_and_wild_things.entity.waterfowl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.AnimationState;

@Environment(EnvType.CLIENT)
public class WaterfowlRenderState extends LivingEntityRenderState {
    public int variant;
    public AnimationState swimState, eatState, waterEatState, preenState, ruffleState, attackState;
}
