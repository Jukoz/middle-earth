// Middle-earth: the terrain vertex work shared by terrain.vsh (vanilla's 32-byte vertices) and me_terrain_compact.vsh
// (the packed 16-byte ones), so both draw terrain the same. Needs fog.glsl, globals.glsl, chunksection.glsl and
// projection.glsl imported first, and Sampler2 declared.
//
// Light comes from the light bricks when the region has a row in the lookup table (RegionLightTable.java): MeLightRow
// is that row + 1, or 0 to keep the vertex's own light, as for every draw vanilla makes and every section the bricks
// don't cover yet. These are plain uniforms the game itself never sets.

#moj_import <minecraft:me_light.glsl>

uniform int MeLightRow;
uniform sampler3D MeLightBricks;
uniform isampler2D MeLightRows;
uniform ivec3 MeLightGrid;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
// the camera-relative position, so terrain.fsh can tell how large a block is on screen
out vec3 meRel;
// how dark full shade from the sun would leave this vertex (only its sky light dims), for the sun shadows; stored as
// -shade - 1 on cross-shaped plants (diagonal faces), which the shadow pass treats softer
out float meShade;

vec4 minecraft_sample_lightmap(sampler2D lightMap, ivec2 uv) {
    return texture(lightMap, clamp((uv / 256.0) + 0.5 / 16.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)));
}

// the region's brick sample for a vertex, or false to keep its own light
bool meBrickAt(vec3 position, int face, out vec4 brick) {
    brick = vec4(0.0);
    if (MeLightRow <= 0) return false;
    ivec3 section;
    vec3 local;
    me_brick_local(position, face, section, local);
    // the table holds the region's sections and the ring around them
    ivec3 cell = section + 1;
    if (any(lessThan(cell, ivec3(0))) || any(greaterThanEqual(cell, ivec3(10, 6, 10)))) return false;
    int lookup = texelFetch(MeLightRows, ivec2(cell.x + cell.z * 10 + cell.y * 100, MeLightRow - 1), 0).r;
    if (lookup == -2147483647 - 1) return false;
    brick = me_brick(MeLightBricks, MeLightGrid, lookup, local);
    return true;
}

// position: relative to ChunkPosition; face: a Direction index (0-5), or 6 for cross plants; sway: 0 none, 0.5 the
// joint of a two-block plant, 1 full
void meTerrainVertex(vec3 position, vec4 color, vec2 uv0, ivec2 uv2, int face, float sway) {
    vec3 pos = position + (ChunkPosition - CameraBlockPos) + CameraOffset;
    // wind sway for plants whose models mark it (middle-earth models/block/sway_*.json). Gusts roll across the land,
    // with a flutter on top; every rate is whole cycles a day, so the day's wrap is seamless
    if (sway > 0.0) {
        vec2 world = position.xz + vec2(ChunkPosition.xz);
        float t = GameTime * 6.2831853;
        float gust = 0.6 + 0.4 * sin(dot(world, vec2(0.05, 0.03)) - t * 150.0);
        float flutter = sin(dot(world, vec2(0.9, 0.5)) + t * 1500.0);
        pos.xz += vec2(0.8, 0.6) * sway * gust * (0.07 + 0.03 * flutter);
    }
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    sphericalVertexDistance = fog_spherical_distance(pos);
    cylindricalVertexDistance = fog_cylindrical_distance(pos);
    vec4 lit;
    vec4 brick;
    if (meBrickAt(position, face, brick)) {
        lit = vec4(me_light(Sampler2, brick), 1.0);
        meShade = me_light_shade(Sampler2, brick);
    } else {
        lit = minecraft_sample_lightmap(Sampler2, uv2);
        vec4 shaded = minecraft_sample_lightmap(Sampler2, ivec2(uv2.x, int(float(uv2.y) * 0.62)));
        const vec3 luma = vec3(0.299, 0.587, 0.114);
        meShade = clamp(dot(shaded.rgb, luma) / max(dot(lit.rgb, luma), 1e-3), 0.0, 1.0);
    }
    if (face == 6) meShade = -meShade - 1.0;
    vertexColor = color * lit;
    texCoord0 = uv0;
    meRel = pos;
}
