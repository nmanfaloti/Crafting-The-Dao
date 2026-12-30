#version 150

// Light that lies on a body. Premultiplied: alpha 0 only adds light. The numbers of the skins are those of BodyLight.Skin.
uniform sampler2D Sampler0;    // of the body: only to know where it is empty
uniform float GameTime;

in vec3 toEye;
in vec3 face;
in vec2 uv;
in vec3 place;
in vec4 told;
flat in int skin;
out vec4 fragColor;

float time = GameTime * 1200.0;

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float rough(vec3 p) {
    return noise(p) * 0.6 + noise(p * 2.3 + 5.0) * 0.4;
}

float segment(vec2 p, vec2 a, vec2 b) {
    vec2 d = b - a;
    return length(p - a - d * clamp(dot(p - a, d) / max(dot(d, d), 1e-4), 0.0, 1.0));
}

void main() {
    if (texture(Sampler0, uv).a < 0.1) {
        discard;
    }
    float grown = told.r, second = told.g, high = told.b, strength = told.a;
    float facing = length(face) > 0.01 ? abs(dot(normalize(face), normalize(toEye))) : 0.6;
    float rim = pow(1.0 - facing, 2.0);
    vec3 light = vec3(0.0);
    float hides = 0.0;

    if (skin == 0) {                                                        // LIFE
        float wave = grown * 1.35 - 0.12;
        float reached = smoothstep(wave + 0.02, wave - 0.10, high);
        vec3 q = place * 5.0 + vec3(0.0, -time * 0.55, 0.0);
        q += (noise(place * 4.0 + 3.0) - 0.5) * 1.6;
        float main_ = 1.0 - abs(2.0 * noise(q * vec3(1.0, 0.55, 1.0)) - 1.0);
        float thin = 1.0 - abs(2.0 * noise(q * vec3(2.1, 1.2, 2.1) + 11.0) - 1.0);
        float veins = smoothstep(0.87, 0.99, main_) + 0.45 * smoothstep(0.90, 0.99, thin);
        float pulse = 0.65 + 0.35 * sin(high * 9.0 - time * 5.0);
        float front = exp(-pow((high - wave) * 15.0, 2.0));
        light = vec3(0.30, 0.95, 0.55) * (veins * pulse * 0.85 + rim * 0.40 + 0.05) * reached
              + vec3(0.86, 1.0, 0.70) * (veins * veins * 0.30 * reached + front * 0.38);
        hides = 0.12 * reached;
    } else if (skin == 1) {                                                 // SEAL
        if (high > grown * 1.02) {
            discard;
        }
        float rows = place.y * 5.5;
        float row = floor(rows);
        float way = mod(row, 2.0) * 2.0 - 1.0;
        float around = (atan(place.x, place.z) / 6.2832 + 0.5) * 14.0 + way * time * 0.35;
        vec2 cell = vec2(floor(around), row);
        cell.x = mod(cell.x, 14.0);
        vec2 p = vec2(fract(around), fract(rows)) - 0.5;
        float ink = 1.0;
        for (int i = 0; i < 4; i++) {                                       // a sign no one can read: four strokes
            vec3 k = vec3(cell, float(i) * 3.0);
            vec2 a = vec2(hash(k), hash(k + 1.7)) - 0.5;
            vec2 b = i < 2 ? vec2(a.x, -a.y * 0.9) : vec2(-a.x * 0.9, a.y);
            ink = min(ink, segment(p, a * 0.62, b * 0.62));
        }
        float wide = clamp(fwidth(rows), 0.01, 0.2);
        float signs = smoothstep(0.055 + wide, 0.045, ink);
        float lines = smoothstep(0.035 + wide, 0.02, 0.5 - abs(p.y));
        float glow = 0.70 + 0.30 * sin(time * 2.4 + row * 1.3);
        float front = grown < 0.999 ? smoothstep(0.10, 0.0, grown * 1.02 - high) : 0.0;
        light = vec3(1.0, 0.70, 0.22) * (signs * 0.90 * glow + lines * 0.38 + rim * 0.45) + vec3(1.0, 0.90, 0.60) * front * 0.8 + vec3(0.10, 0.06, 0.01);
        hides = 0.34;
    } else if (skin == 2) {                                                 // INK
        float grain = rough(place * 7.0);
        float reached = grown * 1.35 - high - 0.35 * grain;
        float eaten = rough(place * 9.0 + 20.0) - (second * 1.05 - 0.08);
        float left = min(reached, eaten);
        if (left < 0.0) {
            discard;
        }
        bool whole = grown > 0.999 && second < 0.001;
        float edge = whole ? 0.0 : smoothstep(0.085, 0.0, left);
        float flows = smoothstep(0.52, 0.80, rough(place * vec3(6.0, 2.2, 6.0) + vec3(0.0, time * 0.7, 0.0)));
        light = vec3(0.018, 0.014, 0.034) + vec3(0.26, 0.17, 0.52) * (flows * 0.45 + rim * 0.75) + vec3(0.66, 0.50, 1.0) * edge * edge * 1.1;
        hides = 1.0;
    } else if (skin == 3) {                                                 // SOUL
        float streaks = smoothstep(0.45, 0.85, rough(place * vec3(5.0, 1.3, 5.0) + vec3(0.0, -time * 0.8, 0.0)));
        float feet = mix(1.0, smoothstep(0.05, 0.60, high + 0.25 * (streaks - 0.5)), second);
        light = (vec3(0.42, 0.72, 1.0) * (0.10 + streaks * 0.28) + vec3(0.80, 0.93, 1.0) * rim * 0.80) * feet;
        hides = (0.16 + 0.22 * rim) * feet;
    } else if (skin == 5) {                                                 // SAP
        vec3 pure = clamp(abs(mod(second * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
        vec3 tint = mix(vec3(1.0), pure, 0.78);
        float wave = grown * 1.35 - 0.12;
        float reached = smoothstep(wave + 0.02, wave - 0.12, high);
        vec3 q = place * vec3(4.2, 2.0, 4.2) + vec3(0.0, -time * 0.9, 0.0);
        q += (noise(place * 3.5 + 7.0) - 0.5) * 1.8;
        float stream = smoothstep(0.80, 0.98, 1.0 - abs(2.0 * noise(q) - 1.0));
        float front = exp(-pow((high - wave) * 13.0, 2.0));
        light = tint * (stream * 0.75 + rim * 0.60 + 0.07) * reached + mix(tint, vec3(1.0), 0.6) * (stream * stream * 0.25 * reached + front * 0.45);
        hides = 0.14 * reached;
    } else {                                                                // RIM
        light = mix(vec3(0.36, 0.78, 1.0), vec3(0.85, 0.96, 1.0), rim) * (rim * 0.85 + 0.07);
    }
    fragColor = vec4(light, hides) * strength;
}
