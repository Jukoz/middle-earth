#version 330

// Depth only. Cutout blocks drop their see-through texels, so light falls through leaves in dapples; grass and other
// cross-shaped plants drop more again, their blades being thinner and lighter than the flat card they are drawn on
#ifdef ALPHA_CUTOUT
uniform sampler2D Sampler0;
in vec2 texCoord0;
flat in int plant;
#endif

out vec4 fragColor;

void main() {
#ifdef ALPHA_CUTOUT
    if (textureLod(Sampler0, texCoord0, 0.0).a < ALPHA_CUTOUT) discard;
    if (plant == 1 && fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) < 0.45) discard;
#endif
    fragColor = vec4(1.0);
}
