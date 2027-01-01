#version 150

// Namgung: clouds close, a huge sword falls from the sky, and the screen opens along its blade.
// The sword itself is a model, at the same times: see SkySwordVeil.java.
#moj_import <ctdmod:veil.glsl>

const float TIP = -0.43;

float heaps(vec2 p) {
    vec2 w = p * 1.5 + vec2(Time * 0.07, -Time * 0.03);
    return cloud(w + 0.7 * vec2(cloud(w + 3.0), cloud(w + 8.0)));
}

vec3 clouds(vec2 p) {
    float n = heaps(p);
    float lit = heaps(p + vec2(0.035, 0.060));                                           // less cloud towards the light: brighter
    vec3 c = mix(vec3(0.34, 0.54, 0.86), vec3(0.83, 0.91, 0.99), smoothstep(0.30, 0.66, n + 0.14 * p.y));
    c += clamp((n - lit) * 1.9, -0.20, 0.22) * vec3(1.0, 0.94, 0.84);
    return c * (0.96 + 0.10 * p.y);
}

vec3 halo(vec2 p, float power) {
    float y = max(max(TIP - p.y, p.y - 0.45), 0.0);
    float d = length(vec2(max(abs(p.x) - 0.06, 0.0), y));
    return vec3(0.45, 0.72, 1.0) * exp(-d * 9.0) * power;
}

void main() {
    vec2 p = here();
    if (Leaving < 0.5) {
        float shut = smoothstep(0.0, 0.62, Cover);
        float from = Wide * 0.5 - abs(p.x);
        float n = heaps(p);
        float d = shut * (Wide * 0.5 + 0.55) - from - 0.50 * (1.0 - n) + 0.08 * (0.5 - p.y) * shut;
        float there = max(smoothstep(0.0, 0.14, d), smoothstep(0.60, 0.70, Cover));
        vec3 c = mix(game(p) * mix(1.0, 0.72, shut), clouds(p), there);
        float falls = clamp((Cover - 0.58) / 0.24, 0.0, 1.0);
        float after = clamp((Cover - 0.82) / 0.18, 0.0, 1.0);
        vec2 s = p - vec2(0.0, 1.5 * (1.0 - falls * falls) - 0.02 * sin(after * 9.4) * (1.0 - after));
        float hit = step(0.001, after) * (1.0 - after);
        c += vec3(0.60, 0.80, 1.0) * exp(-abs(p.x) * 26.0) * falls * (1.0 - falls) * 2.2;
        c += vec3(0.75, 0.90, 1.0) * hit * (0.55 * exp(-length(p - vec2(0.0, TIP)) * 2.6) + exp(-pow((length(p - vec2(0.0, TIP)) - after * 1.6) * 10.0, 2.0)) * 0.6);
        c += halo(s, 0.50) * falls;
        fragColor = vec4(c, 1);
        return;
    }
    float q = 1.0 - Cover;
    float opens = smoothstep(0.10, 1.0, q);
    float half_ = opens * opens * (Wide * 0.5 + 0.30);
    float side = p.x < 0.0 ? -1.0 : 1.0;
    float rough = (cloud(vec2(p.y * 4.0, 3.0 * clamp(p.x * 8.0, -1.0, 1.0))) - 0.5) * 0.24 * smoothstep(0.0, 0.25, half_);
    float d = abs(p.x) - half_ - rough * step(0.0001, half_);
    vec3 c = clouds(vec2(p.x - side * half_, p.y));
    float cut = smoothstep(0.0, 0.10, q);
    float fade = 1.0 - smoothstep(0.55, 1.0, q);
    c += vec3(0.50, 0.78, 1.0) * exp(-max(d, 0.0) * 15.0) * cut * (0.35 + 0.65 * fade);
    vec3 under = game(p) + vec3(0.55, 0.80, 1.0) * exp(min(d, 0.0) * 11.0) * fade * 0.7;
    c = mix(c, under, smoothstep(0.004, -0.004, d) * step(0.0001, half_));
    c += vec3(0.80, 0.92, 1.0) * exp(-abs(p.x) * 90.0) * cut * (1.0 - smoothstep(0.15, 0.45, q)) * 1.2;
    float stays = 1.0 - smoothstep(0.18, 0.50, q);                                       // it turns to light
    c += halo(p, 0.50) * stays;
    fragColor = vec4(c, 1);
}
