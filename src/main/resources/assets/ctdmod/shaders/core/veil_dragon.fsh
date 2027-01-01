#version 150

// Namgung: an azure storm closes around its eye, from which a dragon comes (see DragonVeil.java). When it has passed, the eye opens.
#moj_import <ctdmod:veil.glsl>

const vec2 EYE = vec2(0.0, 0.16);

float bolt(vec2 p, float seed) {
    float x = (hash(vec2(seed, 1.0)).x - 0.5) * Wide * 1.1 + (p.y - 0.5) * (hash(vec2(seed, 2.0)).x - 0.5) * 0.9;
    x += (noise(vec2(p.y * 6.0, seed)) - 0.5) * 0.22 + (noise(vec2(p.y * 24.0, seed + 5.0)) - 0.5) * 0.055 + (noise(vec2(p.y * 80.0, seed + 9.0)) - 0.5) * 0.014;
    return abs(p.x - x);
}

vec3 storm(vec2 p, out float thick) {
    vec2 m = (p - EYE) * vec2(0.80, 1.0);
    float r = length(m);
    float turn = 1.15 / (r + 0.30) + Time * 0.22;        // it turns faster near its eye
    vec2 s = turned(m, turn);
    vec2 w = s * 2.3 + vec2(0.0, 3.0);
    float warp = cloud(w * 1.2 + 4.0);
    float n = cloud(w + 1.5 * vec2(warp, cloud(w - 6.0)));
    float lit = cloud(w + 1.5 * vec2(warp, cloud(w - 6.0)) + turned(vec2(-0.10, 0.16), turn));
    thick = n;
    vec3 c = mix(vec3(0.014, 0.032, 0.085), vec3(0.120, 0.270, 0.560), smoothstep(0.30, 0.78, n));
    c += clamp((n - lit) * 2.6, -0.10, 0.42) * vec3(0.42, 0.68, 1.0);
    c += vec3(0.30, 0.62, 1.0) * exp(-r * 4.6) * (0.55 + 0.55 * n) + vec3(0.85, 0.95, 1.0) * exp(-r * 13.0) * 0.55;
    for (int i = 0; i < 2; i++) {
        float clock = Time * 1.35 + 0.5 * float(i);
        float when = fract(clock), seed = floor(clock) + 40.0 * float(i);
        float flash = (exp(-when * 9.0) + 0.55 * exp(-abs(when - 0.16) * 40.0)) * step(0.35, hash(vec2(seed, 3.0)).x);
        float d = bolt(p, seed);
        float ends = smoothstep(-0.42, -0.10, p.y + 0.25 * hash(vec2(seed, 4.0)).x);
        c += flash * ends * (vec3(0.90, 0.96, 1.0) * smoothstep(0.0042, 0.0012, d) + vec3(0.25, 0.52, 1.0) * exp(-d * 26.0) * 0.55);
        c += flash * vec3(0.10, 0.20, 0.42) * smoothstep(0.35, 0.8, n) * exp(-d * 2.2);
    }
    return c * (1.0 - 0.45 * smoothstep(0.45, 1.1, length(p)));
}

void main() {
    vec2 p = here();
    float n;
    vec3 c = storm(p, n);
    float r = length((p - EYE) * vec2(0.80, 1.0));
    float d;                                             // above 0 where the storm is
    if (Leaving < 0.5) {
        d = r - mix(1.30, -0.45, smoothstep(0.0, 0.78, Cover)) + (n - 0.5) * 0.85;
    } else {
        d = r - mix(-0.45, 1.50, smoothstep(0.22, 1.0, 1.0 - Cover)) + (n - 0.5) * 0.85;
    }
    float shut = smoothstep(0.0, 0.6, Cover);
    vec2 pull = normalize(p - EYE + 1e-4) * 0.030 * smoothstep(0.35, 0.0, abs(d));       // what is seen bends at its edge
    vec3 under = game(p + pull) * mix(vec3(1.0), vec3(0.50, 0.62, 0.86), shut);
    under += vec3(0.20, 0.45, 0.90) * exp(min(d, 0.0) * 9.0) * 0.30 * shut;
    fragColor = vec4(mix(under, c, max(smoothstep(-0.02, 0.24, d), smoothstep(0.90, 0.98, Cover))), 1);
}
