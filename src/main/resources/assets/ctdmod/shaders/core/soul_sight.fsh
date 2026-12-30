#version 150

// The world as a soul sees it (see SoulSight.java). The middle stays clear: one must be able to explore.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Seen;     // 0 to 1
uniform float Wave;     // how much the player lets the screen move
uniform float Aspect;

in vec2 place;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + 1.0), f.x), f.y);
}

float mist(vec2 p) {
    return noise(p) * 0.55 + noise(p * 2.1 + 7.3) * 0.30 + noise(p * 4.3 + 1.7) * 0.15;
}

void main() {
    float time = GameTime * 1200.0;
    float far = length(place * vec2(0.92, 1.0));
    float edge = smoothstep(0.70, 1.45, far) * Seen;
    vec2 p = place * vec2(Aspect, 1.0);

    vec2 drift = vec2(noise(p * 2.5 + time * 0.35), noise(p * 2.5 - time * 0.30 + 9.0)) - 0.5;
    vec2 uv = place * 0.5 + 0.5 + drift * 0.030 * edge * Wave;
    // the colours part a little towards the edges
    vec2 part_ = place * 0.0035 * edge * Wave;
    vec3 world = vec3(texture(Sampler0, uv + part_).r, texture(Sampler0, uv).g, texture(Sampler0, uv - part_).b);

    float grey = dot(world, vec3(0.30, 0.59, 0.11));
    vec3 cold = mix(vec3(grey), world, 0.42) * vec3(0.92, 1.06, 1.24) + vec3(0.012, 0.024, 0.050);
    world = mix(world, cold, Seen);

    float cloud = mist(p * 1.5 + vec2(time * 0.05, -time * 0.08) + drift);
    float veil = edge * smoothstep(0.30, 0.75, cloud + 0.25 * edge);
    world *= 1.0 - 0.20 * edge;
    world = mix(world, vec3(0.52, 0.76, 0.98), veil * 0.42);
    // the moment it leaves
    world += vec3(0.65, 0.85, 1.0) * pow(1.0 - abs(2.0 * Seen - 1.0), 2.0) * 0.16;
    fragColor = vec4(world, 1.0);
}
