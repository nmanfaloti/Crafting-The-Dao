#version 150

// A black hole (see BlackHoleLens.java): it bends the image of the world round it, and a disc of fire circles it.
uniform sampler2D Sampler0;                              // the screen, before it
uniform float GameTime;

in vec2 at;                                              // -1 to 1
in vec4 tint;
in float tilt;                                           // how open the disc looks, from the side (0) to above (1)
out vec4 fragColor;

const float CORE = 0.20;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float soft(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

// Fire that circles at this distance: the nearer the faster. a: angle, in turns.
vec3 disc(float far, float a, float t) {
    float in_ = smoothstep(CORE * 1.25, CORE * 1.55, far) * smoothstep(CORE * 4.0, CORE * 2.1, far);
    // turning faster inside winds the fire up without end: two winds, each unwound while the other is seen
    float n = 0.0;
    for (int i = 0; i < 2; i++) {
        float wind = fract(t * 0.16 + 0.5 * float(i));
        float run = t * 0.05 + (wind - 0.5) * 0.045 / pow(max(far, 0.05), 1.5);
        vec2 q = vec2(cos((a - run) * 6.2832), sin((a - run) * 6.2832));
        float fire = soft(q * 2.6 + far * 9.0 + 17.0 * float(i)) * 0.55 + soft(q * 6.0 + far * 19.0) * 0.45;
        n += fire * (1.0 - abs(2.0 * wind - 1.0));
    }
    vec3 tone = mix(vec3(1.0, 0.93, 1.0), tint.rgb, smoothstep(CORE * 1.4, CORE * 2.7, far));
    return tone * in_ * (0.25 + 1.25 * n * n) * 1.5;
}

void main() {
    float t = GameTime * 1200.0;
    float r = length(at);
    float edge = smoothstep(1.0, 0.55, r) * tint.a;
    // light passing near it is bent: what is seen there comes from the other side
    vec2 bend = -at * (CORE * CORE * 1.9 / max(r * r, 1e-4)) * edge;
    mat2 grid = mat2(dFdx(at), dFdy(at));
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 shift = inverse(grid) * bend / size;
    vec2 here = gl_FragCoord.xy / size;
    vec3 behind = vec3(texture(Sampler0, here + shift * 1.05).r, texture(Sampler0, here + shift).g, texture(Sampler0, here + shift * 0.95).b);
    behind *= mix(1.0, smoothstep(CORE, 0.95, r) * 0.80 + 0.12, edge);                          // it drinks the light around

    vec3 light = behind;
    float open = mix(0.13, 0.95, tilt);
    vec2 flat_ = vec2(at.x, at.y / open);
    float far = length(flat_);
    float turn_ = atan(flat_.y, flat_.x) / 6.2832;
    float bright = 1.0 - 0.45 * at.x / max(r, 1e-3);     // the side that comes nearer is brighter
    // the far half of the disc, seen over and under the hole by the bending of its light
    light += disc(r * 1.02, turn_ + 0.2, t) * (1.0 - tilt) * 0.55 * bright * edge;
    if (at.y > 0.0) {
        light += disc(far, turn_, t) * bright * edge;
    }
    float ball = smoothstep(CORE + 0.006, CORE - 0.006, r);
    light = mix(light, vec3(0.0), ball * smoothstep(0.0, 0.25, tint.a));
    light += mix(tint.rgb, vec3(1.0), 0.8) * exp(-abs(r - CORE * 1.05) * 75.0) * (0.9 + 0.2 * sin(t * 3.0)) * edge;       // the last light that turns round it
    if (at.y <= 0.0) {
        light += disc(far, turn_, t) * bright * edge;    // the near half passes in front
    }
    fragColor = vec4(light, 1.0);
}
