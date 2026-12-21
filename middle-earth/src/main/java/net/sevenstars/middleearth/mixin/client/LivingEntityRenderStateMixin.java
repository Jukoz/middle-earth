package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.client.renderer.ArmedEntityRenderStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin extends EntityRenderState implements ArmedEntityRenderStateAccess {
    @Unique
    private ItemStack mainHandStack = ItemStack.EMPTY;
    @Unique
    private ItemStack offHandStack = ItemStack.EMPTY;
    @Unique
    private boolean restrained;
    @Unique
    private ItemStack headStack = ItemStack.EMPTY;

    @Override
    public ItemStack getMainHandStack() {
        return mainHandStack; // read-only for the arm-pose hooks; copying cost several stack copies per biped per frame
    }
    @Override
    public ItemStack getOffHandStack() {
        return offHandStack;
    }
    @Override
    public ItemStack getOffHandStackItself() {
        return offHandStack;
    }
    @Override
    public ItemStack getHeadStackItself() {
        return headStack;
    }
    @Override
    public void setHeadStackItself(ItemStack headStack) {
        this.headStack = headStack;
    }
    @Override
    public boolean isRestrained() {
        return restrained;
    }

    @Override
    public void setMainHandStack(ItemStack mainHandStack) {
        this.mainHandStack = mainHandStack;
    }
    @Override
    public void setOffHandStack(ItemStack offHandStack) {
        this.offHandStack = offHandStack;
    }
    @Override
    public void setRestrained(boolean restrained) {
        this.restrained = restrained;
    }
}
