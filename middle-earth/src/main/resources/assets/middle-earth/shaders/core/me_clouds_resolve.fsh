#version 330

// Blends this frame's half-resolution clouds into last frame's, found where the cloud sat on screen then. The march
// jitters its start every frame, so the blend averages the grain away; the old value is clamped to this frame's
// neighbourhood so a moving camera or a hill sliding in front never leaves a ghost.
uniform sampler2D CurrentSampler;
uniform sampler2D HistorySampler;
uniform sampler2D DepthSampler;

layout(std140) uniform MeResolve {
    mat4 InvViewProj;
    mat4 PrevViewProj;
    vec4 Camera;      // xyz now, w: history usable
    vec4 PrevCamera;  // xyz last frame, w: 0, or 1 + which pixel of each 2x2 block a quarter march took this frame
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 px = 1.0 / vec2(textureSize(CurrentSampler, 0));
    // a quarter march: this frame's samples sit on one pixel of each 2x2 block, read where they were taken
    float q = PrevCamera.w;
    vec2 outSize = vec2(textureSize(HistorySampler, 0));
    int qi = int(q + 0.5) - 1;
    vec2 qoff = q > 0.5 ? (vec2(float(qi & 1), float(qi >> 1)) - 0.5) / outSize : vec2(0.0);
    vec4 cur = texture(CurrentSampler, texCoord - qoff);
    vec4 lo = cur, hi = cur;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec4 c = texture(CurrentSampler, texCoord - qoff + vec2(x, y) * px);
            lo = min(lo, c);
            hi = max(hi, c);
        }
    }
    if (Camera.w < 0.5) {
        fragColor = cur;
        return;
    }
    // the cloud's own distance is not kept: it is taken where the ray meets the middle of the main layer, or the
    // ground if that comes first (mist and low cloud lie on it), or for a ray looking down past the loaded world,
    // the lowlands' level. A wrong guess slid the history as the eye rose or sank, and the clouds swam with it
    vec2 xy = texCoord * 2.0 - 1.0;
    vec4 nearP = InvViewProj * vec4(xy, -1.0, 1.0);
    vec4 farP = InvViewProj * vec4(xy, 0.999, 1.0);
    vec3 dir = normalize(farP.xyz / farP.w - nearP.xyz / nearP.w);
    float t = abs(dir.y) > 1e-3 ? (380.0 - Camera.y) / dir.y : -1.0;
    t = t > 0.0 ? clamp(t, 150.0, 6000.0) : 4000.0;
    float depth = texture(DepthSampler, texCoord).r;
    if (depth < 1.0) {
        vec4 hit = InvViewProj * vec4(xy, depth * 2.0 - 1.0, 1.0);
        t = min(t, length(hit.xyz / hit.w));
    } else if (dir.y < -1e-3 && Camera.y > 70.0) {
        t = min(t, (70.0 - Camera.y) / dir.y);
    }
    vec3 world = Camera.xyz + dir * t;
    vec4 prev = PrevViewProj * vec4(world - PrevCamera.xyz, 1.0);
    vec2 puv = prev.xy / prev.w * 0.5 + 0.5;
    if (prev.w <= 0.0 || any(lessThan(puv, vec2(0.0))) || any(greaterThan(puv, vec2(1.0)))) {
        fragColor = cur;
        return;
    }
    vec4 old = clamp(texture(HistorySampler, puv), lo, hi);
    // in a quarter march the pixel marched this frame takes more of it, the other three lean on their history
    float k = 0.15;
    if (q > 0.5) {
        ivec2 ip = ivec2(texCoord * outSize) & 1;
        k = ip.x + ip.y * 2 == qi ? 0.35 : 0.08;
    }
    fragColor = mix(old, cur, k);
}
