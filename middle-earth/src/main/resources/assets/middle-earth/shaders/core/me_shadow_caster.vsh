#version 330

#moj_import <minecraft:chunksection.glsl>

// A built section as the sun sees it, placed against the cascade's own anchor so it never meets huge coordinates.
// Anchor.w: 1 where small cross-shaped plants cast (the near cascade), 0 where they are too fine to keep
layout(std140) uniform MeShadowCaster {
    mat4 LightMat;
    ivec4 Anchor;
};

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

out vec2 texCoord0;
flat out int plant;

void main() {
    vec3 an = abs(Normal);
    plant = max(an.x, max(an.y, an.z)) < 0.9 ? 1 : 0;
    gl_Position = LightMat * vec4(Position + vec3(ChunkPosition - Anchor.xyz), 1.0);
    if (plant == 1 && Anchor.w == 0) gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    texCoord0 = UV0;
}
