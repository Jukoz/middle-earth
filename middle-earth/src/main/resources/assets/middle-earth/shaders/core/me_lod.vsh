#version 330

#moj_import <minecraft:fog.glsl>

// Far terrain: absolute positions, made camera-relative here, lit by the same lightmap texel the world's open-sky
// blocks use; the level in the colour's alpha pushes coarser rings a hair deeper so the finer ring wins overlaps.
layout(std140) uniform MeLod {
    mat4 ViewProj;
    vec4 Camera;
    vec4 Mask;     // loaded-chunk mask origin x, z and size in blocks, w: reach
    vec4 Spare0;
    vec4 Spare1;
};

// the sun over the land's baked skyline (TerrainHorizons)
layout(std140) uniform MeHorizonSun {
    vec4 HSun;      // world direction toward the sun or moon, w: strength (0: off)
    vec4 HParams;   // x: shadow depth, y: AO weight, z: on
};

uniform sampler2D LightSampler;

in vec3 Position;
in vec4 Color;
// the skyline: x low byte the horizon angle eastward, high byte westward (0..90 degrees); y low byte sky openness
in ivec2 UV2;

out vec4 vertexColor;
out vec3 relPos;
out float lodLevel;
out float crown;
out float meSun;

void main() {
    vec3 rel = Position - Camera.xyz;
    gl_Position = ViewProj * vec4(rel, 1.0);
    // the alpha byte: level in the low five bits, 32 on a real tree's crown leaves, 96 on its trunk
    float a = floor(Color.a * 255.0 + 0.5);
    float level = mod(a, 32.0);
    gl_Position.z += level * 0.00002 * gl_Position.w;
    vec4 light = texture(LightSampler, vec2(0.5 / 16.0, 15.5 / 16.0));
    vertexColor = vec4(Color.rgb, 1.0) * light;
    relPos = rel;
    lodLevel = level;
    crown = a >= 64.0 ? 2.0 : a >= 32.0 ? 1.0 : 0.0;   // 1 leaves, 2 trunk
    // a ridge between this land and the sun shades it, and a valley sees less sky (not a tree's crown or trunk,
    // which stand above the ground the skyline was baked at)
    meSun = 1.0;
    if (HParams.z > 0.5) {
        int lo = UV2.x & 0xFFFF, hi = UV2.y & 0xFFFF;
        float horizon = float(HSun.x >= 0.0 ? lo & 255 : lo >> 8) / 255.0 * 1.5707963;
        float lit = smoothstep(horizon - 0.012, horizon + 0.012, asin(clamp(HSun.y, -1.0, 1.0)));
        float open = float(hi & 255) / 255.0;
        meSun = (1.0 - HParams.x * HSun.w * (1.0 - lit)) * (crown > 0.5 ? 1.0 : mix(1.0, open, HParams.y));
    }
}
