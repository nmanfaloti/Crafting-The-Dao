#version 150

// Models made of fire (see Spirit.java): each kind has its own matter. skin: across it, then along it, 0 to 1.
uniform float GameTime;

in vec3 eye;
in vec3 normal;
in vec2 skin;
in vec4 tint;                                            // its alpha is how much of it is there: it burns away
flat in int kind;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float soft(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

// Crooked bright threads.
float threads(vec2 p, float thin) {
    float n = soft(p) * 0.65 + soft(p * 2.3 + 7.0) * 0.35;
    return pow(1.0 - clamp(abs(n - 0.5) * thin, 0.0, 1.0), 3.0);
}

void main() {
    float t = GameTime * 1200.0;
    vec3 v = normalize(eye);
    vec3 n = normalize(normal);
    if (dot(n, v) < 0.0) {
        n = -n;
    }
    float rim = 1.0 - dot(n, v);
    float day = 0.5 + 0.5 * dot(n, normalize(vec3(0.35, 0.85, 0.25)));
    vec3 white = mix(tint.rgb, vec3(1.0), 0.78);
    vec3 light;
    float cover;
    if (kind == 0) {                                     // ICE: each face its own shade, cracks and light inside
        float crack = threads(vec2(skin.x * 2.0 + n.x * 5.0, skin.y * 5.0 + n.z * 5.0), 9.0);
        float deep = soft(vec2(skin.x * 3.0, skin.y * 4.0) + n.xz * 9.0 + v.xy * 1.5);
        light = mix(vec3(0.10, 0.34, 0.66), mix(tint.rgb, vec3(1.0), 0.45), day * day * 0.80 + 0.20 * deep);
        light += vec3(0.75, 0.93, 1.0) * (crack * 0.28 + pow(rim, 2.5) * 0.55 + smoothstep(0.65, 1.0, skin.y) * 0.25);
        light += vec3(1.0) * smoothstep(0.44, 0.50, abs(skin.x - 0.5)) * 0.35;                  // its edges
        light += tint.rgb * smoothstep(0.55, 0.85, soft(vec2(skin.x * 4.0, skin.y * 5.0 - t * 2.4))) * (1.0 - skin.y) * 0.5;           // white fire at its foot
        cover = 0.80 + 0.15 * rim;
    } else if (kind == 1) {                              // LIGHTNING: a dark hide of scales, with bolts running on it
        vec2 cell = vec2(skin.x * 9.0, skin.y * 95.0);
        cell.x += mod(floor(cell.y), 2.0) * 0.5;
        vec2 in_ = fract(cell) - vec2(0.5, 0.35);
        float scale = smoothstep(0.62, 0.30, length(in_ * vec2(1.0, 0.85)));
        float bolt = threads(vec2(skin.x * 3.5, skin.y * 26.0 - t * 5.0) + floor(t * 11.0) * 0.35, 13.0);
        float pulse = pow(0.5 + 0.5 * sin(skin.y * 24.0 - t * 9.0), 6.0);
        light = tint.rgb * (0.13 + 0.45 * scale * day) + vec3(0.10, 0.08, 0.20);
        light += white * (bolt * 0.95 + pulse * 0.30 * scale + pow(rim, 2.2) * 0.85);
        light += tint.rgb * pow(rim, 1.2) * 0.45;
        cover = 0.93;
    } else if (kind == 2) {                              // WOOD: bark whose furrows are full of fire, that climbs
        float grain = soft(vec2(skin.x * 15.0 + soft(skin * vec2(4.0, 9.0)) * 2.0, skin.y * 7.0));
        float furrow = smoothstep(0.42, 0.20, grain);
        float climb = soft(vec2(skin.x * 6.0, skin.y * 9.0 - t * 1.3)) * 0.6 + soft(vec2(skin.x * 14.0, skin.y * 20.0 - t * 2.2)) * 0.4;
        light = tint.rgb * tint.rgb * (0.16 + 0.42 * day * grain) + vec3(0.04, 0.05, 0.02);
        light += mix(tint.rgb, vec3(0.95, 1.0, 0.65), 0.45) * furrow * (0.35 + 0.95 * climb);
        light += mix(tint.rgb, vec3(1.0), 0.35) * pow(rim, 2.4) * 0.75;
        light += tint.rgb * smoothstep(0.62, 0.85, climb) * 0.45;
        cover = 0.96;
    } else if (kind == 3) {                              // LEAF
        float across = abs(skin.x - 0.5) * 2.0;
        float wide = pow(max(sin(3.1416 * pow(clamp(skin.y, 0.0, 1.0), 0.75)), 0.0), 0.8);
        if (across > wide) {
            discard;
        }
        float rib = smoothstep(0.12, 0.0, across) + 0.5 * smoothstep(0.35, 0.0, abs(fract(skin.y * 5.0 - across * 1.2) - 0.5));
        float gust = soft(eye.xz * 0.5 + vec2(t * 0.8, t * 0.5));
        light = mix(tint.rgb * 0.42, mix(tint.rgb, vec3(0.96, 1.0, 0.62), 0.55), 0.25 + 0.55 * skin.y * day + 0.35 * gust);
        light += mix(tint.rgb, vec3(1.0), 0.5) * (rib * 0.16 + smoothstep(0.22, 0.0, wide - across) * 0.40);
        cover = 0.90;
    } else if (kind == 4) {                              // PETAL: its own colour at the root, white at the tip, seen through a little
        float across = abs(skin.x - 0.5) * 2.0;
        float vein = pow(0.5 + 0.5 * cos(across * (17.0 - 8.0 * skin.y)), 5.0) * smoothstep(1.0, 0.4, skin.y);
        float fire = soft(vec2(skin.x * 6.0, skin.y * 4.0 - t * 1.4)) * 0.6 + soft(vec2(skin.x * 13.0, skin.y * 9.0 - t * 2.3)) * 0.4;
        light = mix(tint.rgb * 0.85, vec3(1.0, 0.97, 0.98), smoothstep(0.0, 0.80, skin.y + 0.20 * across + 0.25 * (fire - 0.5)));
        light *= 0.50 + 0.34 * day + 0.10 * vein;
        light += tint.rgb * (vein * 0.16 + smoothstep(0.55, 0.85, fire) * 0.28);
        light += vec3(1.0, 0.95, 0.97) * (smoothstep(0.86, 1.0, max(across, skin.y)) * 0.40 + pow(rim, 3.0) * 0.30);
        cover = 0.86;
    } else if (kind == 6) {                              // FUR: a hide of embers under black stripes, that open like burning paper
        if (skin.x > 1.5) {                              // teeth and claws
            light = mix(vec3(0.95, 0.80, 0.58), vec3(1.0, 0.98, 0.92), day) * (0.55 + 0.45 * day) + white * pow(rim, 2.0) * 0.5;
            cover = 0.98;
        } else {
            float high = clamp(skin.x, 0.0, 1.0);        // 0 its belly, 1 its back
            float bent = skin.y * 44.0 + 2.6 * (soft(vec2(high * 5.0, skin.y * 16.0)) - 0.5) - 1.6 * high;
            float wide = 0.25 + 0.30 * smoothstep(0.15, 0.85, high) + 0.22 * (soft(vec2(floor(bent) * 3.7, high * 4.0)) - 0.5);
            float line = abs(fract(bent) - 0.5) * 2.0;
            float stripe = smoothstep(wide + 0.10, wide - 0.06, line) * smoothstep(0.12, 0.34, high);
            float edge = smoothstep(0.26, 0.0, abs(line - wide)) * smoothstep(0.12, 0.34, high);
            float hair = soft(vec2(skin.y * 210.0, high * 34.0)) * 0.6 + soft(vec2(skin.y * 90.0 + 5.0, high * 90.0)) * 0.4;
            float fire = soft(vec2(skin.y * 26.0 + t * 2.2, high * 7.0 - t * 1.6)) * 0.6 + soft(vec2(skin.y * 60.0 + t * 3.6, high * 15.0 - t * 2.4)) * 0.4;
            vec3 hide = mix(mix(tint.rgb, vec3(1.0, 0.93, 0.80), 0.72), tint.rgb * vec3(1.0, 0.86, 0.75), smoothstep(0.10, 0.42, high));
            light = hide * (0.24 + 0.72 * day * day + 0.26 * (hair - 0.5));
            light += tint.rgb * smoothstep(0.52, 0.85, fire) * 0.45;
            light = mix(light, vec3(0.045, 0.012, 0.010) + tint.rgb * 0.05 * day, stripe * 0.94);
            light += mix(tint.rgb, vec3(1.0, 0.85, 0.45), 0.5) * edge * smoothstep(0.45, 0.80, fire) * 0.65;
            light += mix(tint.rgb, vec3(1.0, 0.92, 0.70), 0.45) * pow(rim, 2.6) * 0.95;
            cover = 0.95;
        }
    } else if (kind == 7) {                              // BARK: nearly black, cracked, with the colour of the art deep in it
        float grain = soft(vec2(skin.x * 13.0 + soft(skin * vec2(5.0, 11.0)) * 2.5, skin.y * 16.0));
        float fine = soft(vec2(skin.x * 34.0, skin.y * 60.0));
        float furrow = smoothstep(0.36, 0.16, grain);
        float climb = soft(vec2(skin.x * 5.0, skin.y * 7.0 - t * 1.6));
        light = mix(vec3(0.075, 0.045, 0.060), vec3(0.36, 0.24, 0.27), day * day * (0.35 + 0.45 * grain + 0.20 * fine));
        light += tint.rgb * furrow * (0.18 + 0.85 * smoothstep(0.35, 0.85, climb));
        light += mix(tint.rgb, vec3(1.0), 0.35) * pow(rim, 3.0) * 0.42;
        cover = 1.0;
    } else if (kind == 8) {                              // BLOOM: a small petal with a round tip, deep at its root
        float across = abs(skin.x - 0.5) * 2.0;
        float tip = max(0.0, (skin.y - 0.55) / 0.45);
        if (across * across + tip * tip > 1.0) {
            discard;
        }
        float vein = pow(0.5 + 0.5 * cos(across * 11.0), 4.0) * (1.0 - skin.y);
        vec3 pale = mix(tint.rgb, vec3(1.0, 0.95, 0.97), 0.62);
        light = mix(tint.rgb * 0.62, pale, smoothstep(0.05, 0.75, skin.y)) * (0.46 + 0.50 * day);
        light += tint.rgb * (0.10 + 0.20 * vein);
        light += vec3(1.0, 0.86, 0.55) * smoothstep(0.16, 0.04, skin.y) * 0.5;                  // its heart
        cover = 0.96;
    } else if (kind == 9) {                              // LACQUER: dark red scales, each edged with gold, and fire that runs under them
        vec2 cell = vec2(skin.x * 10.0, skin.y * 110.0);
        cell.x += mod(floor(cell.y), 2.0) * 0.5;
        vec2 in_ = fract(cell) - vec2(0.5, 0.30);
        float off = length(in_ * vec2(1.0, 0.85));
        float edge = smoothstep(0.36, 0.46, off) * (1.0 - smoothstep(0.50, 0.62, off));
        float gleam = pow(day, 3.0);
        vec3 gold = mix(vec3(0.62, 0.30, 0.06), vec3(1.0, 0.82, 0.40), gleam);
        light = mix(tint.rgb * 0.16, tint.rgb * 0.85, day * (1.0 - smoothstep(0.10, 0.62, off)));
        light = mix(light, gold, edge * 0.85);
        light = mix(light, gold * 1.15, smoothstep(0.42, 0.49, abs(skin.x - 0.5)));             // its mane and its spine
        light += vec3(1.0, 0.42, 0.10) * pow(0.5 + 0.5 * sin(skin.y * 20.0 - t * 9.0), 8.0) * 0.35;
        light += vec3(1.0, 0.66, 0.26) * pow(rim, 2.6) * 0.75;
        cover = 0.97;
    } else if (kind == 10) {                             // AZURE: deep blue scales, each edged with gold, and a light that runs under them
        vec2 cell = vec2(skin.x * 10.0, skin.y * 110.0);
        cell.x += mod(floor(cell.y), 2.0) * 0.5;
        vec2 in_ = fract(cell) - vec2(0.5, 0.30);
        float off = length(in_ * vec2(1.0, 0.85));
        float edge = smoothstep(0.36, 0.46, off) * (1.0 - smoothstep(0.50, 0.62, off));
        vec3 gold = mix(vec3(0.50, 0.32, 0.10), vec3(1.0, 0.88, 0.56), pow(day, 3.0));
        light = mix(tint.rgb * 0.22, tint.rgb, day * (1.0 - 0.7 * smoothstep(0.10, 0.62, off)));
        light = mix(light, gold, edge * 0.55);
        light = mix(light, gold * 1.15, smoothstep(0.42, 0.49, abs(skin.x - 0.5)));             // its mane and its spine
        light += vec3(0.25, 0.65, 1.0) * pow(0.5 + 0.5 * sin(skin.y * 20.0 - t * 9.0), 8.0) * 0.45;
        light += vec3(0.55, 0.82, 1.0) * pow(rim, 2.6) * 0.80;
        cover = 1.0;
    } else {                                             // POD: gold in the light of the lotus
        light = mix(vec3(0.75, 0.42, 0.20), vec3(1.0, 0.90, 0.55), day * 0.6 + skin.y * 0.4);
        light += mix(tint.rgb, vec3(1.0), 0.5) * (pow(rim, 2.0) * 0.6 + 0.20 + 0.15 * sin(t * 2.0));
        cover = 0.96;
    }
    // It appears and goes as paper burns: from ragged holes with bright edges
    float ash = soft(skin * vec2(7.0, 19.0) + n.xy * 1.5) * 0.7 + soft(skin * vec2(19.0, 47.0)) * 0.3;
    float left = tint.a * 1.12 - ash;
    if (left < 0.0) {
        discard;
    }
    light += white * smoothstep(0.10, 0.0, left) * step(tint.a, 0.995) * 1.2;
    fragColor = vec4(light, cover);
}
