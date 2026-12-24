#version 330

// Middle-earth coloured light.
// A brick texel is (r, g, b, sky) as stored, each level / 15. Brightness always comes from vanilla's lightmap at
// (brightest of r, g, b; sky), so night vision, darkness, gamma, flicker and the time of day stay vanilla. Only the
// share that block light adds over sky light is tinted, by the source colour (r, g, b over their brightest).

vec3 me_lightmap(sampler2D lightMap, float block, float sky) {
    return texture(lightMap, clamp((vec2(block, sky) + 0.5) / 16.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0))).rgb;
}

vec3 me_light_at(sampler2D lightMap, vec3 rgb, float sky) {
    float block = max(rgb.r, max(rgb.g, rgb.b));
    vec3 skyOnly = me_lightmap(lightMap, 0.0, sky);
    vec3 both = me_lightmap(lightMap, block, sky);
    vec3 hue = block > 0.001 ? rgb / block : vec3(1.0);
    return skyOnly + max(both - skyOnly, vec3(0.0)) * hue;
}

// the light colour for a brick sample
vec3 me_light(sampler2D lightMap, vec4 brick) {
    return me_light_at(lightMap, brick.rgb * 15.0, brick.a * 15.0);
}

// how dark full shade from the sun would leave this light (only the sky share dims): the shadow tag's shade value
float me_light_shade(sampler2D lightMap, vec4 brick) {
    const vec3 luma = vec3(0.299, 0.587, 0.114);
    vec3 rgb = brick.rgb * 15.0;
    float sky = brick.a * 15.0;
    float lit = dot(me_light_at(lightMap, rgb, sky), luma);
    float shaded = dot(me_light_at(lightMap, rgb, sky * 0.62), luma);
    return clamp(shaded / max(lit, 1e-3), 0.0, 1.0);
}

// One section's light from the brick atlas (LightBrickAtlas). lookup is LightBrickAtlas.lookup(section): a slot
// (0 or more) or a constant as -1 - value. Integer.MIN_VALUE (unknown) never comes here: the caller keeps vanilla's
// vertex light for it. local is the position inside the section in blocks, nudged half a block out along the normal.
vec4 me_brick(sampler3D atlas, ivec3 grid, int lookup, vec3 local) {
    if (lookup < 0) {
        int v = -1 - lookup;
        return vec4(float((v >> 12) & 15), float((v >> 8) & 15), float((v >> 4) & 15), float(v & 15)) / 15.0;
    }
    ivec3 slot = ivec3(lookup % grid.x, (lookup / grid.x) % grid.y, lookup / (grid.x * grid.y));
    // a block's light sits at the centre of its texel, one in from the rim; clamping to the rim's centres keeps
    // filtering inside this brick
    vec3 texel = vec3(slot * 18) + clamp(local, vec3(-0.5), vec3(16.5)) + 1.0;
    return texture(atlas, texel / vec3(grid * 18));
}

const vec3 ME_FACE_NORMALS[6] = vec3[6](
    vec3(0.0, -1.0, 0.0), vec3(0.0, 1.0, 0.0), vec3(0.0, 0.0, -1.0),
    vec3(0.0, 0.0, 1.0), vec3(-1.0, 0.0, 0.0), vec3(1.0, 0.0, 0.0));

// Where a vertex reads its light: section is the section (in sections, from the position's origin) whose brick to
// sample, and local the point inside it for me_brick. face is a Direction index (0-5), or 6 for cross plants.
// A face takes its own block's section and samples half a block out in front of it, so faces on a section
// boundary read the right brick. Plants sample at the vertex itself; the brick's filtering and its dilated solid
// texels keep their bases from going dark.
void me_brick_local(vec3 position, int face, out ivec3 section, out vec3 local) {
    vec3 n = face < 6 ? ME_FACE_NORMALS[face] : vec3(0.0);
    section = ivec3(floor((position - 0.5 * n) / 16.0));
    local = position + 0.5 * n - vec3(section * 16);
}

// debug view: block light in its own colour, sky light as a dim grey under it
vec3 me_light_debug(vec4 brick) {
    return brick.rgb + vec3(brick.a * 0.25);
}
