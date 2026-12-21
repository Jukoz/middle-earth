#version 330

// One rounded proxy per nearby entity, stretched to its box, for the near cascade
layout(std140) uniform MeShadowEntities {
    mat4 LightMat;
    vec4 Ent[128];   // per entity: centre against the cascade anchor, then radii
};

in vec3 Position;

void main() {
    vec4 c = Ent[gl_InstanceID * 2];
    vec4 r = Ent[gl_InstanceID * 2 + 1];
    gl_Position = LightMat * vec4(c.xyz + Position * r.xyz, 1.0);
}
