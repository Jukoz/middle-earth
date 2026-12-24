#version 330

// Half resolution: per pixel, how much sun reaches it (faces turned away, the sun's shadow maps with edges that
// soften with distance from the caster, and a short march toward the sun through the depth buffer for the small
// shadows a map misses), how open it is to the sky around it (AO), and how much block light the shadows of nearby
// torches and carried lights take (the blue channel).
// Only terrain tagged by terrain.fsh is touched: alpha below 128/255, low six bits the shade multiplier, bit 6 foliage.
uniform sampler2D DepthSampler;
uniform sampler2D SceneSampler;
uniform sampler2D Shadow0;
uniform sampler2D Shadow1;
uniform sampler2D Shadow2;
uniform sampler2D ShadowOld0;
uniform sampler2D ShadowOld1;
uniform sampler2D ShadowOld2;
uniform sampler2D Skyline;
uniform sampler2D SkylineOld;

layout(std140) uniform MeShadowContact {
    mat4 Proj;
    mat4 InvProj;
    vec4 Sun;      // view-space direction toward the sun (or moon), w: march steps (0: no sun to speak of)
    vec4 Params;   // x: AO on, y: reach scale, z: contact and AO fade-out distance
};

layout(std140) uniform MeShadowMaps {
    mat4 Cascade[3];      // view space to the cascade's clip space
    vec4 CascadeInfo[3];  // x: width in blocks, y: depth range in blocks, z: texel in blocks, w: 1 when drawn
    vec4 MapParams;       // x: cascades, y: penumbra growth per block of gap, z: filter taps, w: reach in blocks
    mat4 OldCascade[3];   // the same for the image each cascade is fading out
    vec4 Fade;            // per cascade how far the new image has come in, 1: no fade
};

// the land's skyline round the camera (TerrainHorizons): r, g the horizon angle east and west (0..90 degrees), b sky openness
layout(std140) uniform MeHorizonGrid {
    mat4 ToGrid;      // view space to the grid's texture space in x and z
    mat4 ToGridOld;   // the same for the grid fading out
    vec4 HSun;        // world direction toward the sun or moon, w: strength (0: off)
    vec4 HParams;     // x: how far the new grid has faded in, y: distance its shadows start at, z: AO weight, w: on
};

// torches, lanterns and carried lights (MeLightShadows): six depth faces each in one atlas, 3 by 2 faces a light
uniform sampler2D LightAtlas;
layout(std140) uniform MeLightShadows {
    mat4 LInvView;     // view space to world space round the camera
    vec4 LParams;      // x: lights, y: face size in texels, z, w: atlas size
    vec4 LParams2;     // x: screen-space march steps, y: map taps, z: furthest a light's reach goes from the camera, w: on
    vec4 LPos[12];     // where each light is, against the camera; w: its light level
    vec4 LMap[12];     // where its faces were drawn from; w: its atlas tile, -1 for none, -2 for a light that casts none
    vec4 LInfo[12];    // x: how far it has faded in, y: far plane, z: near plane
};

// debug views: 0 normal, 1 no skyline (far ridge shadows and valley shade),
// 2 no shadow maps, 3 no contact shadows or AO, 4 map coverage (dark: past the maps), 5 which map (lighter = nearer),
// 6 how squarely each pixel faces the sun from its depth-buffer normal (should hold still as the view tilts),
// 7 the light-source shadows alone
#define ME_DEBUG 0

in vec2 texCoord;
out vec4 fragColor;

ivec2 fullSize;

vec3 viewAt(ivec2 p) {
    float d = texelFetch(DepthSampler, p, 0).r;
    vec2 uv = (vec2(p) + 0.5) / vec2(fullSize);
    vec4 v = InvProj * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

// view-space z of the scene at a screen point, through the full inverse (the projection carries the view bob)
float sceneZ(vec2 uv) {
    vec4 ndc = vec4(uv * 2.0 - 1.0, textureLod(DepthSampler, uv, 0.0).r * 2.0 - 1.0, 1.0);
    vec4 row2 = vec4(InvProj[0][2], InvProj[1][2], InvProj[2][2], InvProj[3][2]);
    vec4 row3 = vec4(InvProj[0][3], InvProj[1][3], InvProj[2][3], InvProj[3][3]);
    return dot(row2, ndc) / dot(row3, ndc);
}

// grass and other cross-shaped plants, as tagged by terrain.fsh
bool plantAt(ivec2 q) {
    int t = int(texelFetch(SceneSampler, q, 0).a * 255.0 + 0.5);
    return t < 128 && t >= 64;
}

// maps 0-2 the cascades, 3-5 the images they replaced while those fade out
float tapMap(int i, vec2 uv) {
    if (i == 0) return textureLod(Shadow0, uv, 0.0).r;
    if (i == 1) return textureLod(Shadow1, uv, 0.0).r;
    if (i == 2) return textureLod(Shadow2, uv, 0.0).r;
    if (i == 3) return textureLod(ShadowOld0, uv, 0.0).r;
    if (i == 4) return textureLod(ShadowOld1, uv, 0.0).r;
    return textureLod(ShadowOld2, uv, 0.0).r;
}

vec2 disc(int k, int n, float spin) {
    float a = float(k) * 2.3999632 + spin;
    return sqrt((float(k) + 0.5) / float(n)) * vec2(cos(a), sin(a));
}

// further out a block step is a few pixels, and the steps up a slope at a low sun shaded each other in a fine light and
// dark hatch; there a receiver lets a rise of up to about this many blocks past (whole ridges still cast)
float stepBias = 0.0;

// one map's sun at a point. Blockers are found first; the filter then widens with the gap between them and the
// receiver, the sun being a disc: sharp where a wall meets the ground, soft under a high bough
float filtered(int m, vec3 lp, int c, float ndl, float spin, bool foliage) {
    vec2 uv = lp.xy * 0.5 + 0.5;
    float z = lp.z * 0.5 + 0.5;
    float width = CascadeInfo[c].x, range = CascadeInfo[c].y, texel = CascadeInfo[c].z;
    float bias = (0.04 + texel * 1.5 + (foliage ? 0.2 : 0.0) + stepBias) / range;

    float search = 1.5;
    float sum = 0.0, hits = 0.0;
    for (int k = 0; k < 6; k++) {
        float d = tapMap(m, uv + disc(k, 6, spin) * (search / width));
        if (d < z - bias) {
            sum += d;
            hits += 1.0;
        }
    }
    if (hits == 0.0) return 1.0;
    float gap = (z - sum / hits) * range;
    float pen = clamp(gap * MapParams.y, texel * 1.5, search);
    // the wider the filter, the further it reaches down a slope the sun hits at a glancing angle
    float slope = foliage ? 1.0 : min(sqrt(max(1.0 - ndl * ndl, 0.0)) / max(ndl, 0.05), 2.5);
    float filterBias = bias + pen * slope / range;
    int n = int(MapParams.z);
    float lit = 0.0;
    for (int k = 0; k < 16; k++) {
        if (k >= n) break;
        float d = tapMap(m, uv + disc(k, n, spin + 1.3) * (pen / width));
        lit += d >= z - filterBias ? 1.0 : 0.0;
    }
    return lit / float(n);
}

// how much of the point's sun the maps decide (0 off them, easing out over the outermost one's edge); the skyline
// carries the rest, so the hand-over follows the map's own edge, fixed on the land, not a ring round the camera
float mapCover = 0.0;
int mapCascade = -1;

// one cascade's sun at a point: -1 if it doesn't cover it; edge: how far out in its window the point lies
float cascadeVis(int i, vec3 P, vec3 N, float ndl, float noise, bool foliage, out float edge) {
    edge = 1.0;
    if (CascadeInfo[i].w < 0.5) return -1.0;
    vec4 at = vec4(P + (foliage ? vec3(0.0) : N * CascadeInfo[i].z * 2.0), 1.0);
    vec3 lp = (Cascade[i] * at).xyz;
    edge = max(abs(lp.x), abs(lp.y));
    if (edge > 0.97 || abs(lp.z) > 0.999) return -1.0;
    // the filter's turn from the map's own (half-texel) grid, which is fixed on the land, not from the screen: a screen
    // pattern slides over the land as you move and shimmers the soft edges
    vec2 tc = floor((lp.xy * 0.5 + 0.5) * (CascadeInfo[i].x / CascadeInfo[i].z) * 2.0);
    float spin = fract(52.9829189 * fract(dot(tc, vec2(0.06711056, 0.00583715)))) * 6.2831853;
    float v = filtered(i, lp, i, ndl, spin, foliage);
    // a redrawn map comes in over the one it replaced instead of jumping to it
    float t = Fade[i];
    if (t < 1.0) {
        vec3 op = (OldCascade[i] * at).xyz;
        // tapered toward the old image's own edge, so where its window ends no line shows
        float w = (1.0 - smoothstep(0.0, 1.0, t)) * (1.0 - smoothstep(0.85, 0.97, max(abs(op.x), abs(op.y))));
        if (w > 0.0 && abs(op.z) < 0.999) v = mix(v, filtered(i + 3, op, i, ndl, spin, foliage), w);
    }
    return v;
}

// sun through the cascades, -1 where none covers the point
float mapVis(vec3 P, vec3 N, float ndl, float noise, bool foliage, bool turned) {
    int count = int(MapParams.x);
    for (int i = 0; i < 3; i++) {
        if (i >= count) break;
        float edge;
        if (CascadeInfo[i].w < 0.5) continue;
        vec4 at = vec4(P + (foliage ? vec3(0.0) : N * CascadeInfo[i].z * 2.0), 1.0);
        vec3 lp = (Cascade[i] * at).xyz;
        edge = max(abs(lp.x), abs(lp.y));
        if (edge > 0.97 || abs(lp.z) > 0.999) continue;
        bool last = i == count - 1 || CascadeInfo[i + 1].w < 0.5;
        float edgeFade = last ? smoothstep(0.85, 0.97, edge) : 0.0;
        mapCover = 1.0 - edgeFade;
        mapCascade = i;
        if (turned) return edgeFade;
        float v = cascadeVis(i, P, N, ndl, noise, foliage, edge);
        // near the edge of a cascade the next one is blended in, so the change never shows as a line or flickers
        float hand = last ? 0.0 : smoothstep(0.8, 0.97, edge);
        if (hand > 0.0) {
            float e2;
            float v2 = cascadeVis(i + 1, P, N, ndl, noise, foliage, e2);
            if (v2 >= 0.0) v = mix(v, v2, hand);
        }
        return mix(v, 1.0, edgeFade);
    }
    return -1.0;
}

// one grid's (sun, openness) at a view-space point; z: 1 inside the grid, easing to 0 at its edge
vec3 skylineIn(sampler2D grid, mat4 to, vec3 P) {
    vec2 uv = (to * vec4(P, 1.0)).xz;
    float edge = max(abs(uv.x - 0.5), abs(uv.y - 0.5)) * 2.0;
    if (edge >= 1.0) return vec3(1.0, 1.0, 0.0);
    vec3 s = textureLod(grid, uv, 0.0).rgb;
    float horizon = (HSun.x >= 0.0 ? s.r : s.g) * 1.5707963;
    float elevation = asin(clamp(HSun.y, -1.0, 1.0));
    // softened over a little more than the sun's disc, as the baked skyline is a few blocks coarse
    float lit = smoothstep(horizon - 0.012, horizon + 0.012, elevation);
    return vec3(lit, s.b, 1.0 - smoothstep(0.85, 1.0, edge));
}

// the skyline's sun and openness at a point, the old grid faded out under the new one
vec2 skyline(vec3 P) {
    vec3 n = skylineIn(Skyline, ToGrid, P);
    vec2 v = mix(vec2(1.0), n.xy, n.z);
    if (HParams.x < 1.0) {
        vec3 o = skylineIn(SkylineOld, ToGridOld, P);
        v = mix(mix(vec2(1.0), o.xy, o.z), v, smoothstep(0.0, 1.0, HParams.x));
    }
    return v;
}

// per face: forward, right, up (the same table as MeLightShadows.FACES)
const vec3 FACE_F[6] = vec3[](vec3(1, 0, 0), vec3(-1, 0, 0), vec3(0, 1, 0), vec3(0, -1, 0), vec3(0, 0, 1), vec3(0, 0, -1));
const vec3 FACE_R[6] = vec3[](vec3(0, 0, -1), vec3(0, 0, 1), vec3(1, 0, 0), vec3(1, 0, 0), vec3(1, 0, 0), vec3(-1, 0, 0));
const vec3 FACE_U[6] = vec3[](vec3(0, 1, 0), vec3(0, 1, 0), vec3(0, 0, -1), vec3(0, 0, 1), vec3(0, 1, 0), vec3(0, 1, 0));

// how much of light i's faces see the point (world space round the camera, nudged off its surface)
float lightMap(int i, vec3 at, float spin) {
    vec3 d = at - LMap[i].xyz;
    vec3 a = abs(d);
    int f = a.x >= a.y && a.x >= a.z ? (d.x > 0.0 ? 0 : 1) : a.y >= a.z ? (d.y > 0.0 ? 2 : 3) : (d.z > 0.0 ? 4 : 5);
    float m = dot(d, FACE_F[f]);
    float near = LInfo[i].z, far = LInfo[i].y;
    if (m <= near || m >= far) return 1.0;
    float size = LParams.y;
    int tile = int(LMap[i].w);
    vec2 origin = vec2(float((tile % 2) * 3 + f % 3), float((tile / 2) * 2 + f / 3)) * size;
    vec2 px = origin + (vec2(dot(d, FACE_R[f]), dot(d, FACE_U[f])) / m * 0.5 + 0.5) * size;
    float bias = 0.05 + 3.0 * m / size;
    int n = int(LParams2.y);
    float lit = 0.0;
    for (int k = 0; k < 12; k++) {
        if (k >= n) break;
        // taps stay inside the face, so none reads its neighbour in the atlas
        vec2 q = clamp(px + disc(k, n, spin) * 1.5, origin + 1.0, origin + size - 1.0);
        float z = textureLod(LightAtlas, q / LParams.zw, 0.0).r * 2.0 - 1.0;
        float occ = 2.0 * far * near / (far + near - z * (far - near));
        lit += occ >= m - bias ? 1.0 : 0.0;
    }
    return lit / float(n);
}

// a short march toward a light (view space) through the depth buffer, for creases and small things its faces miss
float lightMarch(vec3 P, vec3 N, vec3 L, float dist, float noise) {
    vec3 toL = L - P;
    float len = length(toL);
    float reach = min(len - 0.6, 3.0);
    if (reach < 0.2) return 1.0;
    vec3 dir = toL / len;
    int steps = int(LParams2.x);
    float bias = 0.015 + dist * 0.0015;
    float thick = 1.1 + dist * 0.02;
    vec3 start = P + N * (0.02 + dist * 0.002);
    float occ = 0.0;
    for (int i = 0; i < 12; i++) {
        if (i >= steps) break;
        float f = (float(i) + noise) / float(steps);
        f *= f;
        vec3 s = start + dir * (reach * f + 0.03);
        vec4 c = Proj * vec4(s, 1.0);
        if (c.w <= 0.0) break;
        vec2 uv = c.xy / c.w * 0.5 + 0.5;
        if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) break;
        float diff = sceneZ(uv) - s.z;
        if (diff > bias && diff < thick) {
            bool blade = plantAt(min(ivec2(uv * vec2(fullSize)), fullSize - 1));
            if (blade && diff > 0.12 + dist * 0.003) continue;
            occ = max(occ, (1.0 - 0.4 * f) * (blade ? 0.45 : 1.0));
            if (occ > 0.97) break;
        }
    }
    return 1.0 - occ;
}

// vanilla's light curve from a level, near enough for a ratio
float levelBright(float l) {
    float x = clamp(l / 15.0, 0.0, 1.0);
    return x / (4.0 - 3.0 * x) + 0.03;
}

// what the point's block light keeps once the nearby lights' shadows are counted: each light's level there falls off
// one per block as vanilla's does, and a hidden or turned-away light gives up to five levels of it
float lightShadows(vec3 P, vec3 N, float dist, float noise, bool foliage) {
    int count = int(LParams.x);
    if (count == 0 || LParams2.w < 0.5 || dist > LParams2.z || ME_DEBUG == 3) return 1.0;
    vec3 W = (LInvView * vec4(P, 1.0)).xyz;
    vec3 NW = normalize(mat3(LInvView) * N);
    vec3 air = W + NW * 0.5;
    float spin = noise * 6.2831853;
    float base = 0.0, kept = 0.0;
    int marched = 0;
    for (int i = 0; i < 12; i++) {
        if (i >= count) break;
        vec3 d = air - LPos[i].xyz;
        float e = LPos[i].w - (abs(d.x) + abs(d.y) + abs(d.z));
        if (e <= 0.0) continue;
        base = max(base, e);
        // a light that casts no shadow (LMap.w -2) still counts toward the light the point has
        if (LMap[i].w < -1.5) {
            kept = max(kept, e);
            continue;
        }
        vec3 toL = LPos[i].xyz - W;
        float v = foliage ? 1.0 : mix(0.4, 1.0, smoothstep(-0.15, 0.2, dot(NW, toL / max(length(toL), 0.001))));
        if (LMap[i].w >= 0.0) v = min(v, lightMap(i, W + NW * (0.04 + 0.01 * length(toL)), spin));
        // the march for the first two lights that reach the point
        if (marched < 2 && v > 0.05 && LParams2.x > 0.0) {
            vec3 L = transpose(mat3(LInvView)) * (LPos[i].xyz - LInvView[3].xyz);
            v = min(v, lightMarch(P, N, L, dist, noise));
            marched++;
        }
        v = mix(1.0, v, LInfo[i].x);
        kept = max(kept, e - 5.0 * (1.0 - v));
    }
    if (base <= 0.0) return 1.0;
    return levelBright(kept) / levelBright(base);
}

void main() {
    fullSize = textureSize(DepthSampler, 0);
    ivec2 p = min(ivec2(gl_FragCoord.xy) * 2, fullSize - 1);
    fragColor = vec4(1.0);
    float d = texelFetch(DepthSampler, p, 0).r;
    if (d >= 1.0) return;
    int tag = int(texelFetch(SceneSampler, p, 0).a * 255.0 + 0.5);
    if (tag >= 128) return;
    bool foliage = tag >= 64;
    float shade = float(tag & 63) / 63.0;

    vec3 P = viewAt(p);
    float dist = length(P);
    // the valley shade and the full-strength AO only where the sky lights the pixel; caves, torchlit rooms and night
    // keep a lighter AO
    float skyShare = smoothstep(0.995, 0.85, shade);
    // the near terms ease out over a long stretch, so where they end never shows as a band that walks with you
    float fade = smoothstep(Params.z * 0.3, Params.z, dist);
    bool skyOn = HParams.w > 0.5 && ME_DEBUG != 1;
    if (dist > max(max(Params.z, LParams2.w > 0.5 ? LParams2.z : 0.0), MapParams.x > 0.0 ? MapParams.w : 0.0)) {
        // off the maps and the near terms: the baked skyline alone, ridges shading the land and valleys seeing less sky
        if (ME_DEBUG >= 4 && ME_DEBUG != 7) {
            fragColor = vec4(0.0, 1.0, 1.0, 1.0);
        } else if (skyOn && ME_DEBUG != 7) {
            vec2 sky = skyline(P);
            fragColor = vec4(sky.x, mix(1.0, sky.y, HParams.z * skyShare), 1.0, 1.0);
        }
        return;
    }
    // the normal from the flatter neighbour on each axis, so edges against the sky or a far wall stay clean
    vec3 l = viewAt(max(p - ivec2(1, 0), ivec2(0))), r = viewAt(min(p + ivec2(1, 0), fullSize - 1));
    vec3 b = viewAt(max(p - ivec2(0, 1), ivec2(0))), t = viewAt(min(p + ivec2(0, 1), fullSize - 1));
    // on the first or last column or row one neighbour is the pixel itself: take the other side there
    vec3 dx = (p.x == 0 || (p.x < fullSize.x - 1 && abs(r.z - P.z) < abs(P.z - l.z))) ? r - P : P - l;
    vec3 dy = (p.y == 0 || (p.y < fullSize.y - 1 && abs(t.z - P.z) < abs(P.z - b.z))) ? t - P : P - b;
    vec3 nc = cross(dx, dy);
    vec3 N = dot(nc, nc) > 1e-30 ? normalize(nc) : -normalize(P);
    if (dot(N, P) > 0.0) N = -N;
    float noise = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));

    float vis = 1.0;
    if (Sun.w > 0.0 && shade < 0.995) {
        // the normal from the depth buffer is sound to mid distance (faces turned from the sun are dark outright, or the
        // maps let lit bits through on them); far out the depth steps coarsen and which face a pixel lands on (tread or riser)
        // changes as the view tilts, so there the maps are read along the sun, not the normal, and with a fixed slope bias
        float steady = smoothstep(96.0, 192.0, dist);
        float ndl = dot(N, Sun.xyz);
        vec3 mapN = foliage ? N : normalize(mix(N, Sun.xyz, steady) + Sun.xyz * 0.001);
        float mapNdl = mix(ndl, 0.7, steady);
        float facing = foliage ? 1.0 : smoothstep(-0.12, 0.02, mix(ndl, 1.0, steady));
        // the slope across a few blocks: on a hillside turned from the sun every tread lies in the next riser's shadow,
        // which the maps can only resolve as stripes past the near range, so such a slope is dark outright
        if (!foliage && dist > 12.0) {
            int w = int(clamp(3.0 * Proj[1][1] / max(-P.z, 0.05) * 0.5 * float(fullSize.y), 2.0, 64.0));
            vec3 ml = viewAt(max(p - ivec2(w, 0), ivec2(0))), mr = viewAt(min(p + ivec2(w, 0), fullSize - 1));
            vec3 mb = viewAt(max(p - ivec2(0, w), ivec2(0))), mt = viewAt(min(p + ivec2(0, w), fullSize - 1));
            float lim = 8.0 + dist * 0.05;
            vec3 sx = (p.x == 0 || (p.x < fullSize.x - 1 && abs(mr.z - P.z) < abs(P.z - ml.z))) ? mr - P : P - ml;
            vec3 sy = (p.y == 0 || (p.y < fullSize.y - 1 && abs(mt.z - P.z) < abs(P.z - mb.z))) ? mt - P : P - mb;
            vec3 mc = cross(sx, sy);
            if (length(sx) < lim && length(sy) < lim && dot(mc, mc) > 1e-30) {
                vec3 M = normalize(mc);
                if (dot(M, P) > 0.0) M = -M;
                facing *= smoothstep(-0.15, 0.0, dot(M, Sun.xyz));
            }
        }
        float occ = 0.0;
        if (facing > 0.0 && dist < Params.z && ME_DEBUG != 3) {
            int steps = int(Sun.w);
            float reach = mix(1.5, 5.0, clamp(dist / 96.0, 0.0, 1.0)) * Params.y;
            float bias = 0.015 + dist * 0.0015;
            float thick = 1.1 + dist * 0.02;
            vec3 start = P + N * (0.02 + dist * 0.002);
            for (int i = 0; i < steps; i++) {
                float f = (float(i) + noise) / float(steps);
                f *= f;
                vec3 s = start + Sun.xyz * (reach * f + 0.03);
                vec4 c = Proj * vec4(s, 1.0);
                if (c.w <= 0.0) break;
                vec2 uv = c.xy / c.w * 0.5 + 0.5;
                if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) break;
                float diff = sceneZ(uv) - s.z;
                if (diff > bias && diff < thick) {
                    // a plant is a few thin blades, not the solid block its depth suggests: only a ray that grazes
                    // it is shaded, and then only partly
                    bool blade = plantAt(min(ivec2(uv * vec2(fullSize)), fullSize - 1));
                    if (blade && diff > 0.12 + dist * 0.003) continue;
                    // a hit further along the ray leaves a softer shadow: the sun is a disc, not a point
                    occ = max(occ, (1.0 - 0.55 * f) * (blade ? 0.45 : 1.0));
                    if (occ > 0.97) break;
                }
            }
        }
        float near = mix(facing * (1.0 - occ), 1.0, fade);
        stepBias = clamp((dist - 24.0) * 0.008, 0.0, 1.5);
        // a face turned from the sun is called dark outright to mid distance: past that its normal comes from a few depth
        // samples across several blocks and flips as the view moves, so there the map itself decides
        float mapped = MapParams.x > 0.0 && ME_DEBUG != 2 ? mapVis(P, mapN, mapNdl, noise, foliage, facing <= 0.0) : -1.0;
        // a map covers the point: it carries the shadow on past the contact range
        vis = mapped >= 0.0 ? min(mix(facing * (1.0 - occ), 1.0, fade), mapped) : near;
    }

    float ao = 1.0;
    // torchlight, caves and night get a lighter AO than daylight, from the same six taps
    float aoShare = mix(0.6, 1.0, skyShare);
    if (Params.x > 0.0 && dist < Params.z && ME_DEBUG != 3) {
        float radius = 0.85;
        float px = radius * Proj[1][1] / max(-P.z, 0.05) * 0.5 * float(fullSize.y);
        px = min(px, 90.0);
        if (px > 2.0) {
            float sum = 0.0;
            float spin = noise * 6.2831853;
            for (int i = 0; i < 6; i++) {
                float a = spin + float(i) * 2.3999632;
                vec2 o = vec2(cos(a), sin(a)) * px * sqrt((float(i) + 0.5) / 6.0);
                ivec2 q = clamp(p + ivec2(o), ivec2(0), fullSize - 1);
                vec3 Q = viewAt(q);
                vec3 v = Q - P;
                float vv = dot(v, v);
                // plants close the sky in only a little around them
                if (vv < radius * radius * 4.0) sum += max(0.0, dot(v, N) - 0.002 * dist) / (vv + 0.04) * (plantAt(q) ? 0.25 : 1.0);
            }
            ao = mix(1.0, clamp(1.0 - sum * (foliage ? 0.05 : 0.1), 0.0, 1.0), aoShare);
        }
    }

    ao = mix(ao, 1.0, fade);
    if (skyOn) {
        // the skyline takes the sun where the maps don't reach, and the valley shade as the near AO eases out
        float sunShare = 1.0 - mapCover, valleyShare = fade * HParams.z * skyShare;
        if (sunShare > 0.0 || valleyShare > 0.0) {
            vec2 sky = skyline(P);
            vis = min(vis, mix(1.0, sky.x, sunShare));
            ao *= mix(1.0, sky.y, valleyShare);
        }
    }
    // only the block light's share: under open daylit sky the sun's own shadows carry it
    float blockLit = mix(1.0, lightShadows(P, N, dist, noise, foliage), 1.0 - skyShare);
    if (ME_DEBUG == 4) {
        vis = mapCover;
        ao = 1.0;
    } else if (ME_DEBUG == 5) {
        vis = mapCascade < 0 ? 0.0 : 1.0 - 0.3 * float(mapCascade);
        ao = 1.0;
    } else if (ME_DEBUG == 6) {
        vis = dot(N, Sun.xyz) * 0.5 + 0.5;
        ao = 1.0;
    } else if (ME_DEBUG == 7) {
        vis = 1.0;
        ao = 1.0;
    }
    fragColor = vec4(vis, ao, ME_DEBUG >= 4 && ME_DEBUG != 7 ? 1.0 : blockLit, 1.0);
}
