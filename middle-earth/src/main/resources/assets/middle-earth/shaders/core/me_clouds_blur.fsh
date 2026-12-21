#version 330

// Lays the clouds over the frame through a small soft blur that smooths the march's grain; taps on a different
// surface (a mountain edge against sky) are left out so the blur never haloes onto terrain.
uniform sampler2D CloudSampler;
uniform sampler2D DepthSampler;
uniform sampler2D LodDepthSampler;

in vec2 texCoord;
out vec4 fragColor;

// a rough distance key: the world's own depth first, and where that is open sky the far land's, so a far hill's
// edge against the sky is an edge too
float far(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    if (d < 1.0) return 1.0 / max(1.0 - d, 1e-6);
    float l = texture(LodDepthSampler, uv).r;
    return l < 1.0 ? 1e7 / max(1.0 - l, 1e-6) : 1e15;
}

void main() {
    vec2 px = 1.0 / vec2(textureSize(CloudSampler, 0));
    float d0 = far(texCoord);
    vec4 sum = vec4(0.0);
    float wsum = 0.0;
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            vec2 uv = texCoord + vec2(x, y) * px;
            float d = far(uv);
            float same = abs(d - d0) <= 0.08 * max(d, d0) ? 1.0 : 0.0;
            float w = exp(-float(x * x + y * y) / 3.0) * same;
            sum += texture(CloudSampler, uv) * w;
            wsum += w;
        }
    }
    fragColor = sum / max(wsum, 1e-4);
    // the depth the clouds layer sorts by (only written with improved transparency): about eight blocks out, so the
    // clouds lie over water and far particles while rain right at the eye stays in front; never behind the land here
    gl_FragDepth = min(texture(DepthSampler, texCoord).r, 1.0 - 0.05 / 8.0);
}
