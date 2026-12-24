#version 330

// Full resolution: lays the half-resolution sun and AO terms over tagged terrain through a depth-aware 3x3 filter
// (the soft edge), darkening only the share of each pixel's light that came from the sky (and, for light-source
// shadows, the block light the contact pass worked out), then clears the tag.
// Untagged pixels (entities, the sky, anything another mod drew) are left alone.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D ShadowSampler;

layout(std140) uniform MeShadowApply {
    vec4 Lin;   // x, y: the projection's depth terms, z: sun shadow strength, w: AO strength
};

in vec2 texCoord;
out vec4 fragColor;

float viewZ(float d) {
    return -Lin.y / (d * 2.0 - 1.0 + Lin.x);
}

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec4 scene = texelFetch(SceneSampler, p, 0);
    int tag = int(scene.a * 255.0 + 0.5);
    float d = texelFetch(DepthSampler, p, 0).r;
    if (tag >= 128 || d >= 1.0) discard;
    ivec2 full = textureSize(DepthSampler, 0);
    ivec2 hsize = textureSize(ShadowSampler, 0);
    float z0 = viewZ(d);
    float tol = 0.03 * abs(z0) + 0.08;
    ivec2 h = p / 2;
    vec3 acc = vec3(0.0);
    float wsum = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            ivec2 q = clamp(h + ivec2(x, y), ivec2(0), hsize - 1);
            float z = viewZ(texelFetch(DepthSampler, min(q * 2, full - 1), 0).r);
            float w = (x == 0 && y == 0 ? 1.0 : (x == 0 || y == 0 ? 0.6 : 0.36)) / (1.0 + abs(z - z0) / tol * 4.0);
            acc += texelFetch(ShadowSampler, q, 0).rgb * w;
            wsum += w;
        }
    }
    vec3 s = wsum > 1e-4 ? acc / wsum : vec3(1.0);
    float shade = float(tag & 63) / 63.0;
    float light = mix(1.0, shade, (1.0 - s.x) * Lin.z);
    float ao = 1.0 - (1.0 - s.y) * Lin.w;
    fragColor = vec4(scene.rgb * light * ao * s.z, 1.0);
}
