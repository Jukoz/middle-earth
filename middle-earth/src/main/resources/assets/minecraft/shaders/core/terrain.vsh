#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
// Middle-earth: the camera-relative position, so terrain.fsh can tell how large a block is on screen
out vec3 meRel;
// Middle-earth: how dark full shade from the sun would leave this vertex (only its sky light dims), for the sun
// shadows; stored as -shade - 1 on cross-shaped plants (diagonal faces), which the shadow pass treats softer
out float meShade;

vec4 minecraft_sample_lightmap(sampler2D lightMap, ivec2 uv) {
    return texture(lightMap, clamp((uv / 256.0) + 0.5 / 16.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)));
}

void main() {
    vec3 pos = Position + (ChunkPosition - CameraBlockPos) + CameraOffset;
    // Middle-earth: wind sway for plants whose models mark it (middle-earth models/block/sway_*.json): a side face's
    // vertex 0.005 of a block under a whole block sways fully, 0.003 under by half (the joint of a two-block plant).
    // Gusts roll across the land, with a flutter on top; every rate is whole cycles a day, so the day's wrap is seamless
    float under = floor(Position.y + 0.5) - Position.y;
    float sway = abs(Normal.y) > 0.5 ? 0.0 : abs(under - 0.005) < 0.0005 ? 1.0 : abs(under - 0.003) < 0.0005 ? 0.5 : 0.0;
    if (sway > 0.0) {
        vec2 world = Position.xz + vec2(ChunkPosition.xz);
        float t = GameTime * 6.2831853;
        float gust = 0.6 + 0.4 * sin(dot(world, vec2(0.05, 0.03)) - t * 150.0);
        float flutter = sin(dot(world, vec2(0.9, 0.5)) + t * 1500.0);
        pos.xz += vec2(0.8, 0.6) * sway * gust * (0.07 + 0.03 * flutter);
    }
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    sphericalVertexDistance = fog_spherical_distance(pos);
    cylindricalVertexDistance = fog_cylindrical_distance(pos);
    vec4 lit = minecraft_sample_lightmap(Sampler2, UV2);
    vec4 shaded = minecraft_sample_lightmap(Sampler2, ivec2(UV2.x, int(float(UV2.y) * 0.62)));
    const vec3 luma = vec3(0.299, 0.587, 0.114);
    meShade = clamp(dot(shaded.rgb, luma) / max(dot(lit.rgb, luma), 1e-3), 0.0, 1.0);
    vec3 an = abs(Normal);
    if (max(an.x, max(an.y, an.z)) < 0.9) meShade = -meShade - 1.0;
    vertexColor = Color * lit;
    texCoord0 = UV0;
    meRel = pos;
}
