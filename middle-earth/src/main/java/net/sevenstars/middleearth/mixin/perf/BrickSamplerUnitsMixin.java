package net.sevenstars.middleearth.mixin.perf;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gl.ShaderProgram;
import net.sevenstars.middleearth.client.render.RegionLightTable;
import org.lwjgl.opengl.GL33C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// every program built from the shared terrain vertex code gets its light brick samplers on their own texture units at
// link time; left on unit 0 beside Sampler0, a 3D and an integer sampler would fail every draw the program makes
@Mixin(ShaderProgram.class)
public abstract class BrickSamplerUnitsMixin {
    @Inject(method = "set", at = @At("TAIL"))
    private void middleearth$brickUnits(List<RenderPipeline.UniformDescription> uniforms, List<String> samplers, CallbackInfo ci) {
        int program = ((ShaderProgram) (Object) this).getGlRef();
        int bricks = GL33C.glGetUniformLocation(program, "MeLightBricks");
        int rows = GL33C.glGetUniformLocation(program, "MeLightRows");
        if (bricks < 0 && rows < 0) return;
        int previous = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
        GL33C.glUseProgram(program);
        if (bricks >= 0) GL33C.glUniform1i(bricks, RegionLightTable.UNIT_BRICKS);
        if (rows >= 0) GL33C.glUniform1i(rows, RegionLightTable.UNIT_ROWS);
        GL33C.glUseProgram(previous);
    }
}
