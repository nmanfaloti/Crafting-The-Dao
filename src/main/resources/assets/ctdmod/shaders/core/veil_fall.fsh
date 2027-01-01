#version 150

// Namgung: a fall through a clear sky. Clouds rush at the eyes, and the other world is behind the last one.
#moj_import <ctdmod:veil.glsl>

const int LAYERS = 7;
const vec2 DOWN = vec2(0.0, -0.04);                      // where the fall goes
const vec2 SUN = vec2(0.42, 0.30);
const vec3 WARM = vec3(1.0, 0.90, 0.68);

vec3 sky(vec2 p) {
    vec3 c = mix(vec3(0.60, 0.82, 0.98), vec3(0.10, 0.36, 0.80), smoothstep(0.0, 0.95, length(p - DOWN)));
    float s = length(p - SUN);
    return c + WARM * (exp(-s * 5.0) * 0.50 + exp(-s * 26.0) * 0.9);
}

// Towards the light, and nowhere where it is.
vec2 toSun(vec2 p) {
    vec2 d = SUN - p;
    return d / (length(d) + 0.25);
}

// Clouds, one behind the other: each comes from afar, grows, and is passed.
vec3 falling(vec2 p, float deep, vec3 behind, float shown) {
    vec3 c = behind;
    float f = fract(deep), first = floor(deep);
    vec2 m = p - DOWN;
    vec2 light = toSun(p);
    for (int i = LAYERS - 1; i >= 0; i--) {
        float far = (float(i) + 1.0 - f) / float(LAYERS);
        vec3 own = hash(vec2(first + float(i), 3.0));
        vec2 at = turned(m, own.z * 6.28) * far * 5.2;
        vec2 q = at + own.xy * 40.0;
        float n = cloud(q);
        float open = smoothstep(1.3, 0.25, length(at));  // one falls between them
        float a = smoothstep(0.525, 0.70, n - 0.13 * open) * smoothstep(1.0, 0.80, far) * smoothstep(0.02, 0.15, far) * shown;
        float lit = clamp(0.62 + (n - cloud(q + turned(light, own.z * 6.28) * 0.28)) * 2.6, 0.0, 1.0);
        vec3 w = mix(vec3(0.56, 0.70, 0.90), vec3(1.0, 0.985, 0.95), lit);
        w = mix(w, vec3(0.70, 0.86, 0.99), smoothstep(0.25, 1.0, far) * 0.55);
        c = mix(c, w, a);
    }
    float turn = atan(m.y, m.x) * 26.0;                  // the wind
    vec3 own = hash(vec2(floor(turn), 8.0));
    float along = fract(length(m) * 0.55 - deep * 0.9 + own.x);
    float streak = smoothstep(0.16, 0.0, abs(fract(turn) - 0.5)) * smoothstep(0.55, 0.9, along) * smoothstep(1.0, 0.95, along) * step(0.78, own.y);
    return c + vec3(0.22) * streak * smoothstep(0.18, 0.60, length(m)) * shown;
}

void main() {
    vec2 p = here();
    float r = length(p - DOWN);
    float q = 1.0 - Cover;
    float deep = Time * 1.5 + (Leaving < 0.5 ? 1.5 * Cover * Cover : 1.5 + 1.5 * q);
    if (Leaving < 0.5) {
        vec3 under = vec3(0);                            // the ground is left: it shrinks away from the eyes
        float pull = 0.16 * Cover * Cover;
        for (int i = 0; i < 6; i++) {
            under += game(DOWN + (p - DOWN) * (1.0 - pull * float(i) / 5.0)) / 6.0;
        }
        float opens = smoothstep(0.30, 0.85, Cover);
        float gone = smoothstep(-0.18, 0.18, opens * 1.6 - 0.25 - r + (cloud(p * 3.0) - 0.5) * 0.7);
        under = mix(under, sky(p), max(gone, smoothstep(0.80, 0.90, Cover)) * step(0.001, opens));
        fragColor = vec4(falling(p, deep, under, smoothstep(0.03, 0.35, Cover)), 1);
        return;
    }
    vec3 c = falling(p, deep, sky(p), 1.0);
    float near = 1.0 / (1.0 + 3.0 * q);                  // the last cloud, that is pierced
    float n = cloud((p - DOWN) * 3.4 * near + 11.0);
    float lit = clamp(0.66 + (n - cloud((p - DOWN) * 3.4 * near + 11.0 + toSun(p) * 0.25)) * 2.2, 0.0, 1.0);
    vec3 white = mix(vec3(0.68, 0.80, 0.95), vec3(1.0, 0.99, 0.96), lit);
    float fills = smoothstep(0.0, 0.30, q);
    c = mix(c, white, smoothstep(0.0, 0.25, fills * 1.45 - 0.25 - (1.0 - n) * 0.6 + 0.25 * fills));
    float hole = smoothstep(0.28, 0.92, q) * 1.9 - 0.35;
    float seen = smoothstep(-0.12, 0.20, hole - r - (n - 0.5) * 0.9);
    vec3 under = game(DOWN + (p - DOWN) * (1.0 - 0.10 * smoothstep(1.0, 0.3, q)));
    under = mix(under, vec3(1.0, 0.99, 0.96), 0.45 * smoothstep(0.85, 0.35, q));
    c = mix(c, under, max(seen * step(0.28, q), smoothstep(0.90, 1.0, q)));
    fragColor = vec4(c, 1);
}
