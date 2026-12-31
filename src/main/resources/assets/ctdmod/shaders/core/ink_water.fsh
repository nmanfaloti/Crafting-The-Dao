#version 150

// The water of the lake of ink (see InkWater.java). In its middle, the two halves, that take each other's place in a wave.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;
uniform float Turns;                                     // how many times they have, and how far the next time is
uniform float Dark;                                      // how dark the sky is made by what goes on, 0 to 1
uniform vec2 Middle;                                     // of the lake, from the eye

in vec3 direction;                                       // from the eye, in blocks
out vec4 fragColor;

const float ARENA = 25.0;
const float RUNS = 0.30;                                 // share of a turn that the wave takes
const float FAR = 95.0;

float noise(vec2 p) {
    return texture(Sampler0, p).r;
}

// Above 0 in the white half: the same as Halves.java
float halves(vec2 p) {
    float f = p.y > 0.0 ? max(p.x, 0.5 - length(p - vec2(0.0, 0.5))) : min(p.x, length(p + vec2(0.0, 0.5)) - 0.5);
    f = min(f, length(p - vec2(0.0, 0.5)) - 0.15);
    return max(f, 0.15 - length(p + vec2(0.0, 0.5)));
}

void main() {
    float t = GameTime * 1200.0;
    vec2 at = direction.xz - Middle;
    float r = length(at);
    float eye = length(direction);

    // slow water: everything on it is bent by it
    vec2 bend = vec2(noise(at * 0.016 + vec2(t * 0.0035, 0.0)), noise(at * 0.016 + vec2(0.4, t * 0.0030))) - 0.5;
    vec2 p = (at + 3.2 * bend) / ARENA;
    float turn = 0.35 * Turns;
    float c = cos(turn), s = sin(turn);
    vec2 q = vec2(c * p.x - s * p.y, s * p.x + c * p.y);
    float f = halves(q);
    float aa = max(fwidth(f), 0.004);
    float white = r < ARENA * 1.02 + 2.0 * bend.x ? smoothstep(-aa, aa, f) : 0.0;

    // the wave that turns them over
    float gone = fract(Turns);
    float front = gone < RUNS ? gone / RUNS * 1.25 * ARENA : 1000.0;
    float over = mod(floor(Turns), 2.0) + step(r + 1.6 * bend.y, front);
    white = r < ARENA * 1.02 + 2.0 * bend.x && mod(over, 2.0) > 0.5 ? 1.0 - white : white;

    // rings and long lines, as a brush draws water
    float wave = noise(at * 0.021 + vec2(t * 0.0060, 0.0)) * 0.55 + noise(at * 0.052 - vec2(0.0, t * 0.0085)) * 0.45;
    float line = smoothstep(0.022, 0.006, abs(wave - 0.47)) * 0.8 + smoothstep(0.016, 0.004, abs(wave - 0.56)) * 0.6 + smoothstep(0.014, 0.004, abs(wave - 0.64)) * 0.5;
    line *= smoothstep(70.0, 12.0, eye);
    float wash = noise(at * 0.035 + 0.3) - 0.5;

    float light = mix(0.055 + 0.05 * max(wash, 0.0), 0.80 + 0.12 * wash, white);
    light = mix(light, mix(0.42, 0.50, white), line * 0.55);
    // the shore of the fight: one white ring
    light = mix(light, 0.88, smoothstep(0.55, 0.30, abs(r + 1.2 * bend.x - ARENA)) * 0.9);
    // the crest of the wave
    float crest = r + 1.6 * bend.y - front;
    light = mix(light, 1.0 - step(0.5, light), smoothstep(1.3, 0.9, abs(crest)));
    light *= 1.0 - 0.45 * Dark;

    // far away, the water goes into the same mist as the sky
    float mist = mix(0.888, 0.089, smoothstep(0.0, 1.0, Fury));
    float low = 1.0 - clamp(-direction.y / max(eye, 0.001), 0.0, 1.0);
    light = mix(light, mist * (1.0 - Dark), smoothstep(28.0, FAR, eye) * smoothstep(0.80, 0.97, low));
    fragColor = vec4(vec3(light) * vec3(0.985, 0.99, 1.015), 1.0);
}
