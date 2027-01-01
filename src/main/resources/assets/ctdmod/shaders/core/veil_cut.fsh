#version 150

// Dongying: silence, a single stroke of a blade, and the screen slides in two on a night of full moon. A second stroke cuts the moon, and it opens.
#moj_import <ctdmod:veil.glsl>

const float COMES = 0.42;                                // the way of each stroke, in radians
const float GOES = -0.30;

// Silver grass that leans in the wind, in front of the night.
float grass(vec2 p, float cells, float high, float seed) {
    float there = 0.0;
    float column = floor(p.x * cells);
    for (int k = -3; k <= 3; k++) {
        float id = column + float(k);
        vec3 own = hash(vec2(id, seed));
        float tall = high * (0.45 + 0.75 * own.x);
        float up = (p.y + 0.5) / tall;
        if (up < 0.0 || up > 1.0) {
            continue;
        }
        float lean = (own.y - 0.35) * 0.16 + 0.018 * sin(Time * 1.5 + id * 0.7) + 0.03;
        float x = (id + own.z) / cells + lean * up * up * (tall / 0.3);
        float plume = own.y > 0.62 ? smoothstep(0.62, 0.78, up) * smoothstep(1.0, 0.86, up) : 0.0;
        float thin = 0.0021 * (1.0 - up) + 0.0007 + plume * (0.0065 + 0.004 * noise(vec2(p.y * 160.0, id)));
        there = max(there, smoothstep(0.0012, -0.0012, abs(p.x - x) - thin));
    }
    return there;
}

vec3 night(vec2 p) {
    vec3 c = mix(vec3(0.040, 0.060, 0.125), vec3(0.006, 0.010, 0.030), smoothstep(-0.45, 0.5, p.y));
    vec2 m = p - vec2(0.0, 0.055);
    float r = length(m);
    c += vec3(0.20, 0.27, 0.42) * exp(-max(r - 0.27, 0.0) * 5.5) * 0.55;
    float seas = smoothstep(0.42, 0.68, cloud(m * 5.2 + 3.7)) * 0.20 + 0.10 * (cloud(m * 17.0) - 0.5);
    vec3 moon = vec3(0.93, 0.945, 0.955) * (1.0 - seas) * (0.90 + 0.10 * smoothstep(0.27, 0.10, r));
    c = mix(c, moon, ink(r - 0.27));
    vec2 star = p * 46.0;
    vec3 own = hash(floor(star));
    c += vec3(0.8, 0.88, 1.0) * step(0.975, own.z) * smoothstep(0.10, 0.0, length(fract(star) - 0.25 - 0.5 * own.xy)) * ink(0.33 - r) * (0.5 + 0.5 * sin(Time * 2.0 + own.x * 50.0));
    float veil = smoothstep(0.50, 0.78, cloud(vec2(p.x * 1.5 - Time * 0.05, p.y * 8.5 + 2.0))) * smoothstep(0.36, 0.05, abs(p.y + 0.03));
    c = mix(c, vec3(0.10, 0.125, 0.20) + vec3(0.18, 0.20, 0.25) * exp(-r * 3.5), veil * 0.72);
    for (int i = 0; i < 2; i++) {                                                        // hills, one behind the other
        float far = float(i);
        float top = -0.235 - 0.085 * far + 0.17 * (cloud(vec2(p.x * (1.15 + 0.6 * far) + far * 7.0, 1.0 + far)) - 0.5);
        c = mix(c, mix(vec3(0.060, 0.080, 0.145), vec3(0.022, 0.032, 0.070), far) + vec3(0.05, 0.06, 0.09) * smoothstep(0.10, 0.0, top - p.y) * (1.0 - far), smoothstep(0.002, -0.002, p.y - top));
    }
    c = mix(c, vec3(0.040, 0.052, 0.090), grass(p, 34.0, 0.24, 3.0));
    return mix(c, vec3(0.006, 0.009, 0.020), grass(p + vec2(0.01, 0.0), 21.0, 0.36, 11.0));
}

void main() {
    vec2 p = here();
    bool goes = Leaving > 0.5;
    float q = goes ? 1.0 - Cover : Cover;
    float angle = goes ? GOES : COMES;
    float waits = goes ? 0.02 : 0.34;                    // the breath held before it is drawn
    float stroke = clamp((q - waits) / 0.10, 0.0, 1.0);
    float parts = clamp((q - waits - 0.17) / (0.97 - waits - 0.17), 0.0, 1.0);
    vec2 f = turned(p, -angle);                          // x along the blade, y across it
    float side = f.y < 0.0 ? -1.0 : 1.0;
    float span = length(vec2(Wide, 1.0)) * 0.5;

    float across = span * 1.1 * parts * parts * parts;
    float slides = 0.030 * smoothstep(0.0, 0.18, parts) + 0.45 * parts * parts;          // they slide first, then fall apart
    vec2 kept = turned(vec2(f.x - side * slides, f.y - side * across), angle);
    float d = abs(f.y) - across;
    float some = step(0.0001, parts);

    vec3 over, under;
    if (goes) {
        over = night(kept);
        under = game(p);
    } else {
        float still = smoothstep(0.0, 0.34, Cover);      // colours and light leave, but for the middle
        vec3 seen = game(kept);
        over = mix(seen, vec3(dot(seen, vec3(0.30, 0.59, 0.11))) * vec3(0.80, 0.90, 1.12), still);
        over *= 1.0 - still * (0.50 + 0.45 * smoothstep(0.10, 0.75, length(kept * vec2(0.75, 1.0))));
        over *= step(abs(kept.x), Wide * 0.5) * step(abs(kept.y), 0.5);
        under = night(p);
    }
    over *= 1.0 - 0.45 * exp(-max(d, 0.0) * 30.0) * some;
    over += vec3(0.70, 0.85, 1.0) * exp(-max(d, 0.0) * 420.0) * some * 0.9;              // the clean edge still shines
    vec3 c = mix(over, under, ink(d) * some);

    float head = mix(span * 1.15, -span * 1.25, stroke);
    float trail = f.x - head;                            // behind the point of the blade
    float fades = 1.0 - smoothstep(0.02, 0.22, parts);
    float line = step(0.0, trail) * step(0.001, stroke) * fades;
    float thin = 0.0011 + 0.0022 * smoothstep(0.7, 0.0, abs(f.x) / span) * (1.0 - smoothstep(0.0, 0.1, parts));
    c += line * (vec3(1.0) * smoothstep(thin + 0.0012, thin - 0.0006, abs(f.y)) + vec3(0.45, 0.68, 1.0) * exp(-abs(f.y) * 75.0) * 0.50);
    float point = length(vec2(trail * 0.30, f.y));
    c += vec3(0.85, 0.94, 1.0) * exp(-point * 42.0) * step(0.001, stroke) * step(stroke, 0.999) * 1.5;
    fragColor = vec4(goes ? c : mix(c, night(p), smoothstep(0.96, 1.0, Cover)), 1);
}
