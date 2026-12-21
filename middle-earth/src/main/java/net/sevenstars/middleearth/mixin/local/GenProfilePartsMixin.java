package net.sevenstars.middleearth.mixin.local;

import net.sevenstars.middleearth.features.generation.chunkgen.profile.GenProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The cave passes that run after the columns are filled
@Mixin(targets = "net.sevenstars.middleearth.features.generation.chunkgen.CaveSampler")
public class GenProfilePartsMixin {
    @Inject(method = "decorate", at = @At("HEAD"))
    private void me$a(CallbackInfo ci) { GenProfile.push(); }

    @Inject(method = "decorate", at = @At("RETURN"))
    private void me$b(CallbackInfo ci) { GenProfile.pop("  part: cave decoration (CaveSampler.decorate)"); }

    @Inject(method = "dressOpenings", at = @At("HEAD"))
    private void me$c(CallbackInfo ci) { GenProfile.push(); }

    @Inject(method = "dressOpenings", at = @At("RETURN"))
    private void me$d(CallbackInfo ci) { GenProfile.pop("  part: cave openings (CaveSampler.dressOpenings)"); }

    @Inject(method = "removeIslands", at = @At("HEAD"))
    private void me$e(CallbackInfo ci) { GenProfile.push(); }

    @Inject(method = "removeIslands", at = @At("RETURN"))
    private void me$f(CallbackInfo ci) { GenProfile.pop("  part: floating island cleanup (CaveSampler.removeIslands)"); }
}
