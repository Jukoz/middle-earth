#version 330

#moj_import <minecraft:fog.glsl>

// Far tree cards: absolute positions made camera-relative, lit like the far land. The colour carries the tree's biome
// foliage tint; its alpha packs the level (level * 51, same depth bias as me_lod) and the tree's brightness (0..50).
layout(std140) uniform MeLod {
    mat4 ViewProj;
    vec4 Camera;
    vec4 Mask;
    vec4 Spare0;
    vec4 Spare1;
};

uniform sampler2D LightSampler;

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 texCoord;
out vec3 tint;
out vec3 lit;
out vec3 relPos;

void main() {
    vec3 rel = Position - Camera.xyz;
    gl_Position = ViewProj * vec4(rel, 1.0);
    float pk = floor(Color.a * 255.0 + 0.5);
    float level = floor(pk / 51.0);
    gl_Position.z += level * 0.00002 * gl_Position.w;
    vec4 light = texture(LightSampler, vec2(0.5 / 16.0, 15.5 / 16.0));
    texCoord = UV0;
    tint = Color.rgb;
    lit = light.rgb * (0.5 + 0.5 * (pk - level * 51.0) / 50.0);
    relPos = rel;
}
