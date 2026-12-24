#version 330

// Hi-Z: the 512 x 144 target holds two 256 x 144 images side by side. Each texel of the left one keeps the farthest
// depth of the screen pixels it covers, the right one the nearest. Their bits are stored whole in RGBA8, so the copy
// back to the CPU (HiZ.java) gets the exact value
uniform sampler2D DepthSampler;

out vec4 fragColor;

void main() {
    ivec2 size = textureSize(DepthSampler, 0);
    ivec2 cell = ivec2(gl_FragCoord.xy);
    bool nearest = cell.x >= 256;
    if (nearest) cell.x -= 256;
    ivec2 lo = cell * size / ivec2(256, 144);
    ivec2 hi = max((cell + 1) * size / ivec2(256, 144), lo + 1);
    float far = 0.0, near = 1.0;
    for (int y = lo.y; y < hi.y; y++)
        for (int x = lo.x; x < hi.x; x++) {
            float d = texelFetch(DepthSampler, ivec2(x, y), 0).r;
            far = max(far, d);
            near = min(near, d);
        }
    uint bits = floatBitsToUint(nearest ? near : far);
    fragColor = vec4(float(bits & 255u), float((bits >> 8u) & 255u), float((bits >> 16u) & 255u), float(bits >> 24u)) / 255.0;
}
