#version 150

// Dongying: the great wave of a print rises and falls on the one who looks. Under it, the moon through the water.
#moj_import <ctdmod:veil.glsl>

const vec3 LINE = vec3(0.035, 0.070, 0.190);
const vec3 FOAM = vec3(0.960, 0.945, 0.880);
const vec3 PALE = vec3(0.560, 0.720, 0.820);
const vec3 BLUE = vec3(0.120, 0.270, 0.560);
const vec3 DARK = vec3(0.050, 0.120, 0.330);

// The claws of the foam: bubbles set close to one another. Negative inside one.
float bubbles(vec2 p, float cells) {
    p *= cells;
    vec2 cell = floor(p);
    float d = 9.0;
    for (int k = 0; k < 9; k++) {
        vec2 c = cell + vec2(k % 3 - 1, k / 3 - 1);
        vec3 own = hash(c);
        d = min(d, length(p - c - 0.2 - 0.6 * own.xy) - 0.30 - 0.32 * own.z);
    }
    return d / cells;
}

// The wave, its hollow towards the left. Negative inside. Its colours follow the distance to its front.
float wave(vec2 p, float x) {
    vec2 c = p - vec2(x, 0.0);
    float top = (c.y - 0.37 - 0.42 * c.x - 0.10 * sin(c.x * 3.0)) * 0.90;
    float body = max(-c.x - 0.02, top);
    vec2 h = c - vec2(0.02, -0.07);
    float hollow = 0.415 - length(h * vec2(0.92, 1.0));
    float mixed = clamp(0.5 + 0.5 * (body - hollow) / 0.22, 0.0, 1.0);                   // round where they meet
    return mix(hollow, body, mixed) + 0.055 * mixed * (1.0 - mixed);
}

vec3 print_(vec2 p, float d, float flow, float foamy) {
    float in_ = -d;
    float stripes = -flow * 8.5 + 0.22 * sin(p.y * 5.0 + p.x * 2.0);
    float s = fract(stripes);
    vec3 c = mix(DARK, BLUE, step(0.42, s));
    c = mix(c, PALE, step(0.80, s));
    c = mix(c, LINE, smoothstep(0.035, 0.015, abs(s - 0.80)) * 0.8);
    c *= 0.90 + 0.20 * cloud(p * vec2(7.0, 40.0));                                       // the grain of the wood
    float b = bubbles(p, 13.0);
    float foam = in_ - foamy + b * 0.9;
    c = mix(c, LINE, smoothstep(0.007, 0.003, foam));
    vec3 white = mix(FOAM, PALE, smoothstep(0.0035, 0.0015, abs(bubbles(p + 3.0, 16.0))) * 0.75);
    return mix(c, white, ink(foam));
}

vec3 deep(vec2 p) {
    float y = p.y + 0.5;
    vec3 c = mix(vec3(0.015, 0.035, 0.120), vec3(0.070, 0.200, 0.480), y);
    vec2 m = p - vec2(0.0, 0.17);
    m.x += 0.005 * sin(p.y * 46.0 + Time * 2.6) + 0.0025 * sin(p.y * 97.0 - Time * 3.7);
    float r = length(m);
    c += vec3(0.50, 0.68, 0.95) * exp(-r * 4.2) * 0.55;
    c = mix(c, vec3(0.97, 0.97, 0.90), smoothstep(0.172, 0.165, r));
    float a = atan(p.x, 0.75 - p.y);
    float rays = noise(vec2(a * 9.0, Time * 0.35)) * noise(vec2(a * 23.0, Time * 0.5 + 4.0));
    c += vec3(0.35, 0.55, 0.90) * rays * y * 0.55;
    for (int k = 0; k < 3; k++) {                                                        // rows of waves, as on a fabric
        float row = floor((p.y + 0.60) / 0.055) - float(k) + 1.0;
        if (row < 0.0 || row > 5.0) {
            continue;
        }
        vec2 s = vec2(mod(p.x + 0.11 * mod(row, 2.0) + Time * 0.02, 0.22) - 0.11, p.y + 0.60 - row * 0.055 + 0.055);
        float q = length(s);
        if (q < 0.12) {
            vec3 scale = mix(DARK * 0.55, BLUE * 0.75, step(0.5, fract(q / 0.040)));
            c = mix(c, scale, 0.85 * smoothstep(-0.16, -0.42, p.y) * ink(q - 0.118));
        }
    }
    for (int i = 0; i < 2; i++) {
        float n = 6.0 + 5.0 * float(i);
        vec2 s = p * n + vec2(0.25 * sin(Time * 1.7 + p.y * 9.0), -Time * (1.3 + float(i)));
        vec3 own = hash(floor(s) + 17.0 * float(i));
        float d = length(fract(s) - 0.3 - 0.4 * own.xy) - 0.05 - 0.13 * own.z;
        float some = step(0.66, hash(floor(s) + 5.0).y);
        c = mix(c, FOAM, some * 0.75 * smoothstep(0.035, 0.015, abs(d)));
    }
    return c;
}

void main() {
    vec2 p = here();
    if (Leaving < 0.5) {
        float q = Cover * (0.75 + 0.25 * Cover);
        float x = mix(Wide * 0.5 + 0.25, -Wide * 0.5 - 0.55, q);
        float flow = wave(p, x);
        float d = flow;
        float claws = d - 0.055 + bubbles(p - vec2(x, 0.0), 10.0) * 1.2;                 // the foam reaches out of the crest
        d = min(d, max(claws, -p.y - 0.10 + 0.15 * sin(p.x * 9.0)));
        float crest = smoothstep(-0.25, 0.30, p.y);
        vec3 over = print_(p - vec2(x, 0.0), d, flow, 0.018 + 0.060 * crest);
        over = mix(over, LINE, smoothstep(0.009, 0.005, -d));
        over = mix(over, deep(p), smoothstep(0.82, 0.99, Cover));
        vec3 c = game(p) * (1.0 - 0.45 * exp(-max(d, 0.0) * 5.0) * smoothstep(0.0, 0.2, Cover));
        vec2 s = (p - vec2(x, 0.0)) * 15.0 + vec2(0.0, Time * 0.8);                      // drops before it
        vec3 own = hash(floor(s));
        float drop = length(fract(s) - 0.3 - 0.4 * own.xy) - 0.07 - 0.17 * own.z;
        float some = step(own.x, 0.62 * exp(-max(d, 0.0) * 9.0)) * step(-0.08, p.y);
        c = mix(c, LINE, some * smoothstep(0.02, -0.02, drop - 0.05));
        c = mix(c, FOAM, some * smoothstep(0.02, -0.02, drop));
        c = mix(c, over, max(ink(d), smoothstep(0.93, 1.0, Cover)));
        fragColor = vec4(c, 1);
        return;
    }
    float q = 1.0 - Cover;
    float level = mix(0.70, -0.72, q * q * (1.6 - 0.6 * q)) + 0.050 * sin(p.x * 4.2 + Time * 3.0) + 0.022 * sin(p.x * 9.5 - Time * 4.3);
    float d = p.y - level;
    d = min(d, d - 0.040 + bubbles(p - vec2(0.0, level * 0.9), 11.0) * 1.1);
    vec3 over = deep(p);
    float foam = -d - 0.040 + bubbles(p - vec2(0.0, level * 0.9), 13.0) * 0.9;
    over = mix(over, LINE, smoothstep(0.008, 0.004, foam));
    over = mix(over, FOAM, ink(foam));
    over = mix(over, LINE, smoothstep(0.009, 0.005, -d));
    float wet = (1.0 - q) * smoothstep(0.0, 0.1, q);
    vec2 run = vec2(noise(vec2(p.x * 26.0, p.y * 2.0 + Time * 2.0)) - 0.5, 0.0) * 0.05 * wet;      // water still runs over the eyes
    fragColor = vec4(mix(game(p + run) * (1.0 + run.x * 6.0), over, ink(d)), 1);
}
