#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>
#moj_import <minecraft:projection.glsl>

// Opaque terrain packed into 16 bytes a vertex (CompactTerrain.java has the layout); unpacked here, then drawn exactly
// as terrain.vsh draws the 32-byte vertices
in uvec4 Packed;

uniform sampler2D Sampler2;

#moj_import <minecraft:me_terrain_vertex.glsl>

void main() {
    uint section = (Packed.y >> 15u) & 255u;
    vec3 local = vec3(float(Packed.x & 65535u) / 2048.0, float(Packed.y & 32767u) / 1024.0, float(Packed.x >> 16u) / 2048.0) - 8.0;
    vec3 position = vec3(float(section & 7u), float(section >> 6u), float((section >> 3u) & 7u)) * 16.0 + local;

    uint faceSway = (Packed.y >> 23u) & 31u;
    uint sway = faceSway % 3u;
    uint light = ((Packed.y >> 28u) << 8u) | (Packed.z >> 24u);
    ivec2 uv2 = ivec2(int(light & 63u), int(light >> 6u)) * 4;
    vec4 color = vec4(float(Packed.z & 255u), float((Packed.z >> 8u) & 255u), float((Packed.z >> 16u) & 255u), 255.0) / 255.0;
    vec2 uv0 = vec2(float(Packed.w & 65535u), float(Packed.w >> 16u)) / 32768.0;

    meTerrainVertex(position, color, uv0, uv2, int(faceSway / 3u), float(sway) * 0.5);
}
