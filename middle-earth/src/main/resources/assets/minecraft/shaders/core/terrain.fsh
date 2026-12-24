#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 meRel;
in float meShade;

out vec4 fragColor;

vec4 sampleNearest(sampler2D sampler, vec2 uv, vec2 pixelSize, vec2 du, vec2 dv, vec2 texelScreenSize) {
    // Convert our UV back up to texel coordinates and find out how far over we are from the center of each pixel
    vec2 uvTexelCoords = uv / pixelSize;
    vec2 texelCenter = round(uvTexelCoords) - 0.5f;
    vec2 texelOffset = uvTexelCoords - texelCenter;

    // Move our offset closer to the texel center based on texel size on screen
    texelOffset = (texelOffset - 0.5f) * pixelSize / texelScreenSize + 0.5f;
    texelOffset = clamp(texelOffset, 0.0f, 1.0f);

    uv = (texelCenter + texelOffset) * pixelSize;
    return textureGrad(sampler, uv, du, dv);
}

vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);
    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);
}

// Rotated Grid Super-Sampling
vec4 sampleRGSS(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);

    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    float maxTexelSize = max(texelScreenSize.x, texelScreenSize.y);

    float minPixelSize = min(pixelSize.x, pixelSize.y);

    float transitionStart = minPixelSize * 1.0;
    float transitionEnd = minPixelSize * 2.0;
    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);

    float duLength = length(du);
    float dvLength = length(dv);
    float minDerivative = min(duLength, dvLength);
    float maxDerivative = max(duLength, dvLength);

    float effectiveDerivative = sqrt(minDerivative * maxDerivative);

    float mipLevelExact = max(0.0, log2(effectiveDerivative / minPixelSize));

    float mipLevelLow = floor(mipLevelExact);
    float mipLevelHigh = mipLevelLow + 1.0;
    float mipBlend = fract(mipLevelExact);

    const vec2 offsets[4] = vec2[](
    vec2(0.125, 0.375),
    vec2(-0.125, -0.375),
    vec2(0.375, -0.125),
    vec2(-0.375, 0.125)
    );

    vec4 rgssColorLow = vec4(0.0);
    vec4 rgssColorHigh = vec4(0.0);
    for (int i = 0; i < 4; ++i) {
        vec2 sampleUV = uv + offsets[i] * pixelSize;
        rgssColorLow += textureLod(source, sampleUV, mipLevelLow);
        rgssColorHigh += textureLod(source, sampleUV, mipLevelHigh);
    }
    rgssColorLow *= 0.25;
    rgssColorHigh *= 0.25;

    vec4 rgssColor = mix(rgssColorLow, rgssColorHigh, mipBlend);

    vec4 nearestColor = sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);

    return mix(nearestColor, rgssColor, blendFactor);
}

// integer hash to [0,1): a sine hash loses its low bits at large coordinates and turns to stripes far from spawn
float meHash2(ivec2 c) {
    uint h = uint(c.x) * 0x8da6b343u ^ uint(c.y) * 0xd8163841u;
    h ^= h >> 16; h *= 0x7feb352du; h ^= h >> 15; h *= 0x846ca68bu; h ^= h >> 16;
    return float(h & 0xffffffu) / 16777216.0;
}

void main() {
    // (derivatives first, before any discard)
    vec3 ddx = dFdx(meRel), ddy = dFdy(meRel);
    vec2 dShore = vec2(dFdx(vertexColor.a), dFdy(vertexColor.a)) * -63.75;
    vec4 color = (UseRgss == 1 ? sampleRGSS(Sampler0, texCoord0, 1.0f / TextureSize) : sampleNearest(Sampler0, texCoord0, 1.0f / TextureSize)) * vertexColor;
#ifdef ALPHA_CUTOUT
    // opaque cutout (leaves, plants): a see-through texel is dropped before any further work. This assumes cutout
    // vertex alpha is 1; only water carries a shore distance in it, which the divide below undoes
    if (ALPHA_CUTOUT > 0.3 && color.a < ALPHA_CUTOUT) discard;
#endif
    // Middle-earth: shore waves. Sea water carries its distance to land in the vertex alpha (FluidRendererFlowMixin):
    // crests roll in, bunch up and brighten towards the shore, then break into a wash at the waterline. Their timing
    // matches RiverFlow.wavePhase, which sets off the spray; 170 waves a day, so the day's wrap is seamless
    if (vertexColor.a < 0.9985 && vertexColor.a > 0.7) {
        color.a /= vertexColor.a;
        vec3 wn = normalize(cross(ddx, ddy));
        if (abs(wn.y) > 0.9) {
            float d = (254.0 - vertexColor.a * 255.0) * 0.25;
            vec3 world = meRel - CameraOffset + vec3(CameraBlockPos);
            // foam is worked out per 1/16-block texel: d is carried to the texel centre along its screen gradient
            vec2 wx = ddx.xz, wy = ddy.xz;
            float det = wx.x * wy.y - wx.y * wy.x;
            vec2 grad = abs(det) > 1e-9 ? vec2(dShore.x * wy.y - dShore.y * wx.y, dShore.y * wx.x - dShore.x * wy.x) / det : vec2(0.0);
            vec2 texel = floor(world.xz * 16.0);
            vec2 px = (texel + 0.5) / 16.0;
            d = max(0.0, d + dot(clamp(grad, -1.5, 1.5), px - world.xz));
            float day = GameTime * 170.0;
            float wobble = 0.06 * sin(px.x * 0.43 + px.y * 0.31) + 0.04 * sin(px.x * 0.17 - px.y * 0.53);
            float q = fract(4.0 * log(1.0 + d / 12.0) + day + wobble);
            float crest = max(smoothstep(0.955, 1.0, q), exp(-q * 14.0));
            float along = 0.75 + 0.25 * sin(px.x * 0.11 + px.y * 0.07);
            float amp = (1.0 - smoothstep(9.0, 16.0, d)) * mix(0.35, 1.0, 1.0 - smoothstep(1.5, 8.0, d)) * along;
            float wash = (1.0 - smoothstep(0.4, 2.2, d)) * exp(-fract(day) * 3.5);
            float foam = clamp(crest * amp + wash * 0.9, 0.0, 1.0);
            // three flat tones with a per-texel dither, like a block texture's foam
            float n = meHash2(ivec2(texel));
            float f = foam + (n - 0.5) * 0.4;
            float tone = f > 0.7 ? 1.0 : f > 0.4 ? 0.6 : f > 0.22 ? 0.3 : 0.0;
            float light = clamp(max(vertexColor.r, max(vertexColor.g, vertexColor.b)) / 0.7, 0.0, 1.0);
            color.rgb = mix(color.rgb, vec3(0.92, 0.95, 0.96) * light, tone * 0.85);
            color.a = mix(color.a, 0.95, tone);
        }
    }
    // Middle-earth: a chunk fading in dissolves in over the long-view land behind it instead of fading up from a
    // flat fog-coloured patch, which left a pale strip along the edge of the loaded world while moving
    // with long views on, ChunkVisibility also carries the radius where the world ends (2 x radius + fade): over the
    // last 64 blocks before it the chunks thin out into the far land drawn under them
    float keep = ChunkVisibility;
    if (keep > 1.5) {
        float outer = floor(keep * 0.5);
        // with the far land drawn under it a new section shows at once rather than dithering in: through a fade's
        // holes the far land's smoother, higher surface flickered over the real ground. Only the world's last 32
        // blocks still dissolve into the far land
        keep = 1.0 - smoothstep(outer - 32.0, outer, sphericalVertexDistance);
    }
    // see-through surfaces (water) fade smoothly instead: dithered holes in water showed the far land's water under
    // it as a band of light specks along the chunk line
#if defined(ALPHA_CUTOUT)
    bool seeThrough = ALPHA_CUTOUT <= 0.3;
#else
    bool seeThrough = false;
#endif
    if (seeThrough) {
        color.a *= keep;
    } else if (keep < 1.0 && fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) >= keep) {
        discard;
    }
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    // Middle-earth: once a block is smaller than about a pixel, the bright tops and dark sides of a staircase slope
    // can no longer be told apart and alias into crawling rings; their face shading fades to one even tone there
    // (block size by the shorter pixel side, so surfaces seen edge-on nearby are left alone; cutout plants, which carry
    // no face shade, are skipped)
#ifndef ALPHA_CUTOUT
    float fade = smoothstep(0.45, 1.4, min(length(ddx), length(ddy))) * 0.85;
#else
    float fade = 0.0;
#endif
    if (fade > 0.0) {
        vec3 nn = normalize(cross(ddx, ddy));
        if (dot(nn, meRel) > 0.0) nn = -nn;
        vec3 an = abs(nn);
        float face = an.y > max(an.x, an.z) ? (nn.y > 0.0 ? 1.0 : 0.5) : (an.z > an.x ? 0.8 : 0.6);
        color.rgb = mix(color.rgb, color.rgb * (0.84 / face), fade);
    }
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
    // Middle-earth: opaque terrain tags its alpha for the sun shadow pass, which sets it back to 1: below 128/255,
    // the low six bits the shade multiplier (eased off in fog), bit 6 for cross-shaped plants. Translucent and tripwire keep their alpha
#ifdef ALPHA_CUTOUT
    bool meTag = ALPHA_CUTOUT > 0.3;
#else
    bool meTag = true;
#endif
    if (meTag) {
        float plant = meShade < -0.5 ? 1.0 : 0.0;
        float shade = plant > 0.5 ? -meShade - 1.0 : meShade;
        float fogged = clamp(total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd) * FogColor.a, 0.0, 1.0);
        shade = mix(shade, 1.0, fogged);
        fragColor.a = (plant * 64.0 + floor(clamp(shade, 0.0, 1.0) * 63.0 + 0.5)) / 255.0;
    }
#ifdef ME_OVERDRAW
    // developer view (-Dmiddleearth.overdrawView): each shaded fragment adds a fixed warmth under additive blending
    fragColor = vec4(0.08, 0.04, 0.02, 1.0);
#endif
}
