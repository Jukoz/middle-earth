#version 330

// Painted star field: each pixel's view direction is turned with the night, then looks up the painting on the face of
// a cube it points through (mirrored so neighbouring faces meet), the faces blended by how squarely they are faced.
layout(std140) uniform MeNightSky {
    mat4 InvViewProj;
    vec4 Params;   // x: sky angle in radians, y: night strength, z: Earendil strength, w: the stars' seasonal turn
};

uniform sampler2D StarSampler;

in vec2 texCoord;
out vec4 fragColor;

// the celestial pole stands 40 degrees up in the north (north is -z), as over the lands about the Shire's latitude
// the pole's height in the north: Hobbiton's latitude, about Oxford's
const float LAT = 0.908;

uint hash3(ivec3 c) {
    uint h = uint(c.x) * 0x8da6b343u ^ uint(c.y) * 0xd8163841u ^ uint(c.z) * 0xcb1ab31fu;
    h ^= h >> 16; h *= 0x7feb352du; h ^= h >> 15; h *= 0x846ca68bu; h ^= h >> 16;
    return h;
}

float u(uint h, uint k) {
    h ^= k * 0x9e3779b9u; h ^= h >> 16; h *= 0x7feb352du; h ^= h >> 15;
    return float(h & 0xffffffu) / 16777216.0;
}

// smooth 3D value noise on the sky's directions: no image, so no seam anywhere
float vnoise(vec3 p) {
    ivec3 i = ivec3(floor(p));
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float n000 = u(hash3(i), 7u), n100 = u(hash3(i + ivec3(1, 0, 0)), 7u);
    float n010 = u(hash3(i + ivec3(0, 1, 0)), 7u), n110 = u(hash3(i + ivec3(1, 1, 0)), 7u);
    float n001 = u(hash3(i + ivec3(0, 0, 1)), 7u), n101 = u(hash3(i + ivec3(1, 0, 1)), 7u);
    float n011 = u(hash3(i + ivec3(0, 1, 1)), 7u), n111 = u(hash3(i + ivec3(1, 1, 1)), 7u);
    return mix(mix(mix(n000, n100, f.x), mix(n010, n110, f.x), f.y), mix(mix(n001, n101, f.x), mix(n011, n111, f.x), f.y), f.z);
}

// the night's soft light: a faint glow over the whole sky and the Milky Way, a ragged band along a great circle tilted
// across the pole, brighter and dust-laned toward its heart
vec3 skyGlow(vec3 sd) {
    float f = 0.0, a = 0.5;
    vec3 q = sd * 3.0;
    for (int o = 0; o < 4; o++) { f += a * vnoise(q); q *= 2.1; a *= 0.5; }
    vec3 bandN = vec3(-0.8676, -0.1981, 0.4560);
    vec3 core = vec3(-0.0548, -0.8734, -0.4838);
    float off = dot(sd, bandN);
    float band = exp(-off * off / 0.018) * (0.55 + 0.45 * f) * (0.55 + 0.9 * pow(max(dot(sd, core), 0.0), 3.0));
    float lanes = smoothstep(0.45, 0.7, vnoise(sd * 9.0 + 3.1)) * exp(-off * off / 0.004);
    band *= 1.0 - 0.6 * lanes;
    // the painting's palette: a deep navy night and a blue-violet glow
    return vec3(0.006, 0.01, 0.09) * (0.7 + 0.6 * f) + vec3(0.06, 0.07, 0.154) * 1.3 * band * smoothstep(0.3, 0.8, f + 0.2);
}

// the real sky: every naked-eye star of the Yale Bright Star Catalogue, baked into an octahedral grid of 512 cells a
// side (red, green: where in its cell; blue: magnitude; alpha: colour index, 0 for none). The named stars of the books
// were baked a little brighter, the Valacirca most
vec3 catalogue(vec3 sd, float pix) {
    vec3 o = sd / (abs(sd.x) + abs(sd.y) + abs(sd.z));
    if (o.z < 0.0) o.xy = (1.0 - abs(o.yx)) * vec2(o.x >= 0.0 ? 1.0 : -1.0, o.y >= 0.0 ? 1.0 : -1.0);
    vec2 g = (o.xy * 0.5 + 0.5) * 512.0;
    ivec2 c0 = ivec2(floor(g));
    vec3 col = vec3(0.0);
    for (int k = 0; k < 9; k++) {
        ivec2 c = c0 + ivec2(k % 3 - 1, k / 3 - 1);
        if (any(lessThan(c, ivec2(0))) || any(greaterThan(c, ivec2(511)))) continue;
        vec4 t = texelFetch(StarSampler, c, 0);
        if (t.a == 0.0) continue;
        // back from grid to sky: undo the octahedral fold
        vec2 q = (vec2(c) + (t.rg * 255.0 + 0.5) / 256.0) / 512.0 * 2.0 - 1.0;
        vec3 sp = vec3(q, 1.0 - abs(q.x) - abs(q.y));
        if (sp.z < 0.0) sp.xy = (1.0 - abs(sp.yx)) * vec2(sp.x >= 0.0 ? 1.0 : -1.0, sp.y >= 0.0 ? 1.0 : -1.0);
        sp = normalize(sp);
        float mag = t.b * 9.5 - 2.5;
        float bv = (t.a * 255.0 - 1.0) / 254.0 * 2.4 - 0.4;
        vec3 dv = sd - sp;
        float r2 = dot(dv, dv);
        // brightness eased from magnitude so the faintest are pinpricks and only the brightest dozen or so glare
        float b = 0.05 * pow(10.0, -0.22 * (mag - 6.0));
        float w = pix * (0.5 + 0.12 * clamp(3.0 - mag, 0.0, 4.0));
        vec3 tint = bv < 0.0 ? mix(vec3(0.78, 0.86, 1.0), vec3(0.92, 0.95, 1.0), bv + 0.4 > 0.4 ? 1.0 : (bv + 0.4) / 0.4)
                  : bv < 0.6 ? mix(vec3(0.92, 0.95, 1.0), vec3(1.0, 0.97, 0.9), bv / 0.6)
                  : mix(vec3(1.0, 0.97, 0.9), vec3(1.0, 0.78, 0.55), clamp((bv - 0.6) / 1.0, 0.0, 1.0));
        vec3 l = b * (tint * exp(-r2 / (w * w)) + vec3(0.17, 0.3, 0.71) * 0.35 * exp(-r2 / (9.0 * w * w)));
        if (mag < 1.6) {
            vec3 t1 = normalize(cross(sp, vec3(0.0, 0.0, 1.0))), t2 = cross(sp, t1);
            float a1 = abs(dot(dv, t1)), a2 = abs(dot(dv, t2));
            float len = pix * (2.5 + 2.5 * (1.6 - mag));
            l += mix(vec3(0.4, 0.55, 1.0), tint, 0.5) * 0.4 * b * (exp(-a1 / len) * exp(-a2 / (pix * 0.35)) + exp(-a2 / len) * exp(-a1 / (pix * 0.35)));
        }
        col += l;
    }
    return col;
}

// the countless stars too faint to name, a dim dust thickest along the Milky Way
vec3 stars(vec3 sd, float pix) {
    const float N = 180.0;
    vec3 g = sd * N;
    ivec3 c0 = ivec3(floor(g));
    vec3 col = vec3(0.0);
    // squared by hand: pow() of a negative base is undefined in GLSL
    float o = dot(sd, vec3(-0.8676, -0.1981, 0.4560));
    float plane = exp(-o * o / 0.03);
    for (int k = 0; k < 27; k++) {
        ivec3 c = c0 + ivec3(k % 3 - 1, (k / 3) % 3 - 1, k / 9 - 1);
        uint h = hash3(c);
        if (u(h, 1u) > 0.012 + 0.03 * plane) continue;
        vec3 sp = normalize((vec3(c) + vec3(u(h, 2u), u(h, 3u), u(h, 4u))) / N);
        if (ivec3(floor(sp * N)) != c) continue;
        vec3 dv = sd - sp;
        float w = pix * 0.45;
        col += vec3(0.85, 0.9, 1.0) * (0.015 + 0.025 * u(h, 5u)) * exp(-dot(dv, dv) / (w * w));
    }
    return col;
}

const vec3 SICKLE[7] = vec3[7](
    vec3(61.75, 11.06, 1.0), vec3(56.38, 11.03, 0.7), vec3(53.69, 11.90, 0.7), vec3(57.03, 12.26, 0.45),
    vec3(55.96, 12.90, 1.0), vec3(54.93, 13.40, 0.8), vec3(49.31, 13.79, 0.9));

vec3 sickle(vec3 sd, float pix) {
    vec3 col = vec3(0.0);
    for (int i = 0; i < 7; i++) {
        float dec = radians(SICKLE[i].x), ra = SICKLE[i].y * 0.2618;
        vec3 sp = vec3(cos(dec) * cos(ra), cos(dec) * sin(ra), sin(dec));
        vec3 dv = sd - sp;
        float r2 = dot(dv, dv);
        // the brightest stars in the sky after Earendil: a larger white core, a wide blue halo and four rays
        float b = 1.6 * SICKLE[i].z + 0.6;
        float w = pix * 1.3;
        vec3 l = b * (vec3(0.97, 0.98, 1.0) * exp(-r2 / (w * w)) + vec3(0.17, 0.3, 0.71) * 0.45 * exp(-r2 / (16.0 * w * w)));
        vec3 t1 = normalize(cross(sp, vec3(0.0, 0.0, 1.0))), t2 = cross(sp, t1);
        float a1 = abs(dot(dv, t1)), a2 = abs(dot(dv, t2));
        float len = pix * 7.0;
        l += vec3(0.4, 0.55, 1.0) * 0.45 * b * (exp(-a1 / len) * exp(-a2 / (pix * 0.4)) + exp(-a2 / len) * exp(-a1 / (pix * 0.4)));
        col += l;
    }
    return col;
}

void main() {
    vec4 p = InvViewProj * vec4(texCoord * 2.0 - 1.0, 1.0, 1.0);
    vec3 view = normalize(p.xyz / p.w);
    // into the stars' frame: z the pole, then turned about it by the season (Params.w)
    vec3 zS = vec3(0.0, sin(LAT), -cos(LAT));
    vec3 xS = vec3(1.0, 0.0, 0.0);
    vec3 yS = cross(zS, xS);
    vec3 sd = vec3(dot(view, xS), dot(view, yS), dot(view, zS));
    float cs = cos(Params.w), sn = sin(Params.w);
    sd.xy = vec2(cs * sd.x - sn * sd.y, sn * sd.x + cs * sd.y);
    // a pixel's width on the sky, from the view's own rays
    float pix = max(length(fwidth(view)), 1e-4);
    vec3 rgb = (skyGlow(sd) + stars(sd, pix) + catalogue(sd, pix)) * Params.y;

    // Earendil keeps to the sun's daily path
    float a = -Params.x, c = cos(a), s = sin(a);
    vec3 dir = vec3(c * view.x - s * view.y, s * view.x + c * view.y, view.z);

    // Earendil: one star trailing the sun along its path, the evening star after sunset and the morning star before dawn
    vec3 star = normalize(vec3(0.643, 0.766, 0.12));
    float cosA = dot(dir, star);
    if (cosA > 0.995 && Params.z > 0.0) {
        vec3 right = normalize(cross(star, vec3(0.0, 0.0, 1.0)));
        vec3 up = cross(right, star);
        vec2 q = vec2(dot(dir, right), dot(dir, up));
        float r = length(q);
        float glow = exp(-r * r / 0.0000035) + 0.35 * exp(-r / 0.004);
        float rays = 0.0;
        for (int i = 0; i < 4; i++) {
            float a = float(i) * 0.785398;
            vec2 axis = vec2(cos(a), sin(a));
            float along = abs(dot(q, axis)), across = abs(dot(q, vec2(-axis.y, axis.x)));
            rays += exp(-along / (i % 2 == 0 ? 0.018 : 0.009)) * exp(-across / 0.00045);
        }
        rgb += vec3(0.85, 0.92, 1.0) * (glow * 1.6 + rays * 0.9) * Params.z;
    }
    fragColor = vec4(rgb, 1.0);
}
