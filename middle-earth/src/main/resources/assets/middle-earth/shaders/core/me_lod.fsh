#version 330

#moj_import <minecraft:fog.glsl>

layout(std140) uniform MeLod {
    mat4 ViewProj;
    vec4 Camera;
    vec4 Mask;     // w: reach
    vec4 Spare0;   // x: radius the far land never enters; yzw: drawn-chunk mask origin x, z and size
    vec4 Spare1;   // x: where the real chunks start thinning out; beyond it the far land draws under them too
};

layout(std140) uniform MeFade {
    vec4 Fade;   // x: dither threshold, y: 1 for a tile dissolving away, 0 for one dissolving in, z: 1 to use Quad
    vec4 Quad;   // a coarse stand-in's threshold per quarter (x bit + 2 z bit): 1 where finer land already lies
    vec4 Rect;   // xy: tile origin, z: half its size
};


in vec4 vertexColor;
in vec3 relPos;
in float lodLevel;
in float crown;
in float meSun;

uniform sampler2D MaskSampler;
uniform sampler2D LeafSampler;

out vec4 fragColor;

// how much of [0, x] lies on risers, when each step's last share rs is its riser
float riserCov(float x, float rs) {
    return floor(x) * rs + max(0.0, fract(x) - (1.0 - rs));
}

// distance in chunks (capped at 2) from p (in mask texels) to the nearest chunk where the real trees stand alone
float handover(vec2 p) {
    ivec2 c = ivec2(floor(p));
    float best = 2.0;
    for (int dz = -2; dz <= 2; dz++) {
        for (int dx = -2; dx <= 2; dx++) {
            ivec2 q = clamp(c + ivec2(dx, dz), ivec2(0), textureSize(MaskSampler, 0) - 1);
            if (texelFetch(MaskSampler, q, 0).b <= 0.5) continue;
            vec2 d = max(vec2(q) - p, p - vec2(q + 1));
            best = min(best, length(max(d, vec2(0.0))));
        }
    }
    return best;
}

// a second ordered threshold, independent of the tile fade's
float dith2(vec2 frag) {
    return fract(0.7548776662 * frag.x + 0.56984029 * frag.y + 0.5);
}

// integer hash to [0,1): a sine hash loses its low bits at large coordinates and turns to stripes far out
float hash3f(ivec3 c) {
    uint h = uint(c.x) * 0x8da6b343u ^ uint(c.y) * 0xd8163841u ^ uint(c.z) * 0xcb1ab31fu;
    h ^= h >> 16; h *= 0x7feb352du; h ^= h >> 15; h *= 0x846ca68bu; h ^= h >> 16;
    return float(h & 0xffffffu) / 16777216.0;
}

void main() {
    // derivatives before any discard (undefined in a 2x2 quad once a lane is gone)
    vec3 world = relPos + Camera.xyz;
    vec3 dwx = dFdx(world), dwy = dFdy(world);
    vec3 fw = abs(dwx) + abs(dwy);
    float dith = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float thr = Fade.x;
    if (Fade.z > 0.5) {
        vec2 qd = step(Rect.xy + Rect.z, relPos.xz + Camera.xz);
        thr = Quad[int(qd.x) + 2 * int(qd.y)];
    }
    if (Fade.y > 0.5 ? dith < thr : dith >= thr) discard;
    // well inside the real world's reach the far land never shows; further out it steps aside where the world has drawn
    // (except in the edge band the real world dissolves over: seen from high up that band lies inside the disc, and
    // the far land missing under it left the dissolving ground speckled with sky)
    bool band = Spare1.x > 0.0 && length(relPos) > Spare1.x;
    if (!band && length(relPos.xz) < Spare0.x) discard;
    vec2 m = (relPos.xz + Camera.xz - Spare0.yz) / Spare0.w;
    if (!band && m.x > 0.0 && m.y > 0.0 && m.x < 1.0 && m.y < 1.0) {
        vec4 mk = texture(MaskSampler, m);
        if (mk.r > 0.5 && crown < 0.5) discard;
        // a real tree's crown gives way to the real tree itself where its chunk is drawn: wholly two rings in (blue),
        // dissolving by dither over the two drawn rings outside that, so the swap is gradual rather than a jump
        if (crown > 0.5 && mk.g > 0.5) {
            if (mk.b > 0.5) discard;
            if (dith2(gl_FragCoord.xy) >= 0.5 * handover(m * (Spare0.w / 16.0))) discard;
        }
    }

    vec4 color = vertexColor;
    float dist = length(relPos);

    // a pseudo-voxel look: the surface broken into block cells, each a touch lighter or darker, with darker seams;
    // the cells grow with distance so they stay a few pixels across and never shimmer into noise
    float cell = exp2(max(0.0, floor(log2(dist / 220.0))));
    vec3 n = normalize(cross(dwx, dwy));
    vec3 an = abs(n);
    bool top = an.y > max(an.x, an.z);
    vec2 face = top ? world.xz : (an.x > an.z ? world.zy : world.xy);
    vec2 faceW = top ? fw.xz : (an.x > an.z ? fw.zy : fw.xy);
    vec2 q = face / cell;
    vec2 id = floor(q);
    float h = hash3f(ivec3(ivec2(id), int(floor(world.y / cell))));
    // the speckle and seams fade with distance, so far land keeps its blocks without turning gritty
    float grit = 1.0 - smoothstep(1200.0, 5000.0, dist) * 0.8;
    // past the block-column rings the land keeps its true shape and is drawn as block stairs: step lines along the
    // contours, each riser in the side shades, cut on a block grid so their edges stair-step like blocks. The step
    // height grows with distance (doubling, blended between the two nearest) so a riser stays a few pixels wide: far
    // land keeps a blocky read instead of thinning into hairline contours or melting into a smooth slope. The vertex
    // colour carries the slope's mean shade, which only takes over where even the tallest step is under a pixel
    vec3 sn = n.y < 0.0 ? -n : n;
    if (lodLevel > 3.5 && sn.y > 0.01) {
        float gx = -sn.x / sn.y, gz = -sn.z / sn.y;
        float tanS = length(sn.xz) / sn.y;
        float sideShade = mix(0.8, 0.6, sn.x * sn.x / max(1e-4, sn.x * sn.x + sn.z * sn.z));
        float riserShare = tanS / (1.0 + tanS);
        float mean = 1.0 - riserShare * (1.0 - sideShade);
        float foot = max(fw.x, fw.z);
        // a riser spans sq / (1 + tanS) across the ground; keep it at least ~3 pixels
        float want = log2(max(1.0, 3.0 * foot * (1.0 + tanS)));
        // from distance alone, so neighbouring rings agree at their border
        float lv = clamp(want, 1.0, 6.0);
        float l0 = floor(lv), lt = lv - l0;
        float shade = 0.0;
        for (int k = 0; k < 2; k++) {
            float sq = exp2(l0 + float(k));
            float grid = sq / exp2(ceil(log2(max(1.0, 4.0 * tanS))));
            vec2 cen = (floor(world.xz / grid) + 0.5) * grid;
            float yc = world.y + gx * (cen.x - world.x) + gz * (cen.y - world.z);
            // the riser edge softened over a pixel, so a step line never crawls or breaks into dashes
            // box-filtered over a pixel: its average is exactly the riser share, so distance never brightens the land
            float u = yc / sq;
            float aa = clamp(foot * tanS / sq, 1e-3, 0.5);
            float r = (riserCov(u + aa, riserShare) - riserCov(u - aa, riserShare)) / (2.0 * aa);
            shade += (k == 0 ? 1.0 - lt : lt) * mix(1.0, sideShade, r);
        }
        float riserPx = exp2(lv) / max(1e-3, foot * (1.0 + tanS));
        // contour steps only close in, where they don't read as horizontal stripes, and not on near-flat ground, where a
        // lone step would draw a long dark line across the plain
        float stairs = smoothstep(0.6, 1.5, riserPx) * (1.0 - smoothstep(500.0, 1100.0, dist)) * smoothstep(0.04, 0.2, tanS);
        color.rgb *= mix(1.0, shade / max(0.3, mean), stairs);
    }
    // High: a real tree's crown takes the leaves' own pattern at sixteen texels a block, its gaps shown as the shade
    // inside the crown, and its trunk the bark's; eased out as a texel shrinks under a pixel so it never shimmers
    // Further out the pattern steps down to 8, 4 and 2 texels a block (each as contrasted as the full one), so a crown
    // stays leafy instead of fading to one flat colour; only once even two texels a block are under a pixel does it ease
    if (crown > 0.5 && Spare1.y > 0.5) {
        float texelPx = 16.0 * max(faceW.x, faceW.y);
        int lod = int(clamp(floor(log2(max(texelPx, 1e-4)) + 0.6), 0.0, 3.0));
        float size = float(16 >> lod);
        vec4 pat = texelFetch(LeafSampler, ivec2(clamp(floor(fract(face) * size), vec2(0.0), vec2(size - 1.0))), lod);
        float k = crown > 1.5 ? pat.g * 2.0 : (pat.a < 0.5 ? 0.55 : pat.r * 2.0);
        // leaves ease to their pattern's mean (gaps included), so the crown keeps its tone as the pattern fades
        color.rgb *= mix(k, crown > 1.5 ? 1.0 : 0.87, smoothstep(0.6, 1.4, texelPx / 8.0));
    }
    // every ring gets the fine cell grain, so past the real block columns the land keeps a voxel read without big cubes
    // mid range (about 3000..10000) keeps a little more speckle, so far ranges there stay grainy rather than smooth
    float mid = 0.4 * smoothstep(2500.0, 4000.0, dist) * (1.0 - smoothstep(9000.0, 13000.0, dist));
    color.rgb *= 1.0 + (0.13 * h - 0.065) * (grit + mid);
    vec2 f = fract(q);
    float seam = min(min(f.x, 1.0 - f.x), min(f.y, 1.0 - f.y));
    float px = max(faceW.x, faceW.y) / cell;
    color.rgb *= mix(1.0 - 0.14 * grit, 1.0, smoothstep(px * 0.5, px * 1.5, seam) * 0.8 + 0.2 * step(0.5, px));

    // far land: broad soft variation in tone so the cover reads as land, not flat blotches, fading in past the rings
    vec2 wv = world.xz / 900.0;
    float vary = sin(wv.x * 1.7 + sin(wv.y * 1.3)) * sin(wv.y * 1.9 + sin(wv.x * 1.1)) + 0.5 * sin(wv.x * 4.3 - wv.y * 3.7);
    color.rgb *= 1.0 + 0.05 * vary * smoothstep(1500.0, 4000.0, dist);
    // ridge shadows and valley shade from the baked skyline, under the haze so they fade into it; eased in past the
    // seam, where the far land shows through the real world's dissolving edge and must match its shading
    float seamD = max(Spare1.x + 64.0, Spare0.x / 0.75 + 21.0);
    color.rgb *= mix(1.0, meSun, smoothstep(seamD, seamD + 512.0, dist));
    // the shared aerial haze of fog.glsl, the same air the real chunks stand in; a sight line running high passes
    // through thinner air, so far peaks over a hazy plain stay clear (eased in past the seam so the two still meet)
    float meanY = 0.5 * (Camera.y + world.y);
    float thin = mix(0.5, 1.0, exp(-max(0.0, meanY - 90.0) / 350.0));
    float edgeD = Spare0.x / 0.75 + 21.0;
    float hd = dist * mix(1.0, thin, smoothstep(edgeD, edgeD + 800.0, dist));
    color = apply_fog(color, hd, fog_cylindrical_distance(relPos), FogEnvironmentalStart, FogEnvironmentalEnd,
            FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
    // a touch more horizon air past the near rings, so far ranges soften into the sky instead of reading crisp and dark
    color.rgb = mix(color.rgb, FogColor.rgb, 0.25 * (1.0 - exp(-max(0.0, dist - 1500.0) / 9000.0)));
    fragColor = vec4(color.rgb, 1.0);
}
