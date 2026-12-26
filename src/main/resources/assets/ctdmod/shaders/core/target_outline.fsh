#version 150

// how far the target is, alone, and how far the scene is
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform mat4 ProjMat;

out vec4 fragColor;

const vec3 PALE = vec3(0.84, 0.94, 0.925);
const float LINE = 0.92;
const float GLOW = 0.3;
// in pixels
const int WIDE = 2;
// the ground just before the feet does not hide the line, a wall does: in blocks, and as a share of the distance
const float ROOM = 1.0;
const float SLOPE = 0.06;

float blocks(float depth) {
    return ProjMat[3][2] / (depth * 2.0 - 1.0 + ProjMat[2][2]);
}

// whether the target is seen there, from a place that is this far
bool shown(ivec2 at, float here) {
    at = clamp(at, ivec2(0), textureSize(Sampler0, 0) - 1);
    float depth = texelFetch(Sampler0, at, 0).r;
    if (depth >= 1.0) {
        return false;
    }
    float far = blocks(depth);
    return blocks(texelFetch(Sampler1, at, 0).r) > far * 0.99 - 0.05 && here > far - max(ROOM, far * SLOPE);
}

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    if (texelFetch(Sampler0, at, 0).r < 1.0) {
        discard;
    }
    float here = blocks(texelFetch(Sampler1, at, 0).r);
    for (int x = -WIDE; x <= WIDE; x++) {
        for (int y = -WIDE; y <= WIDE; y++) {
            if (shown(at + ivec2(x, y), here)) {
                fragColor = vec4(PALE, LINE);
                return;
            }
        }
    }
    float near = 0.0;
    for (int i = 0; i < 8; i++) {
        vec2 way = vec2(cos(float(i) * 0.7854), sin(float(i) * 0.7854));
        near += shown(at + ivec2(round(way * 4.0)), here) ? 0.6 : 0.0;
        near += shown(at + ivec2(round(way * 6.5)), here) ? 0.4 : 0.0;
    }
    if (near <= 0.0) {
        discard;
    }
    fragColor = vec4(PALE, GLOW * min(1.0, near / 3.0));
}
