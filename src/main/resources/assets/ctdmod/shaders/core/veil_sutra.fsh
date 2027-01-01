#version 150

// Shaolin: bands of golden sutras turn round the one who looks, closer and closer, until nothing else is seen. Then they go as dust of gold.
#moj_import <ctdmod:veil.glsl>

uniform sampler2D Sampler1;                              // see tools/models3d/sutra_glyphs.py

const int BANDS = 11;
const float SIGNS = 224.0;
const vec3 GOLD = vec3(1.0, 0.74, 0.28);

// How deep in the strokes of a character, 0.5 on their edge. q: 0 to 1 in its square, y upwards.
float written(float which, vec2 q) {
    if (min(min(q.x, q.y), 1.0 - max(q.x, q.y)) < 0.01) {
        return 0.0;
    }
    which = mod(which, SIGNS);
    return texture(Sampler1, (vec2(mod(which, 16.0), floor(which / 16.0)) + vec2(q.x, 1.0 - q.y)) / 16.0).r;
}

// A band of silk, dark, edged and written with gold. y: -1 to 1 across it, x along it, in its half widths.
vec3 silk(vec2 b, float first, float lit) {
    vec3 c = mix(vec3(0.115, 0.050, 0.018), vec3(0.210, 0.100, 0.034), 0.5 + 0.5 * cloud(b * vec2(0.9, 3.0)));
    c *= 0.94 + 0.06 * sin(b.y * 95.0);
    float x = b.x / 1.62;
    float ink_ = written(first - floor(x), vec2((fract(x) - 0.5) * 1.62 / 1.44 + 0.5, b.y / 1.44 + 0.5));
    float runs = pow(0.5 + 0.5 * sin(b.x * 0.35 - Time * 2.6 + first), 5.0);
    c += GOLD * smoothstep(0.10, 0.5, ink_) * 0.16 * lit;
    c = mix(c, (GOLD * (0.80 + 0.55 * runs) + vec3(0.25, 0.22, 0.14) * runs) * lit, smoothstep(0.46, 0.54, ink_));
    float rim = abs(abs(b.y) - 0.90);
    return mix(c, GOLD * (0.55 + 0.30 * sin(b.x * 0.6 + b.y)) * lit, smoothstep(0.055, 0.025, rim));
}

vec3 scene(vec2 p, float cover, vec3 behind) {
    vec3 c = behind;
    float row = floor(p.y / 0.118 + 0.5);                // far away, rows on rows
    float way = mod(row, 2.0) * 2.0 - 1.0;
    float comes = smoothstep(0.42, 0.86, cover + 0.10 * (hash(vec2(row, 4.0)).x - 0.5));
    float round_ = asin(clamp(p.x / (Wide * 0.5 + 0.35), -1.0, 1.0)) * (Wide * 0.5 + 0.35);
    if (way * p.x < (comes * 2.0 - 1.0) * (Wide * 0.5 + 0.05)) {
        vec2 b = vec2(round_ + way * Time * 0.06, p.y - row * 0.118) / 0.059;
        c = silk(b, row * 29.0, 0.62) * (0.50 + 0.30 * exp(-dot(p, p) * 2.0)) * smoothstep(1.05, 0.90, abs(b.y));
    }
    for (int i = 0; i < BANDS; i++) {
        float n = float(i);
        vec3 own = hash(vec2(n, 7.0));
        float side = mod(n, 2.0) * 2.0 - 1.0;
        float start = 0.055 * n;
        float e = smoothstep(start, start + 0.30, cover);
        float half_ = 0.046 + 0.0036 * n;
        vec2 f = turned(p, side * (0.10 + 0.55 * own.x));
        float bow = (own.y - 0.5) * 0.9;                 // it turns round the one who looks: seen as an arc
        float off = (fract(n * 0.618) - 0.5) * 1.02;
        float y = f.y - off - bow * (f.x * f.x - 0.25) - 0.012 * sin(f.x * 5.0 + Time * 1.3 + n * 2.0);
        float slope = 2.0 * bow * f.x;
        y /= sqrt(1.0 + slope * slope);
        float reach = length(vec2(Wide, 1.0)) * 0.5 + 0.15;
        float head = (e * 2.0 - 1.0) * reach - side * f.x;
        float shade = smoothstep(half_ + 0.050, half_ - 0.01, abs(y + 0.010)) * smoothstep(-0.03, 0.06, head);
        c *= 1.0 - 0.60 * shade * step(0.001, e);
        if (abs(y) < half_ && head > 0.0 && e > 0.0) {
            float turn = asin(clamp(f.x / (reach + 0.1), -1.0, 1.0)) * (reach + 0.1);
            vec2 b = vec2(turn * (1.0 + 0.25 * bow * bow) + side * Time * (0.16 + 0.10 * own.z), y) / half_;
            vec3 s = silk(b, n * 41.0, 1.0);
            s *= 0.62 + 0.45 * cos(f.x / reach * 1.35) + 0.10 * (1.0 - abs(b.y));
            c = s + GOLD * exp(-head * 22.0) * 0.9;
        }
    }
    return c;
}

// The word of the Buddha, in a ring of light.
vec3 seal(vec2 p, vec3 c, float shown) {
    float r = length(p);
    c *= 1.0 - 0.80 * shown * smoothstep(0.34, 0.20, r);
    vec2 q = p / 0.36 + 0.5;
    float ink_ = min(min(q.x, q.y), 1.0 - max(q.x, q.y)) < 0.01 ? 0.0 : texture(Sampler1, vec2(q.x * 0.125, 0.875 + (1.0 - q.y) * 0.125)).r;
    vec3 white = mix(GOLD, vec3(1.0, 0.95, 0.78), 0.55 + 0.25 * sin(Time * 2.4));
    c += GOLD * (smoothstep(0.0, 0.5, ink_) * 0.45 + exp(-abs(r - 0.262) * 46.0) * 0.55 + exp(-r * 5.5) * 0.22) * shown;
    c = mix(c, white, smoothstep(0.47, 0.53, ink_) * shown);
    float a = atan(p.y, p.x) + Time * 0.12;
    float beads = length(vec2((fract(a / 6.2831853 * 36.0) - 0.5) * 0.0482, r - 0.285)) - 0.0078;
    c = mix(c, white, (ink(abs(r - 0.262) - 0.0032) + ink(beads)) * shown);
    return c;
}

void main() {
    vec2 p = here();
    float r = length(p);
    if (Leaving < 0.5) {
        float warm = smoothstep(0.0, 0.7, Cover);
        vec3 c = game(p) * mix(vec3(1.0), vec3(0.52, 0.38, 0.20), warm);
        c = scene(p, Cover, c);
        fragColor = vec4(seal(p, c, smoothstep(0.80, 1.0, Cover)), 1);
        return;
    }
    float q = 1.0 - Cover;
    float ash = cloud(p * 4.5 + 2.0) * 0.55 + noise(p * 38.0) * 0.20;
    float d = ash + r * 0.55 - q * 1.55 + 0.10;          // it goes from the middle
    vec2 blown = p - p * 0.10 * smoothstep(0.35, 0.0, d) * q;
    vec3 c = seal(blown, scene(blown, 1.0, vec3(0)), 1.0 - smoothstep(0.0, 0.22, q));
    float some = smoothstep(0.0, 0.05, q);
    c += (GOLD * exp(-max(d, 0.0) * 16.0) * 1.1 + vec3(1.0, 0.95, 0.80) * exp(-abs(d) * 110.0)) * some;
    vec3 under = game(p) + GOLD * exp(min(d, 0.0) * 5.0) * 0.55 * smoothstep(1.0, 0.45, q);
    c = mix(under, c, smoothstep(-0.006, 0.006, d));
    for (int i = 0; i < 3; i++) {                        // dust of gold, carried outwards
        float n = 15.0 + 11.0 * float(i);
        vec2 s = p * (1.0 - 0.38 * q) * n + vec2(0.9 * sin(Time * 0.9 + p.y * 4.0), -Time * (1.2 + 0.5 * float(i)));
        vec3 own = hash(floor(s) + 19.0 * float(i));
        float spot = length(fract(s) - 0.2 - 0.6 * own.xy);
        float twinkle = 0.45 + 0.55 * sin(Time * 7.0 + own.x * 60.0);
        c += mix(GOLD, vec3(1.0, 0.95, 0.8), own.y) * step(0.52, own.z) * (exp(-spot * 20.0) + smoothstep(0.09, 0.04, spot)) * twinkle
                * smoothstep(0.55, 0.0, abs(d + 0.18)) * some * smoothstep(1.0, 0.72, q);
    }
    fragColor = vec4(c, 1);
}
