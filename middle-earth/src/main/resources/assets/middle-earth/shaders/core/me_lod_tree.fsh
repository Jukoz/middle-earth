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

in vec2 texCoord;
in vec3 tint;
in vec3 lit;
in vec3 relPos;

uniform sampler2D TreeAtlas;
uniform sampler2D MaskSampler;

out vec4 fragColor;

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

void main() {
    // sampled before any discard so the mip choice has its derivatives
    vec4 tex = texture(TreeAtlas, texCoord);
    float dith = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float thr = Fade.x;
    if (Fade.z > 0.5) {
        vec2 qd = step(Rect.xy + Rect.z, relPos.xz + Camera.xz);
        thr = Quad[int(qd.x) + 2 * int(qd.y)];
    }
    if (Fade.y > 0.5 ? dith < thr : dith >= thr) discard;
    // atlas alpha: 0 empty, 0.6 a leaf taking the biome tint, 1 anything else (half coverage of a leaf is 0.3)
    if (tex.a < 0.3) discard;
    if (length(relPos.xz) < Spare0.x) discard;
    vec2 m = (relPos.xz + Camera.xz - Spare0.yz) / Spare0.w;
    bool band = Spare1.x > 0.0 && length(relPos) > Spare1.x;
    if (!band && m.x > 0.0 && m.y > 0.0 && m.x < 1.0 && m.y < 1.0) {
        // past the band the real trees alone (blue: two rings inside the drawn chunks)
        if (texture(MaskSampler, m).b > 0.5) discard;
        // the world's last drawn rings (two chunks out from those the mask hides): real trees stand here too, so the
        // card thins out by dither towards the fully drawn chunks instead of overlapping whole and then cutting off
        float near = handover(m * (Spare0.w / 16.0)) * 0.5;
        if (near < 1.0 && dith2(gl_FragCoord.xy) >= near) discard;
    }

    float leaf = 1.0 - smoothstep(0.7, 0.9, tex.a);
    vec4 color = vec4(tex.rgb * mix(vec3(1.0), tint, leaf) * lit, 1.0);
    vec3 world = relPos + Camera.xyz;
    float dist = length(relPos);

    vec2 wv = world.xz / 900.0;
    float vary = sin(wv.x * 1.7 + sin(wv.y * 1.3)) * sin(wv.y * 1.9 + sin(wv.x * 1.1)) + 0.5 * sin(wv.x * 4.3 - wv.y * 3.7);
    color.rgb *= 1.0 + 0.05 * vary * smoothstep(1500.0, 4000.0, dist);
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
