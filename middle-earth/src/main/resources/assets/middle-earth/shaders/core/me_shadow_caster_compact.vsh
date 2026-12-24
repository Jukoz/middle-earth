#version 330

#moj_import <minecraft:chunksection.glsl>

// me_shadow_caster.vsh for terrain packed into 16 bytes a vertex (CompactTerrain.java has the layout)
layout(std140) uniform MeShadowCaster {
    mat4 LightMat;
    ivec4 Anchor;
};

in uvec4 Packed;

out vec2 texCoord0;
flat out int plant;

void main() {
    uint section = (Packed.y >> 15u) & 255u;
    vec3 local = vec3(float(Packed.x & 65535u) / 2048.0, float(Packed.y & 32767u) / 1024.0, float(Packed.x >> 16u) / 2048.0) - 8.0;
    vec3 position = vec3(float(section & 7u), float(section >> 6u), float((section >> 3u) & 7u)) * 16.0 + local;
    plant = ((Packed.y >> 23u) & 31u) / 3u == 6u ? 1 : 0;
    gl_Position = LightMat * vec4(position + vec3(ChunkPosition - Anchor.xyz), 1.0);
    if (plant == 1 && Anchor.w == 0) gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    texCoord0 = vec2(float(Packed.w & 65535u), float(Packed.w >> 16u)) / 32768.0;
}
