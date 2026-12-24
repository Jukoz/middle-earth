#version 330

// Middle-earth volumetric clouds: a raymarch through the main layer, peak caps and valley mist, lit by the sun or
// moon, stopped by the scene depth and faded into the fog. Regional skies come from the three weather textures.

#moj_import <minecraft:fog.glsl>

uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;
uniform sampler2D WeatherSampler;
uniform sampler2D TintSampler;
uniform sampler2D ExtraSampler;
uniform sampler2D TerrainSampler;
uniform sampler2D ReekSampler;
uniform sampler2D LodDepthSampler;
// the weather, tint and valley floor already read through smoothTex at every texel (CloudWeatherMap.smooth)
uniform sampler2D WeatherSmoothSampler;
uniform sampler2D TintSmoothSampler;
uniform sampler2D BaseSmoothSampler;

layout(std140) uniform MeClouds {
    mat4 InvViewProj;
    vec4 Camera;      // xyz world position, w: max distance
    vec4 Map;         // weather map origin x, z, size in blocks, steps
    vec4 Wind;        // noise offset x, z, rain, thunder
    vec4 SunDir;      // xyz light direction, w: daylight 0-1
    vec4 SunColor;    // rgb, w: light strength
    vec4 Ambient;     // rgb sky light, w: time in seconds
    vec4 Effects;     // mist strength now, caps strength now, detail on/off, in-cloud fog
    mat4 LodInvViewProj;
    vec4 Lod;         // x: long views drawn this frame, yz: the way the wind blows, w: this frame's jitter offset
    vec4 Flash[8];    // lightning (unused here)
    vec4 Fronts[8];   // weather fronts near the camera: xz from the camera, radius, strength (+2 storm, heading and kind above, see frontsAt)
    vec4 Cond;        // x: fair-weather cover here, y: strongest storm front's strength, z: front count
    vec4 Debug;       // x: solo cloud type (0 all), y: forced weather (0 auto), z: forced cover nudge, w: parts off (bits)
    vec4 Volcano;     // Orodruin from the camera (xz), lava top y + 1024 * crater mouth radius (0: none), rim y + surge 0-1
    vec4 SweepRain;   // the global weather changing: old rain cloud, new, progress 0-1
    vec4 SweepStorm;  // the same for the storm cloud
};

// a change of the global weather comes in from upwind: the far upwind sky turns first, overhead when the falling rain
// starts, the far downwind sky last; clearing goes the same way
float sweepAt(vec4 g, vec2 xz) {
    if (abs(g.y - g.x) < 0.001) return g.y;
    float d = clamp(dot(xz - Camera.xz, Lod.yz) / max(Camera.w, 1.0), -1.0, 1.0);
    float q = clamp(g.z * 2.5 - 1.5 * (0.5 + 0.5 * d), 0.0, 1.0);
    return mix(g.x, g.y, q * q * (3.0 - 2.0 * q));
}
// cloud drift: twice the Java wind clock (an integer factor keeps the wrap seamless)
#define WIND (Wind.xy * 2.0)

// the light fades to nothing across Java's sun/moon swap at sunY -0.05 rather than jumping (sunY from the daylight
// ramp, clamp(sunY * 3 + 0.3)). Only the sun lights the clouds from a side; at night the sky's glow lights them evenly
float sunFade() {
    float y = (SunDir.w - 0.3) / 3.0;
    return y > -0.05 ? smoothstep(0.0, 0.17, y + 0.05) : 0.0;
}

// the sky light, never darker than the night sky's blue: through twilight it stays a dusky violet that sinks to the
// night blue only as the last of the glow goes, later than Java's own ambient falls
vec3 skyLight() {
    float y = (SunDir.w - 0.3) / 3.0;
    vec3 twilight = mix(vec3(0.085, 0.09, 0.135), vec3(0.4, 0.36, 0.5), smoothstep(-0.1, 0.0, y));
    return max(Ambient.rgb, mix(twilight, Ambient.rgb, smoothstep(0.04, 0.2, y)));
}

in vec2 texCoord;
out vec4 fragColor;

const float NOISE_RES = 64.0;
const float TILE = 66.0;
const float ATLAS = 528.0;

vec4 cnoise3(vec3 p) {
    p = fract(p) * NOISE_RES;
    float z = p.z - 0.5;
    float z0 = floor(z);
    float f = z - z0;
    float s0 = mod(z0, NOISE_RES), s1 = mod(z0 + 1.0, NOISE_RES);
    vec2 inTile = p.xy + 1.0;
    vec2 t0 = vec2(mod(s0, 8.0), floor(s0 / 8.0)) * TILE;
    vec2 t1 = vec2(mod(s1, 8.0), floor(s1 / 8.0)) * TILE;
    vec4 a = texture(NoiseSampler, (t0 + inTile) / ATLAS);
    vec4 b = texture(NoiseSampler, (t1 + inTile) / ATLAS);
    return mix(a, b, f);
}

float remap(float v, float lo, float hi, float nlo, float nhi) {
    return nlo + (v - lo) / max(hi - lo, 1e-4) * (nhi - nlo);
}

struct Sky {
    float coverage;
    float rain;
    float thunder;
    float darkness;
    float base;
    float top;
    vec3 tint;
    float haze;
    float mist;
    float caps;
    float ash;
    float peak;
    float ground;
    float floorY;
    float summit;
    float summitId;
    float broad;
};

// the fronts at a point: rain, thunder, and the cloud they bring (building ahead of each, so it comes in gradually).
// An ellipse long across its track, reaching far ahead for a warm front: the same shape the rain on the ground follows
// (WeatherFronts). Above the strength, w packs the track's heading in 64 steps and whether it is a warm front
vec3 frontsAt(vec2 xz) {
    vec3 r = vec3(0.0);
    int count = int(Cond.z + 0.5);
    for (int i = 0; i < 8; i++) {
        if (i >= count) break;
        vec4 f = Fronts[i];
        float code = floor(f.w / 4.0), rest = f.w - code * 4.0;
        bool storm = rest >= 2.0;
        float str = storm ? rest - 2.0 : rest;
        float heading = floor(code / 2.0);
        bool warm = code - heading * 2.0 > 0.5;
        float ang = heading * 0.09817477;
        vec2 dir = vec2(cos(ang), sin(ang));
        vec2 rel = xz - Camera.xz - f.xy;
        float along = dot(rel, dir), across = dot(rel, vec2(-dir.y, dir.x));
        float ka = warm ? (along > 0.0 ? 1.1 : 1.8) : 2.2;
        float reach = length(vec2(along * ka, across * 0.8)) / f.z;
        r.x = max(r.x, str * (1.0 - smoothstep(0.35, 1.0, reach)));
        if (storm) r.y = max(r.y, str * (1.0 - smoothstep(0.15, 0.6, reach)));
        r.z = max(r.z, str * (1.0 - smoothstep(0.8, 1.7, reach)));
    }
    return r;
}


// a smooth cubic read over a grid `cells` texels wide: a B-spline through values read at the grid's nodes. The
// four-tap hardware-filtered form only holds at the texture's own size
vec4 smoothTex(sampler2D tex, vec2 uv, float cells) {
    vec2 ts = vec2(textureSize(tex, 0)) / cells;
    vec2 p = uv * ts - 0.5;
    vec2 i = floor(p), f = p - i;
    vec2 w0 = (1.0 - f) * (1.0 - f) * (1.0 - f) / 6.0;
    vec2 w1 = (4.0 - 6.0 * f * f + 3.0 * f * f * f) / 6.0;
    vec2 w2 = (1.0 + 3.0 * f + 3.0 * f * f - 3.0 * f * f * f) / 6.0;
    vec2 w3 = f * f * f / 6.0;
    vec4 wx = vec4(w0.x, w1.x, w2.x, w3.x), wy = vec4(w0.y, w1.y, w2.y, w3.y);
    vec4 sum = vec4(0.0);
    for (int y = 0; y < 4; y++) {
        vec4 row = vec4(0.0);
        for (int x = 0; x < 4; x++) row += wx[x] * texture(tex, (i + vec2(float(x) - 0.5, float(y) - 0.5)) / ts);
        sum += wy[y] * row;
    }
    return sum;
}

// whether the summits here are capped now, blended between the four nearest texels so a cap fades at texel edges
float capTurn(vec2 uv) {
    ivec2 ts = textureSize(TerrainSampler, 0);
    vec2 p = uv * vec2(ts) - 0.5;
    ivec2 i = ivec2(floor(p));
    vec2 f = p - floor(p);
    float on[4];
    for (int k = 0; k < 4; k++) {
        float id = texelFetch(TerrainSampler, clamp(i + ivec2(k & 1, k >> 1), ivec2(0), ts - 1), 0).a;
        float turn = fract(id + Ambient.w / 2500.0);
        on[k] = smoothstep(0.0, 0.04, turn) * (1.0 - smoothstep(0.29, 0.33, turn));
    }
    return mix(mix(on[0], on[1], f.x), mix(on[2], on[3], f.x), f.y);
}

Sky skyAt(vec2 xz) {
    vec2 uv = (xz - Map.xy) / Map.z;
    // the wide reads come pre-smoothed, one texel each; /meclouds off speedups reads them the long way, to compare
    bool baked = (int(Debug.w + 0.5) & 16) == 0;
    // each biome sets its own cover, darkness, base and thickness, read over some 2 km so they fade into their neighbours'
    vec4 w = baked ? texture(WeatherSmoothSampler, uv) : smoothTex(WeatherSampler, uv, 16.0);
    // each biome's cloud tint and haze, blended over some 2 km like the rest
    vec4 t = baked ? texture(TintSmoothSampler, uv) : smoothTex(TintSampler, uv, 16.0);
    vec2 floors = baked ? texture(BaseSmoothSampler, uv).rg
            : vec2(smoothTex(TerrainSampler, uv, 16.0).g, smoothTex(TerrainSampler, uv, 32.0).g);
    vec4 e = texture(ExtraSampler, uv);
    Sky s;
    // the weather here: the world's own rain and thunder, or a front passing over; between fronts the region's
    // fair-weather mood (Cond.x) decides how much of its usual cover shows, so a clear spell is clear
    vec3 fr = frontsAt(xz);
    float rain = max(sweepAt(SweepRain, xz), fr.x), thunder = max(sweepAt(SweepStorm, xz), fr.y);
    s.rain = rain;
    s.thunder = thunder;
    s.coverage = clamp(w.r * mix(0.65, 1.2, Cond.x) + 0.08 + fr.z * 0.45 + rain * 0.35 + thunder * 0.2 + Debug.z, 0.0, 1.0);
    s.darkness = clamp(w.g + rain * 0.35 + thunder * 0.3, 0.0, 0.95);
    vec4 g = texture(TerrainSampler, uv) * 1024.0;
    // heights go by how they look, not by metres: the world is stretched four times upward (5 m a block up, 20 across),
    // so a real 1.5 km base would look like cirrus. 130-230 blocks over the valley floor reads like a cumulus base;
    // rain brings it down by 20. Over high ground it keeps to the area's floor, so the high peaks stand up into it
    // the floor it keeps to is the region's, smoothed over some 2 km: a real base lies nearly level across a region
    s.base = floors.x * 1024.0 + 250.0 + w.b * 100.0 - rain * 20.0;
    // a covered sky always has some depth of deck, so a thin one can't thin to nothing and open a slot
    // the top keeps to the lie of the land over some 4 km, so a deck's top stays nearly level over valleys
    float broadBase = floors.y * 1024.0 + 250.0 + w.b * 100.0 - rain * 20.0;
    s.broad = broadBase;
    s.top = max(s.base, broadBase) + max(w.a * 300.0, 140.0 * smoothstep(0.3, 0.7, s.coverage)) + thunder * 160.0;
    s.tint = t.rgb;
    s.haze = t.a;
    s.mist = e.r;
    s.caps = e.g * 2.0;
    s.ash = e.b;
    s.peak = e.a > 0.0 ? 200.0 + e.a * 600.0 : 0.0;
    // the Reek: its own canopy over Mordor, spilling past the ranges (further west, downwind) and clear over Nurn. Its
    // base and top replace the region's where it lies, easing in with its density
    vec4 rk = texture(ReekSampler, uv);
    if (rk.r > 0.002) {
        float k = smoothstep(0.0, 0.3, rk.r);
        s.base = mix(s.base, rk.g * 1280.0, k);
        s.broad = mix(s.broad, rk.g * 1280.0, k);
        s.top = mix(s.top, max(rk.b * 1280.0, rk.g * 1280.0 + 120.0), k);
        s.ash = max(s.ash, rk.r);
        s.coverage = max(s.coverage, rk.r);
        s.darkness = max(s.darkness, 0.85 * rk.r);
        s.tint = mix(s.tint, vec3(0.55, 0.45, 0.4), rk.r);
    }
    s.ground = g.r;
    s.floorY = g.g;
    s.summit = g.b;
    // the id is read unfiltered: blended between two summits it would be neither's
    ivec2 ts = textureSize(TerrainSampler, 0);
    s.summitId = texelFetch(TerrainSampler, clamp(ivec2(floor(uv * vec2(ts))), ivec2(0), ts - 1), 0).a;
    return s;
}

// how near the underside of the main layer a height is: 1 at the base, 0 at the top
float under(float y, Sky s) {
    return 1.0 - clamp((y - s.base) / max(s.top - s.base, 1.0), 0.0, 1.0);
}

// the main layer's plan view at a point, read once per step and reused by its light samples:
//  x: how far inside a cloud (0 at its edge, 1 at its heart), y: stratiform share (0 heaped cumulus, 1 a flat deck)
// cloud sizes vary by region (some skies of small fair-weather puffs, others of big heaps), and the cells are
// stretched a little along the wind, so cumulus leans into streets (see streetHeadings)
// the plan view is smooth noise made here rather than the cellular atlas, whose cells meet in straight creases
float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vnoise(vec2 p) {
    vec2 i = floor(p), f = p - i;
    vec2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float a = hash12(i), b = hash12(i + vec2(1.0, 0.0)), c = hash12(i + vec2(0.0, 1.0)), d = hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// four octaves, each turned and scaled; spread back out to the atlas's range, as the cover thresholds expect
float planNoise(vec2 p, float seed) {
    float v = 0.0, amp = 0.5;
    p += seed * 71.3;
    for (int o = 0; o < 4; o++) {
        v += amp * vnoise(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 17.7;
        amp *= 0.5;
    }
    return clamp((v / 0.9375 - 0.5) * 1.9 + 0.5, 0.0, 1.0);
}

// cumulus streets and cirrus fibres lie along the way the wind blows (Lod.yz). Turning the noise smoothly with the
// wind would swing far clouds across the sky, so the stretch takes the nearest of sixteen fixed headings and
// cross-fades to the next only within ~3 degrees of halfway between them. x, y: the two headings, z: the second's share
vec3 streetHeadings() {
    float h = atan(Lod.z, Lod.y) / 0.39269908;
    float k0 = floor(h + 0.5), off = h - k0;
    return vec3(k0, k0 + (off < 0.0 ? -1.0 : 1.0), smoothstep(0.36, 0.5, abs(off)) * 0.5);
}

// a point in a heading's frame: x along it, y across
vec2 streetFrame(vec2 p, float k) {
    float a = k * 0.39269908, c = cos(a), s = sin(a);
    return vec2(c * p.x + s * p.y, -s * p.x + c * p.y);
}

// the same for the noise that carves the deck, whose cells meet in flat planes
float softNoise(vec3 q) {
    return (cnoise3(q + vec3(0.05, 0.0, 0.0)).r + cnoise3(q + vec3(-0.025, 0.02, 0.043)).r
            + cnoise3(q + vec3(-0.025, -0.02, -0.043)).r) / 3.0;
}

vec2 cloudField(vec2 xz, Sky s) {
    vec3 sh = streetHeadings();
    vec2 wq = streetFrame(xz, sh.x) * vec2(0.8, 1.0);
    // the regions: small or big heaps, broken stratocumulus
    vec2 region = vec2(planNoise(xz / 6000.0, 0.17), planNoise(xz / 6000.0, 0.67));
    float big = planNoise(wq / 2800.0, 0.41);
    float small = planNoise(wq / 950.0, 0.83);
    if (sh.z > 0.001) {
        vec2 wq1 = streetFrame(xz, sh.y) * vec2(0.8, 1.0);
        big = mix(big, planNoise(wq1 / 2800.0, 0.41), sh.z);
        small = mix(small, planNoise(wq1 / 950.0, 0.83), sh.z);
    }
    float cell = mix(small, big, smoothstep(0.35, 0.65, region.r));
    // regional cover holds fully only in rain and storm; clear days thin it
    float wet = clamp(s.rain + s.thunder, 0.0, 1.0);
    float cov = mix(s.coverage * 0.5, min(1.0, s.coverage * 1.15), wet);
    // heavy cover and rain flatten the heaps into a deck; some regions lean to broken stratocumulus of their own
    float strat = clamp(smoothstep(0.55, 0.9, cov) + wet * 0.5 + smoothstep(0.55, 0.85, region.g) * 0.35, 0.0, 1.0);
    if (int(Debug.x + 0.5) == 1) strat = 0.0;
    if (int(Debug.x + 0.5) == 2) strat = 1.0;
    cell = mix(cell, 1.0, strat * 0.55);
    // a cloud's heart is solid however sparse the sky (few clouds, not faint ones), and the rise from edge to heart
    // keeps a fixed width of the noise so a low cover still gives rounded clouds
    float c = clamp((cell - (1.0 - cov)) / 0.32, 0.0, 1.0);
    // a wide edge band, so decks soften toward their edges
    return vec2(smoothstep(0.0, 0.7, c), strat);
}

// /meclouds solo: 1 cumulus, 2 stratus, 3 mid deck, 4 cirrus, 5 storm, 6 caps and banners, 7 belts, 8 mist
// /meclouds off: bit 1 sun light samples, 2 moon light samples, 4 summit caps, banners and belts, 8 cirrus, 16 the speed-ups off (far rays, pre-smoothed sky)
bool partOff(int bit) {
    return (int(Debug.w + 0.5) & bit) != 0;
}

bool shown(int k) {
    if ((k == 6 || k == 7) && partOff(4)) return false;
    if (k == 4 && partOff(8)) return false;
    int solo = int(Debug.x + 0.5);
    return solo == 0 || solo == k;
}

// density of the main layer, caps and mist at a point
// Orodruin's plume: black smoke boiling up from the lava, filling the crater's mouth, bending downwind above the rim
// and spreading into a head that feeds the Reek; it swells while the mountain surges. It rolls up in rounded puffs, a
// finer layer of puffs on the big ones near the eye. The lava's heat keeps the lower crater clear: the smoke thins
// with depth below the rim to a faint haze at the lava (same shares as AshFall.craterClear)
float plumeAt(vec3 p, bool fine) {
    if (Volcano.z <= 0.0) return 0.0;
    float lava = mod(Volcano.z, 1024.0);
    float mouth = max(floor(Volcano.z / 1024.0), 16.0);
    float rim = floor(Volcano.w);
    float surge = fract(Volcano.w);
    float H = p.y - rim;
    float top = 430.0 + 90.0 * surge;
    if (p.y < lava || H > top + 40.0) return 0.0;
    vec2 c = Camera.xz + Volcano.xy + Lod.yz * (pow(max(H, 0.0), 1.35) * 0.25);
    vec2 off = p.xz - c;
    float hn = clamp(H / top, 0.0, 1.0);
    float head = smoothstep(0.68, 0.92, hn);
    // in the crater the column widens from the lava to most of the mouth, above it widens on as it climbs
    float inCrater = clamp((p.y - lava) / max(rim - lava, 1.0), 0.0, 1.0);
    float r = H < 0.0 ? mouth * mix(0.35, 0.8, inCrater) : mix(mouth * 0.8 + H * 0.16, 520.0 + 220.0 * surge, head);
    // the smoke boils upward: its noise rises with time, and the column bulges in rolls that climb with it
    vec3 qq = vec3(off.x, p.y - Ambient.w * 6.0, off.y);
    r *= 1.0 + 0.14 * sin(qq.y / 38.0);
    if (dot(off, off) > r * r * 2.6) return 0.0;
    vec4 n = cnoise3(qq / 150.0 + vec3(0.21));
    // round worley cells push the edge out into cauliflower lobes
    float dist = length(off) / r * (1.25 - 0.55 * (n.g * 0.65 + n.b * 0.35) - 0.15 * n.r);
    if (fine && dist > 0.35 && dist < 1.25) {
        // smaller puffs on the big ones, warped by the coarse noise so they churn as they rise
        vec4 f = cnoise3(qq / 52.0 + n.rgb * 0.35 + vec3(0.63, 0.0, 0.11));
        dist *= 1.12 - 0.24 * (f.g * 0.6 + f.b * 0.4);
    }
    float body = 1.0 - smoothstep(0.6, 1.0, dist);
    float cap = 1.0 - smoothstep(0.88, 1.0, hn);
    float heat = mix(1.0, 0.05, smoothstep(0.15, 0.75, 1.0 - inCrater));
    return body * cap * heat * mix(0.9, 1.4, surge) * (0.7 + 0.6 * n.r);
}

float density(vec3 p, Sky s, bool detail, vec2 field) {
    float d = 0.0;
    vec3 q = vec3(p.x + WIND.x, p.y, p.z + WIND.y);
    float c = field.x, strat = field.y;
    // heaped clouds grow taller than the profile's own thickness, the more so at their hearts; storms tower
    // some heaps tower and others stay low, cloud by cloud
    float tower = mix(0.5, 1.3, cnoise3(vec3(q.x, 0.0, q.z) / 2200.0 + vec3(0.13)).r);
    float tall = (1.0 - strat) * (0.5 + 0.5 * c) * tower;
    // measured from the broad base, so heaps over a valley grow as tall as their neighbours
    float thick = s.top - s.broad;
    // fair-weather heaps stay wider than they are tall; rain lets them grow on toward towers
    float top = s.top + tall * max(mix(300.0, 500.0, clamp(s.rain + s.thunder, 0.0, 1.0)) - thick, 0.0) + s.thunder * 600.0 * (1.0 - strat * 0.5);
    if ((shown(1) || shown(2) || shown(5)) && c > 0.0 && p.y > s.base && p.y < top) {
        float h = (p.y - s.base) / (top - s.base);
        // a storm cloud spreads into an anvil at its top
        c = max(c, s.thunder * smoothstep(0.7, 0.9, h) * smoothstep(0.1, 0.5, c) * 0.9);
        // a flat, sharp base; the height a cloud reaches falls off toward its edge, so heaps are domed and decks thin
        // small clouds never reach a high heart, so they stay thin; wide ones build tall in the middle and taper out
        float capH = mix(mix(0.08, 1.0, pow(c, 2.4)) * min(tower, 1.0), mix(0.18, 0.4, c), strat);
        // rain and storm decks are thick, with a soft, ragged underside
        float wetDeck = clamp(s.rain + s.thunder, 0.0, 1.0);
        // toward its edge a deck thins from both sides, top falling and underside lifting
        float edge = smoothstep(0.0, 0.6, c);
        capH = mix(capH * mix(0.3, 1.0, edge), mix(0.12, 1.0, edge), wetDeck);
        float lift = (1.0 - edge) * mix(0.3, 0.35, wetDeck);
        // a cloud's top is measured from the broad base, so a base dipping over a valley doesn't sink the top with it
        float hTop = clamp((p.y - s.broad) / max(top - s.broad, 1.0), 0.0, 1.0);
        // lumpy tops: each heap swells and dips into billows, a deck only gently
        float lumps = cnoise3(q / 760.0 + vec3(0.29)).r * 0.6 + cnoise3(q / 290.0 + vec3(0.71, 0.0, 0.43)).r * 0.4;
        capH *= mix(1.0, mix(0.55, 1.35, lumps), 1.0 - strat * 0.4);
        // a ragged underside: the base sags and lifts in shallow lobes, never one flat skin
        float sag = cnoise3(q / 340.0 + vec3(0.47, 0.0, 0.83)).g;
        lift = max(0.0, lift + (sag - 0.45) * mix(0.16, 0.1, strat));
        float shape = smoothstep(lift, lift + mix(0.1, 0.3, wetDeck), h) * (1.0 - smoothstep(capH * 0.5, capH, hTop));
        if (s.ash > 0.5) {
            // the Reek churns: its top heaves in slow billows and its underside hangs in tongues of smoke, always moving
            vec4 ch = cnoise3(q / 820.0 + vec3(0.17, Ambient.w * 0.0025, 0.53));
            float lo = 0.04 + 0.3 * smoothstep(0.35, 0.8, ch.g);
            float hi = 0.55 + 0.45 * ch.r;
            shape = smoothstep(lo, lo + 0.12, h) * (1.0 - smoothstep(hi - 0.25, hi, h));
        }
        float nr = softNoise(q / 2520.0);
        // the cut-off between cloud and air rises through a heap's upper part, so it rounds into a dome over a flat
        // base and upright lower sides. Decks, rain decks and squall lines stay sheer
        float profile = c * shape - smoothstep(0.3, 1.0, hTop) * 0.55 * (1.0 - strat * 0.8) * (1.0 - wetDeck);
        float base = clamp(remap(profile, 1.0 - nr * 0.9, 1.0, 0.0, 1.0), 0.0, 1.0);
        if (s.ash > 0.5) {
            // rolling billows a few hundred blocks across, turning over as they drift
            float bl = cnoise3(q / 300.0 + vec3(0.41, Ambient.w * 0.004, 0.93)).b;
            base = max(base, (0.4 + 0.35 * nr + 0.35 * bl) * shape * s.ash * c);
        }
        if (detail && base > 0.0) {
            vec4 dn = cnoise3(q / 630.0 + vec3(0.0, Ambient.w * 0.002, 0.0));
            float erosion = dn.g * 0.625 + dn.b * 0.25 + dn.a * 0.125;
            // wispy, torn edges low down; round cauliflower billows up top
            float er = mix(1.0 - erosion, erosion, smoothstep(0.1, 0.6, h));
            // a finer octave on top, so the rims and sides break into small puffs and rags rather than one smooth skin
            vec4 fn = cnoise3(q / 230.0 + vec3(0.61, Ambient.w * 0.003, 0.17));
            float fine = fn.g * 0.6 + fn.b * 0.4;
            er = mix(er, mix(1.0 - fine, fine, smoothstep(0.1, 0.6, h)), 0.5);
            // the underside frays more than the body, into tatters and hanging wisps
            float low = 1.0 - smoothstep(0.05, 0.3, h);
            base = remap(base, er * mix(0.8, 0.5, strat) * (1.0 + low * 0.45), 1.0, 0.0, 1.0);
        }
        d = max(d, base);
    }
    // a cap clings to a real summit and comes and goes. Each summit has its own slow turn of being capped, a third
    // of the time, so most peaks stand clear at any moment
    if (shown(6) && s.caps > 0.0 && Effects.y > 0.0 && s.summit > 250.0) {
        float lo = s.summit - 130.0, hi = s.summit + 45.0;
        if (p.y > lo && p.y < hi) {
            // each summit keeps its own turn (its id comes from the texel of its top); 2500 s divides the clock's wrap
            float on = capTurn((p.xz - Map.xy) / Map.z);
            // only over ground that itself rises near the summit, so the cap hugs the top instead of roofing the massif
            float near = smoothstep(s.summit - 260.0, s.summit - 60.0, s.ground);
            float h = (p.y - lo) / (hi - lo);
            vec4 n = cnoise3(q / 900.0 + vec3(0.37));
            // a storm builds the cap into a solid shroud on the summit, seen from far off before you walk into its whiteout
            float capWeather = mix(0.6, 1.3, clamp(s.rain + s.thunder, 0.0, 1.0));
            float cap = remap(n.r, 1.0 - 0.75 * s.caps * Effects.y * capWeather, 1.0, 0.0, 1.0) * smoothstep(0.0, 0.25, h) * smoothstep(1.0, 0.5, h);
            d = max(d, cap * on * near);
        }
        // a banner trails off the lee side: cloud below a summit's top that lies upwind
        vec2 down = Lod.yz;
        for (int k = 1; k <= 2; k++) {
            float dist = 180.0 * float(k);
            vec2 up = p.xz - down * dist;
            vec2 uvu = (up - Map.xy) / Map.z;
            vec4 gu = texture(TerrainSampler, uvu) * 1024.0;
            float top = gu.b;
            if (top < 300.0 || p.y > top - 15.0 || p.y < top - 170.0) continue;
            float onU = capTurn(uvu);
            float hb = (top - p.y) / 170.0;
            vec4 nb = cnoise3(vec3(q.x / 300.0, q.y / 90.0, q.z / 300.0) + vec3(0.11));
            float banner = remap(nb.r, 0.45, 1.0, 0.0, 1.0) * smoothstep(0.0, 0.2, hb) * smoothstep(1.0, 0.5, hb)
                    * smoothstep(gu.b - 220.0, gu.b - 60.0, gu.r) * (1.0 - 0.35 * float(k - 1)) * onU;
            d = max(d, banner * s.caps * 0.5 * Effects.y);
        }
    }
    // torn cloud belts across the mid-slopes: a level band halfway up the range where the mountainside rises through
    // it, so the peaks stand clear above
    if (shown(7) && s.caps > 0.0 && s.summit - s.floorY > 150.0) {
        float beltY = clamp(mix(s.floorY, s.summit, 0.5), 290.0, 470.0);
        float hv = 1.0 - abs(p.y - beltY) / 35.0;
        if (hv > 0.0 && beltY < s.summit - 60.0) {
            float through = 1.0 - smoothstep(60.0, 220.0, abs(s.ground - beltY));
            vec4 n = cnoise3(vec3(q.x / 504.0, p.y / 400.0, q.z / 504.0) + vec3(0.53));
            float wet = clamp(s.rain + s.thunder, 0.0, 1.0);
            float belt = remap(n.r, 1.0 - (0.32 + 0.3 * wet) * min(1.0, s.caps), 1.0, 0.0, 1.0);
            d = max(d, belt * smoothstep(0.0, 0.5, hv) * through * 0.6);
        }
    }
    // a storm's shelf: a dark, layered wedge hanging below the base along the edge of the cell, its tiers lit and
    // shadowed in bands like the striations under a real thunderhead
    if (shown(5) && s.thunder > 0.05 && c > 0.02 && c < 0.6 && p.y < s.base && p.y > s.base - 90.0) {
        float hb = (s.base - p.y) / 90.0;
        float edge = smoothstep(0.02, 0.15, c) * (1.0 - smoothstep(0.35, 0.6, c));
        // nearly as coarse up and down as across, so the tiers don't split into thin stacked sheets
        vec4 n = cnoise3(vec3(q.x / 840.0, p.y / 420.0, q.z / 840.0) + vec3(0.19));
        // the tiers show only from afar, as on a real shelf cloud, and soften out inside ~2500 blocks
        float tierK = smoothstep(900.0, 2500.0, length(p.xz - Camera.xz));
        float tiers = 1.0 - tierK * 0.25 * (1.0 - sin(p.y / 7.0 + n.g * 9.0)) * 0.5 - (1.0 - tierK) * 0.06;
        float wedge = 1.0 - smoothstep(0.2 + 0.6 * (1.0 - edge), 1.0, hb);
        d = max(d, remap(n.r, 0.35, 1.0, 0.0, 1.0) * tiers * wedge * edge * s.thunder * 0.8);
    }
    // a mid-level deck: rows of small altocumulus puffs, in places run together into a thin grey sheet, so the sky
    // has a second storey over the heaps
    if (shown(3) && p.y > 560.0 && p.y < 615.0) {
        float h = (p.y - 560.0) / 55.0;
        float wet = clamp(s.rain + s.thunder, 0.0, 1.0);
        float presence = smoothstep(0.4, 0.7, cnoise3(vec3(q.xz / 16800.0, 0.93)).r);
        float cov = clamp(s.coverage * 0.9 + wet * 0.35 - 0.45, 0.0, 1.0) * presence;   // cloudy days and ahead of weather only
        if (cov > 0.0) {
            vec4 rows = cnoise3(vec3(q.x / 2520.0, 0.61, q.z / 2520.0));
            vec4 puff = cnoise3(q / 420.0);
            float sheet = smoothstep(0.6, 0.9, cov);
            float m = mix(puff.r * (0.6 + 0.4 * rows.r), 0.5 + 0.5 * rows.r, sheet);
            float shape = smoothstep(0.0, 0.25, h) * (1.0 - smoothstep(0.6, 1.0, h));
            d = max(d, remap(m, 1.0 - cov, 1.0, 0.0, 1.0) * shape * 0.5);
        }
    }
    // mist lying on each valley's own floor, high dales too
    if (shown(8) && s.mist > 0.0 && Effects.x > 0.0 && p.y > s.floorY - 4.0 && p.y < s.floorY + 44.0) {
        float h = (p.y - s.floorY + 4.0) / 48.0;
        vec4 n = cnoise3(q / 700.0 + vec3(0.71));
        // thickest a little above the ground, not on it, since where the ray stops at far land its depth is only known
        // to a few blocks
        float mist = remap(n.r, 1.0 - s.mist * Effects.x * 0.8, 1.0, 0.0, 1.0) * smoothstep(0.0, 0.25, h) * (1.0 - h) * 0.45;
        // mist lies in the valleys near by; seen along thousands of blocks it would bury every distant range
        mist *= 1.0 - smoothstep(800.0, 3000.0, length(p.xz - Camera.xz));
        d = max(d, mist);
    }
    d = max(d, plumeAt(p, detail));
    return max(d, 0.0);
}

float hg(float c, float g) {
    float g2 = g * g;
    return (1.0 - g2) / (4.0 * 3.14159 * pow(1.0 + g2 - 2.0 * g * c, 1.5));
}

// cirrus fibres in a heading's frame (x along the wind)
float cirrusFibres(vec2 w) {
    float bend = cnoise3(vec3(w / 2520.0, 0.53)).r - 0.5;
    vec2 q = vec2(w.x / 2100.0, (w.y + bend * 900.0) / 630.0);
    return cnoise3(vec3(q, 0.77)).r * 0.7 + cnoise3(vec3(q * 3.0, 0.19)).r * 0.3;
}

// cirrus: one thin sheet about 6 km up (y 1200-1500, true to the world's scale; far above every peak), drawn flat:
// fine fibres combed out along the wind with hooked tails, too fine for the volume's steps. Patches only, a few
// regions at a time, and thickening ahead of a front. Returns premultiplied colour and opacity
vec4 cirrusAt(vec3 o, vec3 d, float sceneDist) {
    vec4 rg = cnoise3(vec3((o.xz + WIND) / 16800.0, 0.37));
    float cy = 1150.0 + 400.0 * rg.g;
    if (d.y < 1e-3) return vec4(0.0);
    float t = (cy - o.y) / d.y;
    if (t <= 0.0 || t > sceneDist) return vec4(0.0);
    vec3 p = o + d * t;
    vec2 w = p.xz + WIND;
    float patchN = cnoise3(vec3(w / 16800.0, 0.21)).r;
    vec3 fr = frontsAt(p.xz);
    float wet = clamp(max(sweepAt(SweepRain, p.xz) + sweepAt(SweepStorm, p.xz), fr.z), 0.0, 1.0);
    float amount = smoothstep(0.55, 0.8, patchN + 0.2 * wet) * 0.75;
    if (amount <= 0.0) return vec4(0.0);
    // fibres a few km long streaked along the wind, bent by a slower noise into hooks and mares' tails
    vec3 sh = streetHeadings();
    float fib = cirrusFibres(streetFrame(w, sh.x));
    if (sh.z > 0.001) fib = mix(fib, cirrusFibres(streetFrame(w, sh.y)), sh.z);
    float c = clamp(remap(fib, 1.0 - amount * 0.8, 1.0, 0.0, 1.0), 0.0, 1.0);
    // fine fibres alias into rays toward the horizon: they thin out with distance
    c *= 1.0 - smoothstep(4000.0, 12000.0, t);
    Sky s = skyAt(p.xz);
    c *= 1.0 - s.ash;
    if (c < 0.01) return vec4(0.0);
    vec3 L = normalize(SunDir.xyz);
    float ph = hg(dot(d, L), 0.6);
    vec3 lit = (SunColor.rgb * SunColor.w * sunFade() * (ph * 2.0 + 0.7) + skyLight()) * s.tint;
    // the high fibres hold the sunset longest: gold to crimson toward the sun, pink to mauve away from it, well after
    // the lower clouds have gone grey
    float y = (SunDir.w - 0.3) / 3.0;
    float glow = smoothstep(0.2, 0.03, y) * smoothstep(-0.1, -0.05, y);
    vec3 sv = y > -0.05 ? L : -L;
    float f = dot(normalize(d.xz + vec2(1e-5)), normalize(sv.xz + vec2(1e-5)));
    vec3 near = mix(vec3(1.0, 0.62, 0.3), vec3(0.9, 0.22, 0.2), smoothstep(0.03, -0.06, y));
    vec3 far = mix(vec3(1.0, 0.55, 0.62), vec3(0.62, 0.32, 0.66), smoothstep(0.0, -0.08, y));
    lit += mix(far, near, smoothstep(-0.3, 0.8, f)) * glow * (0.5 + 0.6 * max(f, 0.0)) * s.tint;
        float a = c * 0.22;
    return vec4(lit * a, a);
}

void main() {
    // a quarter-size march samples the one pixel of its 2x2 block whose turn it is
    vec2 uv = texCoord + vec2(SweepRain.w, SweepStorm.w);
    float depth = texture(DepthSampler, uv).r;
    vec2 xy = uv * 2.0 - 1.0;
    // the direction between two points on the pixel's own ray: bobbing and the hurt shake move the eye off the origin,
    // so a direction from the origin to one near point swings wildly
    vec4 nearP = InvViewProj * vec4(xy, -1.0, 1.0);
    vec4 farP = InvViewProj * vec4(xy, 0.999, 1.0);
    vec3 dir = normalize(farP.xyz / farP.w - nearP.xyz / nearP.w);
    float sceneDist = 1e9;
    if (depth < 1.0) {
        vec4 hit = InvViewProj * vec4(xy, depth * 2.0 - 1.0, 1.0);
        sceneDist = length(hit.xyz / hit.w);
    } else if (Lod.x > 0.5) {
        // open sky in the world's depth may still be far land: the long views keep their own depth
        float lodDepth = texture(LodDepthSampler, uv).r;
        if (lodDepth < 1.0) {
            vec4 hit = LodInvViewProj * vec4(xy, lodDepth * 2.0 - 1.0, 1.0);
            sceneDist = length(hit.xyz / hit.w);
        }
    }
    vec3 origin = Camera.xyz;

    // the slab every effect lives in
    vec4 cirrus = Effects.w > 0.5 && shown(4) ? cirrusAt(origin, dir, sceneDist) : vec4(0.0);
    float lowY = Effects.x > 0.0 ? 56.0 : max(Wind.w, Cond.y) > 0.05 ? 80.0 : 180.0;
    float highY = max(Wind.w, Cond.y) > 0.05 ? 1450.0 : 905.0;
    // the Reek's slab is taller than any other: a ray that meets it, here or out along its way, reaches up to its top
    for (int k = 0; k < 5; k++) {
        vec2 probe = origin.xz + normalize(dir.xz + vec2(1e-5)) * (float(k) * 4000.0);
        vec4 rk = texture(ReekSampler, (probe - Map.xy) / Map.z);
        if (rk.r > 0.05) highY = max(highY, rk.b * 1280.0 + 100.0);
    }
    // and rays passing near Orodruin reach up to the head of its plume
    if (Volcano.z > 0.0 && dot(Volcano.xy, Volcano.xy) < 6000.0 * 6000.0) {
        vec2 along = normalize(dir.xz + vec2(1e-5));
        float offAxis = length(Volcano.xy - along * max(dot(Volcano.xy, along), 0.0));
        if (offAxis < 900.0) highY = max(highY, floor(Volcano.w) + 760.0);
    }
    // near Orodruin the plume reaches down into the crater to the lava: the slab goes down to it for rays passing over
    // the crater only, so the plain around doesn't pay for it
    if (Volcano.z > 0.0 && dot(Volcano.xy, Volcano.xy) < 4000.0 * 4000.0) {
        vec2 across = normalize(dir.xz + vec2(1e-5));
        float miss = length(Volcano.xy - across * max(dot(Volcano.xy, across), 0.0));
        if (miss < floor(Volcano.z / 1024.0) * 1.3 + 20.0) lowY = min(lowY, mod(Volcano.z, 1024.0));
    }
    float t0, t1;
    if (abs(dir.y) < 1e-4) {
        t0 = 0.0;
        t1 = origin.y < lowY || origin.y > highY ? -1.0 : Camera.w;
    } else {
        float ta = (lowY - origin.y) / dir.y, tb = (highY - origin.y) / dir.y;
        t0 = max(0.0, min(ta, tb));
        t1 = max(ta, tb);
    }
    t1 = min(t1, min(sceneDist, Camera.w));

    float steps = Map.w;
    // a ray that ends early keeps the same steps per doubling of distance as a full one, not the whole budget
    if (t1 < Camera.w && !partOff(16)) steps = max(24.0, ceil(steps * clamp(log(max(t1, 8.0) / max(t0, 4.0)) / log(Camera.w / max(t0, 4.0)), 0.0, 1.0)));
    // steps grow with distance (short near the eye, long far off) so near clouds are not sliced into layers;
    // the start is offset per pixel by white noise, which reads as fine grain instead of stripes or a dot grid
    float tStart = max(t0, 4.0);
    float ratio = pow(max(t1 / tStart, 1.0001), 1.0 / steps);
    // the start jitters by a full step so pixels sample at different distances and far decks don't slice into
    // shelves; it moves on every frame by the golden ratio and the resolve pass averages the grain out
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))) + Lod.w);
    // plain white noise per pixel and frame, for where a ray enters the cloud base, where the structured jitter above
    // would line neighbouring rays up into stripes
    float hashW = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233)) + Lod.w * 17.0) * 43758.5453);
    // far depth is coarse (blocks at a few thousand out); the ray's end is jittered across that error so the resolve
    // averages it
    if (t1 < Camera.w) t1 = max(t0, t1 + (jitter - 0.5) * t1 * t1 * 2.0e-6);
    // no step is longer than MAX_STEP, so far decks are sampled finely enough not to slice...
    const float MAX_STEP = 240.0;
    float t = tStart * pow(ratio, jitter);
    float stepLen = min(t * (ratio - 1.0), MAX_STEP);

    vec3 light = normalize(SunDir.xyz);
    float cosTheta = dot(dir, light);
    float phase = mix(hg(cosTheta, 0.6), hg(cosTheta, -0.2), 0.3);
    bool detail = Effects.z > 0.5;

    // sun height from the daylight ramp (Java: clamp(sunY * 3 + 0.3)); the light swaps to the moon after sunset, so
    // the sun's bearing is the light's own before and its opposite after
    float sunY = (SunDir.w - 0.3) / 3.0;
    float golden = smoothstep(0.23, 0.04, sunY) * smoothstep(-0.1, -0.03, sunY);
    // the true sun, also after Java has swapped the light for the moon at sunY -0.05, so the glow stays on the sun's side
    vec3 sunVec = sunY > -0.05 ? light : -light;
    float facing = dot(normalize(dir.xz + vec2(1e-5)), normalize(sunVec.xz + vec2(1e-5)));
    float toward = 0.35 + 0.65 * pow(max(facing, 0.0), 2.0);
    // the low sun's light reddens as its path through the air lengthens: white gold, then orange, then red
    vec3 directCol = mix(vec3(1.0, 0.82, 0.55), vec3(1.0, 0.52, 0.22), smoothstep(0.16, 0.05, sunY));
    directCol = mix(directCol, vec3(0.93, 0.27, 0.16), smoothstep(0.04, -0.04, sunY));
    // away from the sun that light mixes with the blue sky: salmon and rose, then mauve once the sun is down
    vec3 awayCol = mix(vec3(1.0, 0.6, 0.55), vec3(0.95, 0.46, 0.62), smoothstep(0.1, 0.0, sunY));
    // the last of the afterglow goes slate blue-violet, not magenta: the decks read as a purple wash on the horizon
    awayCol = mix(awayCol, vec3(0.46, 0.42, 0.66), smoothstep(-0.01, -0.07, sunY));
    vec3 duskCol = mix(awayCol, directCol, smoothstep(-0.3, 0.8, facing));
    // the earth's shadow climbs through the layers after sunset: low clouds go grey first, the high veil keeps its
    // colour longest
    float shadowLine = 9000.0 * max(-sunY, 0.0) - 100.0;
    // under a full overcast or a storm the low sun never reaches the deck's underside: the colours stay for whoever
    // stands above the cloud
    Sky here = skyAt(origin.xz);
    float overcast = max(smoothstep(0.8, 0.97, here.coverage), clamp(here.rain + here.thunder, 0.0, 1.0));
    float beneath = 1.0 - smoothstep(here.base, here.top, origin.y);
    float duskSeen = golden * (1.0 - overcast * beneath);
    // moonlight comes in only as the last of the twilight goes, so the two hand over without a dip or a flash
    // the moon rides opposite the sun: it starts silvering the tops as the sun goes down, slowly, and holds all night
    vec3 moonVec = -sunVec;
    float moonK = pow(smoothstep(0.03, -0.1, sunY), 1.5);
    float moonPhase = mix(hg(dot(dir, moonVec), 0.6), hg(dot(dir, moonVec), -0.2), 0.3);
    // the clouds' shaded forms come with the light: they grow in through sunrise and melt away through sunset, and at
    // night there are none
    float shadeK = smoothstep(-0.05, 0.12, sunY);
    // at night a cloud takes the sky's own glow, a soft shape against it rather than a black hole cut in the stars
    float nightK = 1.0 - smoothstep(-0.1, 0.08, sunY);
    // a fixed night-sky blue, not the fog colour, which the game tints toward the sunset by where the camera faces
    vec3 nightAmb = skyLight();
    vec3 color = vec3(0.0);
    float transmittance = 1.0;
    float seenAt = 0.0, seen = 0.0;
    // the last light reaching the cloud, reused once the ray is nearly solid and further samples can't show
    float lastShadow = 0.0, lastMoon = 0.0;
    for (int i = 0; i < 128; i++) {
        if (float(i) >= steps || t > t1 || transmittance < 0.02) break;
        // clouds are read in block columns across the ground, in the wind's frame so they drift with the cloud, never in
        // height. The column size doubles with distance; through the upper half of each doubling a pixel takes the coarser
        // size by chance, so the change fades in rather than drawing rings round the eye
        float voxL = max(0.0, log2(t / 800.0));
        float voxLevel = floor(voxL) + (fract(sin(float(i) * 7.31 + hashW * 91.7) * 43758.5453) < smoothstep(0.4, 1.0, fract(voxL)) ? 1.0 : 0.0);
        float vox = min(32.0, 8.0 * exp2(voxLevel));
        // each step is sampled at the pixel's own jittered point along it, not its start, so long steps don't band
        vec3 p = origin + dir * min(t + stepLen * jitter, t1);
        // the sky (base, top) is read where the ray really is, not per column, so a rising base doesn't terrace
        Sky s = skyAt(p.xz);
        p.xz = (floor((p.xz + WIND) / vox) + 0.5) * vox - WIND;
        // the plan view is only needed inside the main layer's reach
        vec2 field = p.y > s.base - (s.thunder > 0.05 ? 90.0 : 0.0) && p.y < s.top + 500.0 + 600.0 * s.thunder ? cloudField(p.xz + WIND, s) : vec2(0.0);
        // past a few km the fine detail is smaller than a pixel
        float d = density(p, s, detail && (t < 5000.0 || partOff(16)), field);
        if (d > 0.002) {
            float sigma = d * 0.05 * (1.0 + s.darkness);
            // a ray skimming along the deck runs through thousands of blocks of it and goes solid white; far off
            // the deck thins, so distant land and the feet of mountains still show through it as haze
            sigma *= mix(1.0, 0.2, smoothstep(2000.0, 9000.0, t));
            // light reaching this point through the cloud toward the sun
            float shadow = lastShadow;
            if ((shadeK > 0.01 || golden > 0.01) && !partOff(1) && (transmittance > 0.1 || partOff(16))) {
                // beyond 2 km two samples, each standing for two, look the same as four
                bool far = t > 2000.0 && !partOff(16);
                shadow = 0.0;
                for (int j = 1; j <= 4; j++) {
                    if (far && (j & 1) == 0) continue;
                    // the four distances slide with the pixel's jitter, which the frame blend averages, so cloud edges don't cast
                    // sharp copies of themselves toward the sun
                    float lj = float(j) - 0.7 + jitter + (far ? 0.5 : 0.0);
                    vec3 lp = p + sunVec * (lj * lj * 14.0);
                    shadow += density(lp, s, false, field) * (far ? 2.0 : 1.0);
                }
                lastShadow = shadow;
            }
            float rawT = exp(-shadow * 0.9 * (1.0 + s.darkness));
            float lightT = mix(1.0, rawT, shadeK);
            // by moonlight: silver tops and rims on the moon's side, dark blue bodies, like a cloud bank under a full moon
            float moonT = 1.0;
            if (moonK > 0.01 && !partOff(2)) {
                float ms = lastMoon;
                if (transmittance > 0.1 || partOff(16)) {
                    bool far = t > 2000.0 && !partOff(16);
                    ms = 0.0;
                    for (int j = 1; j <= 4; j++) {
                        if (far && (j & 1) == 0) continue;
                        float lj = float(j) - 0.7 + jitter + (far ? 0.5 : 0.0);
                        ms += density(p + moonVec * (lj * lj * 14.0), s, false, field) * (far ? 2.0 : 1.0);
                    }
                    lastMoon = ms;
                }
                moonT = exp(-ms * 1.1 * (1.0 + s.darkness));
            }
            float powder = 1.0 - exp(-sigma * 40.0);
            // the white sun steps back as the colours come in, so it doesn't wash them out
            vec3 sun = SunColor.rgb * SunColor.w * sunFade() * lightT * (phase * 3.0 + 0.35) * mix(1.0, powder, 0.5) * (1.0 - golden * 0.55);
            vec3 moon = vec3(0.70, 0.78, 1.0) * 0.6 * moonK * moonT * (moonPhase * 3.0 + 0.4) * mix(1.0, powder, 0.4)
                    * mix(0.5, 1.0, 1.0 - under(p.y, s));
            // the silver lining: thin rims between you and the moon glow bright, the cores stay dark
            float rim = pow(max(dot(dir, moonVec), 0.0), 6.0) * (1.0 - powder) * moonT;
            moon += vec3(0.80, 0.86, 1.0) * rim * 1.6 * moonK;
            // in the twilight the shaded cores take the blue of the sky above them
            vec3 amb = nightAmb * mix(vec3(1.0), vec3(0.82, 0.86, 1.18), golden * (1.0 - rawT)) * mix(0.55 + 0.45 * clamp((p.y - s.base) / max(s.top - s.base, 1.0), 0.0, 1.0), 1.0, nightK * 0.6);
            amb *= mix(1.0, mix(0.55, 1.0, moonT), moonK);
            // a moonlit night is blue-grey, never black: the bodies keep a cool floor of scattered moonlight
            amb = max(amb, vec3(0.045, 0.06, 0.11) * moonK * (0.6 + 0.4 * moonT));
            // the side toward the afterglow takes its warmth as well as the sky's blue
            amb += duskCol * 0.22 * duskSeen * toward;
            vec3 lit = (sun + moon + amb) * s.tint * (1.0 - s.darkness * mix(0.85, 0.5, nightK));
            // Mordor's ceiling is lit red from below near the fire
            // strongest toward Orodruin, a dull glow far from it
            float fireNear = Volcano.z > 0.0 ? 1.0 - smoothstep(2000.0, 20000.0, length(p.xz - Camera.xz - Volcano.xy)) : 0.0;
            lit += vec3(0.5, 0.12, 0.03) * s.ash * (1.0 - SunDir.w * 0.6) * clamp(1.0 - (p.y - s.base) / 120.0, 0.0, 1.0) * mix(0.35, 1.3, fireNear);
            // the plume is black smoke, darkest in its core, lit orange from beneath by the lava: full in the crater,
            // fading as it climbs above the rim, higher while the mountain surges. The light sinks into the puffs' edges
            float pd = plumeAt(p, detail && (t < 5000.0 || partOff(16)));
            if (pd > 0.0) {
                float share = clamp(pd / max(d, 1e-3), 0.0, 1.0);
                float surgeNow = fract(Volcano.w);
                float hp = clamp((p.y - floor(Volcano.w)) / (320.0 + 200.0 * surgeNow), 0.0, 1.0);
                float edge = 1.0 - smoothstep(0.35, 1.1, pd);
                vec3 glow = vec3(1.0, 0.26, 0.05) * (1.0 - hp) * (1.0 - hp) * (0.7 + 0.9 * surgeNow) * mix(0.45, 1.2, edge);
                lit = mix(lit, lit * mix(0.2, 0.08, smoothstep(0.4, 1.2, pd)) + glow, share);
            }
            // sunset: low sun lights the clouds from below, gold while it's up, rose just after it sets
            // thick cores take little of the low light while the edges and undersides catch it, so a heaped cloud
            // shows its colour on the rims and a blue-grey body, not one flat wash
            float litAlt = smoothstep(shadowLine - 90.0, shadowLine + 50.0, p.y);
            float duskK = duskSeen * litAlt * (1.0 - s.darkness * 0.6);
            lit += duskCol * duskK * 1.6 * toward * mix(0.55, 1.0, under(p.y, s)) * mix(0.4, 1.0, rawT);
            // the lining: thin edges seen toward the sun glow brightest
            lit += directCol * duskK * pow(max(facing, 0.0), 6.0) * (1.0 - powder) * rawT * 0.9;
            // the step that reaches the ground or the slab's end counts only up to it, so a thin layer's opacity doesn't jump
            // with every block the ground rises
            float stepT = exp(-sigma * min(stepLen, max(t1 - t, 0.0)));
            color += transmittance * (1.0 - stepT) * lit;
            seenAt += transmittance * (1.0 - stepT) * t;
            seen += transmittance * (1.0 - stepT);
            transmittance *= stepT;
        }
        t += stepLen;
        // ...unless the steps left could not reach the end of the slab, so far decks never drop out
        stepLen = max(min(t * (ratio - 1.0), MAX_STEP), (t1 - t) / max(1.0, steps - float(i) - 1.0));
        // through the thin layers (mid deck, veil, belts, shelf, valley mist) a ray looking down takes short steps,
        // or it skips through them and paints them in patches; later steps stretch to make the distance up
        vec3 np = origin + dir * t;
        float beltY = clamp(mix(s.floorY, s.summit, 0.5), 290.0, 470.0);
        // inside a heaped cloud the mid deck and veil are hidden, so they don't ask for fine steps there
        bool inMain = field.x > 0.02 && np.y > s.base && np.y < s.top + 500.0 + 600.0 * s.thunder;
        bool thin = (!inMain && ((np.y > 545.0 && np.y < 630.0) || (np.y > 850.0 && np.y < 915.0))) || (s.caps > 0.0 && abs(np.y - beltY) < 45.0)
                || (s.thunder > 0.05 && np.y < s.base + 10.0 && np.y > s.base - 100.0) || abs(np.y - s.base - 15.0) < 20.0 || (Effects.x > 0.0 && np.y < s.floorY + 60.0);
        if (thin) stepLen = min(stepLen, (Effects.x > 0.0 && np.y < s.floorY + 60.0 ? 8.0 : 20.0) / max(abs(dir.y), 0.05));
        // inside the main layer a step may climb only a few blocks, so a storm's thin flat deck is never stepped over
        if (inMain) stepLen = min(stepLen, 12.0 / max(abs(dir.y), 0.04));
        // the soft underside is only 30-45 blocks deep: through it a step climbs at most 4
        bool nearBase = field.x > 0.02 && np.y > s.base - 2.0 && np.y < s.base + 0.12 * (s.top - s.base);
        if (nearBase) stepLen = min(stepLen, 4.0 / max(abs(dir.y), 0.04));
        // through the base only, each step's length is shaken by white noise
        if (nearBase) stepLen *= 0.75 + 0.5 * fract(sin(float(i) * 12.9898 + hashW * 78.233) * 43758.5453);
        // a long step stops at the edge of a thin layer instead of jumping past it, plus a per-pixel jitter of a whole
        // short step which the resolve averages away, so the layer's opacity doesn't come in rings around the eye
        if (abs(dir.y) > 1e-3) {
            // the main layer's base too, since it rises over high ground
            float edgeY[9] = float[9](630.0, 545.0, 915.0, 850.0, beltY + 45.0, beltY - 45.0,
                    s.thunder > 0.05 ? s.base + 10.0 : -1e4, Effects.x > 0.0 ? s.floorY + 60.0 : -1e4, s.base);
            float pad = jitter * 20.0 / max(abs(dir.y), 0.05);
            float padBase = hashW * 5.0 / max(abs(dir.y), 0.05);
            for (int e = inMain ? 4 : 0; e < 9; e++) {
                float tt = (edgeY[e] - np.y) / dir.y;
                float pe = e == 8 ? padBase : pad;
                if (tt > 0.5 && tt + pe < stepLen) stepLen = tt + pe;
            }
        }
        // however fine the layers ask it to step, a ray keeps enough to reach its end with the steps it has left
        stepLen = max(stepLen, (t1 - t) / max(1.0, min(steps, 128.0) - float(i) - 1.0));
    }

    float alpha = 1.0 - transmittance;
    if (alpha < 0.003 && cirrus.a < 0.003) discard;
    vec3 rgb = color / max(alpha, 1e-4);
    // far clouds melt into the fog colour of the sky
    // by where the cloud actually is along the ray, not where the ray stops, so a cloud over far land fades the same
    // as one over open sky
    float dist = clamp(seenAt / max(seen, 1e-4) / Camera.w, 0.0, 1.0);
    // the deck thins into the air with distance, so its far edge is a soft haze at the horizon rather than a wall
    rgb = mix(rgb, FogColor.rgb, smoothstep(0.2, 0.8, dist) * 0.9);
    alpha *= 1.0 - smoothstep(0.3, 0.85, dist) * 0.9;
    // premultiplied, into the clouds' own buffer, the cirrus behind; the blur pass lays it over the frame
    fragColor = vec4(rgb * alpha + cirrus.rgb * (1.0 - alpha), alpha + cirrus.a * (1.0 - alpha));
}
