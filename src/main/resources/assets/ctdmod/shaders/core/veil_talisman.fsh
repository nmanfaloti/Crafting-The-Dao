#version 150

// Taoists: a huge talisman sticks to the screen, its signs light up, and it burns from its edges.
#moj_import <ctdmod:veil.glsl>

float box(vec2 p, vec2 half_) {
    vec2 d = abs(p) - half_;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
}

// A sign of a hand that writes fast, in a square of one.
float sign_(vec2 p, vec3 own) {
    float d = segment(p, vec2(-0.30, 0.30 - 0.1 * own.x), vec2(0.30, 0.34));
    d = min(d, segment(p, vec2(0.02, 0.42), vec2(-0.04 + 0.1 * own.y, -0.38)));
    d = min(d, segment(p, vec2(-0.26, 0.02 + 0.1 * own.z), vec2(0.28, 0.05)));
    d = min(d, own.x > 0.5 ? segment(p, vec2(-0.02, 0.0), vec2(-0.34, -0.36)) : abs(length(p - vec2(-0.16, -0.18)) - 0.12));
    return min(d, own.y > 0.5 ? segment(p, vec2(0.02, 0.0), vec2(0.34, -0.34)) : segment(p, vec2(-0.28, -0.36), vec2(0.30, -0.34)));
}

// All that is written in cinnabar. The paper goes from -1 to 1, and from -2 to 2. Negative inside.
float written(vec2 p) {
    vec2 rough = vec2(noise(p * 26.0), noise(p * 26.0 + 9.0)) - 0.5;
    p += rough * 0.006;
    float r = length(p), a = atan(p.x, p.y);
    float d = min(abs(box(p, vec2(0.92, 1.92))) - 0.016, abs(box(p, vec2(0.87, 1.87))) - 0.005);
    d = min(d, min(abs(r - 0.435) - 0.007, abs(r - 0.275) - 0.005));
    float turn = floor(a / 0.7854 + 0.5);                                                // the eight trigrams
    vec2 t = turned(p, turn * 0.7854) - vec2(0.0, 0.355);
    float kind = mod(turn + 8.0, 8.0);
    for (int i = 0; i < 3; i++) {
        float line = box(t - vec2(0.0, 0.038 * (float(i) - 1.0)), vec2(0.082, 0.0105));
        float cut = mod(floor(kind / pow(2.0, float(i))), 2.0);
        d = min(d, cut > 0.5 ? max(line, 0.014 - abs(t.x)) : line);
    }
    float snake = p.x - 0.088 * sin(p.y * 31.0) * smoothstep(0.25, 0.02, abs(p.y + 0.06));   // the breath, in the middle
    d = min(d, max(abs(snake) * 0.42 - 0.0085, abs(p.y + 0.045) - 0.165));
    d = min(d, segment(p, vec2(-0.13, 0.145), vec2(0.13, 0.155)) - 0.011);
    d = min(d, segment(p, vec2(-0.085, 0.195), vec2(0.085, 0.200)) - 0.009);
    vec2 column = vec2(abs(p.x) - 0.665, p.y) / 0.235;
    if (abs(p.y) < 1.75) {
        vec2 cell = vec2(sign(p.x), floor(column.y + 0.5));
        d = min(d, (sign_(vec2(column.x * sign(p.x), column.y - cell.y), hash(cell + 20.0)) - 0.045) * 0.235);
    }
    vec2 ends = vec2(p.x, abs(p.y) - 1.0) / 0.75;
    return min(d, (sign_(ends, vec3(0.7, 0.8, sign(p.y) * 0.3)) - 0.045) * 0.75);
}

vec3 paper(vec2 p, float lit) {
    float fibre = cloud(vec2(p.x * 9.0, p.y * 40.0)) * 0.5 + cloud(p * 5.0) * 0.5;
    vec3 c = mix(vec3(0.74, 0.52, 0.17), vec3(0.97, 0.80, 0.38), 0.15 + 0.85 * fibre);
    c *= 0.94 + 0.10 * sin(p.x * 3.0 + 1.0) + 0.05 * sin(p.y * 5.0);
    float d = written(p);
    float comes = smoothstep(0.0, 0.25, lit * 1.55 - length(p));
    vec3 red = mix(vec3(0.62, 0.045, 0.025), vec3(1.0, 0.20, 0.05), comes * (0.70 + 0.25 * sin(Time * 4.0 - length(p) * 9.0)));
    c *= 1.0 - 0.34 * comes;
    c = mix(c, red, smoothstep(0.003, -0.003, d));
    return c + vec3(1.0, 0.24, 0.04) * comes * exp(-max(d, 0.0) * 48.0) * 0.32;
}

void main() {
    vec2 p = here();
    float whole = max(1.0, Wide * 0.5 + 0.10);
    if (Leaving < 0.5) {
        float q = clamp(Cover / 0.70, 0.0, 1.0);
        float slap = clamp((Cover - 0.70) / 0.30, 0.0, 1.0);
        float s = whole * mix(0.07, 1.0, q * q * q) * (1.0 + 0.05 * sin(slap * 9.4) * (1.0 - slap));
        float left = 1.0 - q;
        vec2 from = vec2(0.50 * sin(left * 5.0), 0.34) * left;
        vec2 t = turned(p - from, left * left * 2.6) / s;
        t.x += 0.10 * left * sin(t.y * 2.6 + Time * 9.0);                                // it flutters
        t.x /= 0.55 + 0.45 * abs(cos(left * 5.5));
        float d = box(t, vec2(1.0, 2.0)) * s;
        vec3 under = game(p) * (1.0 - 0.55 * exp(-max(d, 0.0) * 16.0) * smoothstep(0.0, 0.1, Cover));
        vec3 over = paper(t, slap) * (0.90 + 0.22 * left * sin(t.y * 2.6 + Time * 9.0 + 1.0));
        fragColor = vec4(mix(under, over, ink(d) * smoothstep(0.0, 0.05, Cover)), 1);
        return;
    }
    float q = 1.0 - Cover;
    float edge = min(Wide * 0.5 - abs(p.x), 0.5 - abs(p.y));
    float d = edge * 0.75 + (cloud(p * 3.6) - 0.5) * 0.42 + (noise(p * 42.0) - 0.5) * 0.020 + 0.26 - q * 1.02;
    vec3 c = paper(p / whole, 1.0);
    float some = smoothstep(0.0, 0.06, q);
    c = mix(c, c * vec3(0.48, 0.26, 0.14), smoothstep(0.17, 0.05, d) * some);
    c = mix(c, vec3(0.025, 0.014, 0.010), smoothstep(0.060, 0.022, d) * some);
    float flicker = 0.65 + 0.35 * noise(p * 24.0 + Time * 5.0);
    c += (vec3(1.0, 0.36, 0.05) * exp(-abs(d - 0.006) * 95.0) * 1.9 + vec3(1.0, 0.85, 0.45) * exp(-abs(d - 0.002) * 320.0)) * flicker * some;
    vec3 under = game(p) + vec3(1.0, 0.36, 0.07) * exp(min(d, 0.0) * 20.0) * 0.55 * smoothstep(1.0, 0.7, q);
    c = mix(under, c, smoothstep(-0.002, 0.002, d));
    vec2 up = p * 13.0 + vec2(1.1 * sin(Time * 1.3 + p.y * 5.0), -Time * 5.0);           // sparks
    vec3 own = hash(floor(up));
    float spark = length(fract(up) - 0.2 - 0.6 * own.xy);
    c += vec3(1.0, 0.50, 0.12) * step(0.80, own.z) * exp(-spark * 24.0) * 1.6 * smoothstep(0.25, 0.0, abs(d + 0.07)) * some;
    fragColor = vec4(c, 1);
}
