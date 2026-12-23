#version 150

// Energy effects on a square facing the viewer (see Aura.java). The noise is the one of the Tribulation
// clouds: R = masses, G = buds, B = detail; it tiles.
uniform sampler2D Sampler0;
uniform float GameTime;

in vec2 coords;
in vec4 tint;
out vec4 fragColor;

float seed;

vec3 grain(vec2 p) {
    return texture(Sampler0, p + seed * vec2(0.137, 0.291)).rgb;
}

// Thin bright lines where the noise crosses its middle.
float veins(float n, float sharp) {
    return pow(clamp(1.0 - abs(n - 0.5) * 4.0, 0.0, 1.0), sharp);
}

mat2 turn(float a) {
    return mat2(cos(a), -sin(a), sin(a), cos(a));
}

float hash(float n) {
    return fract(sin(n * 91.7 + seed * 13.1) * 43758.5);
}

void main() {
    float effect = floor(coords.x / 4.0);
    seed = floor(coords.y / 4.0);
    vec2 p = coords - 4.0 * vec2(effect, seed) - 2.0;
    float r = length(p);
    vec2 d = p / max(r, 1e-3);
    float t = GameTime * 1200.0 + seed * 7.3;            // seconds
    float edge = smoothstep(1.0, 0.55, r);
    vec3 hot = mix(tint.rgb, vec3(1.0), 0.65);
    vec3 light = vec3(0.0);
    float cover = 0.0;

    if (effect < 0.5) {                                  // GLOW
        float breath = 0.88 + 0.12 * sin(t * 1.7);
        float g = pow(clamp(1.0 - r, 0.0, 1.0), 2.2) * breath;
        light = tint.rgb * g + hot * g * g * 0.4;
        cover = g * 0.45;                                // gives it body by daylight
    } else if (effect < 1.5) {                           // RAYS
        float n = grain(turn(t * 0.05) * d * 0.21).r * 0.6 + grain(turn(-t * 0.08) * d * 0.37 + 0.3).g * 0.6;
        float shafts = smoothstep(0.55, 0.95, n);
        float reach = clamp(1.0 - r / (0.55 + 0.45 * shafts), 0.0, 1.0);
        float ray = shafts * reach * smoothstep(0.1, 0.35, r);
        light = mix(tint.rgb, hot, reach * 0.5) * ray * 1.2;
        cover = ray * 0.35;
    } else if (effect < 2.5) {                           // SWIRL
        vec2 q = turn(t * 0.7 + 3.2 * (1.0 - r)) * p;
        vec2 bend = (grain(q * 0.16 + t * 0.01).rg - 0.5) * 0.35;
        float a = veins(grain(q * 0.27 + bend).r, 5.0);
        float b = veins(grain(turn(1.9) * q * 0.38 - bend + t * 0.015).r, 7.0);
        float body = smoothstep(0.35, 0.8, grain(q * 0.22 + bend * 1.6).r) * 0.30;
        float where = smoothstep(0.22, 0.5, r) * smoothstep(1.0, 0.6, r);
        light = (tint.rgb * (a * 0.8 + body * 1.2 + b * 0.5) + hot * (a * a * 0.35 + b * b * 0.6)) * where;
        cover = clamp(a * 0.5 + body * 1.3 + b * 0.3, 0.0, 0.75) * where;
    } else if (effect < 3.5) {                           // MIST
        vec2 q = p * 0.24 + vec2(sin(t * 0.13) * 0.05, -t * 0.028);
        q += (grain(q * 0.7).rg - 0.5) * 0.22;
        float n = grain(q).r * 0.75 + grain(q * 2.3 + 0.4).b * 0.25;
        float shape = clamp(1.0 - length(p * vec2(0.95, 1.05) + vec2(0.0, 0.18)), 0.0, 1.0);
        float mist = smoothstep(0.40, 0.75, n + shape * 0.25 - 0.1) * smoothstep(0.0, 0.45, shape) * edge;
        cover = mist * 0.55;
        light = mix(tint.rgb * 0.45, hot, n * 0.8) * mist * 0.55;
    } else if (effect < 4.5) {                           // FLAME
        float h = p.y * 0.5 + 0.5;
        float sway = (grain(vec2(h * 0.22 - t * 0.16, 0.31)).r - 0.5) * 1.5 * h
                   + (grain(vec2(h * 0.6 - t * 0.30, 0.77)).r - 0.5) * 0.5 * h;
        float x = p.x - sway;
        float wide = mix(0.30, 0.10, h) * smoothstep(0.0, 0.10, h + 0.04);
        float n = grain(vec2(x * 0.30, h * 0.34 - t * 0.26)).r;
        float fine = grain(vec2(x * 0.75, h * 0.6 - t * 0.42)).b;
        float body = clamp(1.0 - abs(x) / max(wide * (0.7 + n), 1e-3), 0.0, 1.0);
        float fire = body * smoothstep(h * 0.85 - 0.10, h * 0.85 + 0.30, n * 0.8 + fine * 0.35);
        float smoke = veins(grain(vec2(x * 0.45, h * 0.30 - t * 0.14)).r, 3.0) * smoothstep(0.6, 0.1, abs(x)) * h * (1.0 - h) * 1.6;
        light = tint.rgb * (fire * 1.1 + smoke * 0.7) + hot * pow(fire, 2.5) * 0.9;
        light *= smoothstep(1.0, 0.75, h);
    } else if (effect < 5.5) {                           // THREADS
        for (int i = 0; i < 4; i++) {
            float k = float(i);
            vec2 q = turn(k * 1.7 + t * (0.25 + 0.1 * k)) * p * vec2(1.0, 1.25 + 0.35 * k);
            float a = length(q);
            vec2 e = q / max(a, 1e-3);
            float wave = (grain(e * 0.21 + vec2(t * 0.05, k * 0.23)).r - 0.5) * 0.55
                       + (grain(e * 0.75 - vec2(k * 0.4, t * 0.11)).r - 0.5) * 0.20;
            float off = abs(a - 0.62 - wave);
            float alive = smoothstep(0.35, 0.65, grain(e * 0.12 + vec2(k * 0.31, t * 0.09)).r + 0.08);
            light += (hot * smoothstep(0.022, 0.0, off) + tint.rgb * 0.40 * smoothstep(0.12, 0.0, off)) * alive;
        }
        light *= edge;
        cover = clamp(max(light.r, max(light.g, light.b)) * 0.5, 0.0, 0.7);
    } else if (effect < 6.5) {                           // SPARKS
        for (int i = 0; i < 14; i++) {
            float k = float(i);
            float life = fract(t * (0.16 + 0.14 * hash(k)) + hash(k + 40.0));
            float a = hash(k + 7.0) * 6.283 + life * (hash(k + 3.0) - 0.5) * 3.0;
            float far = 0.30 + 0.45 * hash(k + 19.0) * (0.4 + life);
            vec2 at = vec2(cos(a) * far, sin(a) * far * 0.8 + life * 0.45 - 0.15);
            vec2 v = p - at;
            float size = (0.010 + 0.012 * hash(k + 60.0)) * sin(3.1416 * life);
            float dist = length(v);
            float star = size / (abs(v.x * v.y) * 900.0 + dist + 0.004);
            light += (hot * star * star * 0.8 + tint.rgb * star * 0.30) * smoothstep(0.22, 0.0, dist);
        }
        light *= edge;
    } else if (effect < 7.5) {                           // FIREBALL
        float depth = sqrt(max(0.0, 1.0 - r * r));
        vec2 q = p * (0.30 + 0.12 * (1.0 - depth));
        q += (grain(q * 0.9 - vec2(0.0, t * 0.05)).rg - 0.5) * 0.30;
        float n = grain(q - vec2(0.0, t * 0.10)).r * 0.65 + grain(q * 2.1 - vec2(0.1, t * 0.19)).g * 0.45;
        float heat = smoothstep(0.30, 0.95, n + depth * 0.35 - 0.12);
        float inside = smoothstep(1.0, 0.90, r);
        vec3 fire = mix(tint.rgb * vec3(0.45, 0.12, 0.08), tint.rgb, smoothstep(0.1, 0.5, heat));
        fire = mix(fire, vec3(1.0, 0.66, 0.20), smoothstep(0.60, 0.95, heat));
        float cloud = smoothstep(0.55, 0.80, grain(q * 0.8 + vec2(t * 0.02, 0.5)).r) * smoothstep(0.2, -0.7, p.y);
        light = mix(fire, vec3(0.75, 0.80, 0.90), cloud * 0.8) * (0.25 + heat) * inside;
        cover = inside * 0.92;
    } else if (effect < 8.5) {                           // GLASS
        float inside = smoothstep(1.0, 0.965, r);
        float rim = pow(clamp(r, 0.0, 1.0), 5.0);
        float key = smoothstep(0.20, 0.02, length((p - vec2(-0.38, 0.46)) * turn(0.7) * vec2(1.0, 2.1)));
        float bounce = smoothstep(0.10, 0.0, abs(r - 0.84)) * smoothstep(0.35, 0.95, dot(d, normalize(vec2(0.6, -0.7))));
        light = (tint.rgb * rim * 0.9 + vec3(key * 0.95) + hot * bounce * 0.45) * inside;
        cover = rim * 0.35 * inside;
    } else {                                             // COSMOS
        float inside = smoothstep(1.0, 0.975, r);
        vec2 q = p * (0.80 + 0.45 * r * r);              // the night seems to go deep behind the disc
        float n = grain(turn(t * 0.03) * q * 0.30).r;
        float m = grain(turn(-t * 0.02) * q * 0.42 + n * 0.12 + 0.37).g;
        vec3 night = mix(vec3(0.012, 0.006, 0.050), vec3(0.055, 0.020, 0.150), 1.0 - r * r);
        night += tint.rgb * smoothstep(0.50, 0.85, n) * 0.55 + vec3(0.12, 0.20, 0.75) * smoothstep(0.52, 0.85, m) * 0.45;
        for (int i = 0; i < 3; i++) {                    // stars at three depths, turning apart
            float k = float(i);
            vec2 s = turn(t * (0.030 + 0.022 * k) + k * 2.1) * q * (5.0 + 3.5 * k);
            vec2 cell = floor(s);
            float h = hash(dot(cell, vec2(12.7, 47.3)) + k * 5.0);
            vec2 v = fract(s) - 0.5 - (vec2(hash(h * 91.0), hash(h * 57.0)) - 0.5) * 0.6;
            float twinkle = 0.65 + 0.35 * sin(t * (1.5 + 3.0 * h) + h * 40.0);
            float big = step(0.52, h) * (0.4 + h);
            float dist = length(v);
            night += mix(vec3(0.75, 0.80, 1.0), mix(tint.rgb, vec3(1.0), 0.5), hash(h * 13.0))
                   * (smoothstep(0.13 * big, 0.0, dist) + 0.25 * smoothstep(0.32 * big, 0.0, dist)) * twinkle * big;
        }
        vec2 g = turn(0.45) * (q - vec2(0.03, 0.05));    // the galaxy: two arms round a golden heart
        g.y *= 1.35;
        float a = length(g);
        float arms = pow(0.5 + 0.5 * cos(2.0 * atan(g.y, g.x) - 6.0 * log(a + 0.05) - t * 0.7), 2.5);
        float dust = 0.55 + 0.9 * grain(g * 0.6).b;
        night += (mix(vec3(1.0, 0.80, 0.52), tint.rgb * 1.2, smoothstep(0.08, 0.50, a)) * arms * dust * exp(-a * 4.2) * 2.1
                + vec3(1.0, 0.90, 0.72) * exp(-a * a * 90.0) * 1.1 + tint.rgb * exp(-a * a * 9.0) * 0.45);
        float key = smoothstep(0.24, 0.0, length((p - vec2(-0.45, 0.60)) * turn(-0.65) * vec2(1.0, 2.8)));
        float rim = smoothstep(0.62, 1.0, r);
        float line = smoothstep(0.90, 0.955, r);
        light = (night + tint.rgb * rim * rim * 0.75 + hot * line * 0.75 + vec3(key * 0.5)) * inside;
        cover = inside;
    }
    if (max(light.r, max(light.g, light.b)) + cover < 0.004) {
        discard;
    }
    fragColor = vec4(light, cover) * tint.a;
}
