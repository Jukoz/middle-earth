package net.sevenstars.middleearth.mixin.perf.settings;

import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.sevenstars.middleearth.client.settings.MeOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// saves and loads the Middle-earth video settings in options.txt alongside vanilla's
@Mixin(GameOptions.class)
public abstract class MeGameOptionsMixin {
    @Inject(method = "accept(Lnet/minecraft/client/option/GameOptions$Visitor;)V", at = @At("TAIL"))
    private void middleearth$visitSettings(GameOptions.Visitor visitor, CallbackInfo ci) {
        MeOptions.visit(new MeOptions.Visitor() {
            @Override
            public <T> void accept(String key, SimpleOption<T> option) {
                visitor.accept(key, option);
            }

            @Override
            public int visitInt(String key, int current) {
                return visitor.visitInt(key, current);
            }
        });
    }
}
