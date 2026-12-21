#version 330

// Sets the frame's alpha back to 1 where terrain.fsh tagged it, on frames the shadow passes skip (alpha write only)
out vec4 fragColor;

void main() {
    fragColor = vec4(0.0, 0.0, 0.0, 1.0);
}
