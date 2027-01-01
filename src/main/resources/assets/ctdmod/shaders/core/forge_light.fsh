#version 150

// Light of the sword arts (see LightBrush.java): premultiplied, alpha 0 only adds light.
// The noise is the one of the Tribulation clouds: R = masses, G = buds, B = detail; it tiles.
uniform sampler2D Sampler0;
uniform float Temps;

in vec2 coords;
in vec4 tint;
out vec4 fragColor;

float seed;

vec3 grain(vec2 p) {
    return texture(Sampler0, p + seed * vec2(0.137, 0.291)).rgb;
}

// Colour of a light: the tint, then white where it is strongest.
vec3 hot(float l) {
    return tint.rgb * l + vec3(1.0) * max(l - 0.75, 0.0) * 0.9;
}

// Distance to a segment.
float segment(vec2 p, vec2 a, vec2 b) {
    vec2 d = b - a;
    return length(p - a - d * clamp(dot(p - a, d) / dot(d, d), 0.0, 1.0));
}

// Two shapes made one, without a seam.
float blend(float one, float other) {
    float h = clamp(0.5 + 0.5 * (other - one) / 0.05, 0.0, 1.0);
    return mix(other, one, h) - 0.05 * h * (1.0 - h);
}

// From where it starts, so many degrees to the right of up.
float finger(vec2 p, vec2 from, float degrees, float long_, float half_) {
    float turn = radians(degrees);
    return segment(p, from, from + vec2(sin(turn), cos(turn)) * (long_ - half_)) - half_;
}

// LIQUID: distance to a ball of metal and the four drops that leave it and come back.
float drop(vec3 q) {
    float t = Temps, d = length(q * vec3(1.0, 1.0 + 0.07 * sin(t * 2.1 + seed), 1.0)) - 0.47
            - 0.028 * sin(q.x * 7.0 + t * 2.6) * sin(q.y * 6.0 - t * 2.1) * sin(q.z * 6.5 + t * 1.7);
    for (int i = 0; i < 4; i++) {
        float n = float(i), way = t * (0.9 + 0.17 * n) + n * 1.9 + seed;
        vec3 at = (0.52 + 0.20 * sin(t * (0.8 + 0.1 * n) + n * 2.3)) * vec3(cos(way), sin(way * 0.7 + n), sin(way) * 0.9);
        float e = length(q - at) - 0.10 - 0.015 * n, k = clamp(0.5 + 0.5 * (e - d) / 0.20, 0.0, 1.0);
        d = mix(e, d, k) - 0.20 * k * (1.0 - k);
    }
    return d;
}

void main() {
    int effect = int(floor(coords.x / 4.0));
    seed = floor(coords.y / 4.0);
    vec2 p = vec2(mod(coords.x, 4.0), mod(coords.y, 4.0)) - 2.0;             // -1 to 1
    float a = tint.a, x = p.x, y = p.y, ax = abs(x);
    float r = length(p), w = atan(p.y, p.x);

    if (effect == 0) {                                                      // SLASH: across x (outer edge at 1), along y (head at 1)
        float k = y * 0.5 + 0.5;
        float fibres = grain(vec2(x * 0.42, y * 0.035 - Temps * 0.12)).b * 0.6 + grain(vec2(x * 1.3, y * 0.06 - Temps * 0.2)).g * 0.4;
        float body = smoothstep(-1.0, 0.75, x) * smoothstep(1.0, 0.93, x);
        float tail = pow(k, 1.6) * smoothstep(1.0, 0.985, k);
        float worn = smoothstep(0.62 - 0.55 * k, 0.86 - 0.40 * k, fibres + 0.16 * x);
        float edge = exp(-pow((x - 0.86) * 13.0, 2.0)) * 1.9 + exp(-pow((x - 0.52) * 26.0, 2.0)) * 0.7 * worn;
        float l = (body * worn * 0.75 + edge * smoothstep(0.0, 0.35, k)) * tail;
        fragColor = vec4(hot(l * 1.25) * a, 0.0);
    } else if (effect == 22) {                                              // VEIL: what a blade leaves: a clear sheet, across x (its tip at 1), along y (head at 1)
        float k = y * 0.5 + 0.5;
        float streaks = grain(vec2(x * 0.55, y * 0.02)).b * 0.6 + grain(vec2(x * 1.7, y * 0.03)).g * 0.4;
        float sheet = smoothstep(-1.0, -0.2, x) * smoothstep(1.0, 0.97, x) * smoothstep(0.0, 0.7, k);
        float worn = mix(smoothstep(0.30, 0.62, streaks + 0.25 * k), 1.0, 0.45 * k);
        float rim = exp(-pow((x - 0.93) * 22.0, 2.0)) * smoothstep(0.05, 0.8, k);
        float hides = clamp(sheet * worn * 0.72 + rim * 0.8, 0.0, 1.0) * a;
        fragColor = vec4(mix(tint.rgb * (0.65 + 0.5 * k), vec3(1.0), rim * 0.55 * k) * hides, hides * 0.85);
    } else if (effect == 23) {                                              // HALF_MOON: the half above y = 0 of a pale disc; the seed: 1 if it is cut there, 2 if it is the other half
        bool cut = mod(seed, 2.0) > 0.5;
        vec2 q = seed > 1.5 ? -p : p;
        float disc = smoothstep(0.885, 0.875, r), above = smoothstep(cut ? 0.004 : -0.002, cut ? 0.010 : 0.0, y);
        float seas = smoothstep(0.42, 0.66, texture(Sampler0, q * 0.21 + 0.31).r) * 0.6 + texture(Sampler0, q * 0.55 + 0.1).b * 0.25;
        float limb = exp(-abs(r - 0.875) * 70.0) * 1.1 + disc * pow(clamp(r / 0.875, 0.0, 1.0), 7.0) * 0.35;
        float halo = exp(-max(r - 0.875, 0.0) * 24.0) * 0.35 * smoothstep(1.0, 0.93, r);
        float lip = cut ? exp(-y * 55.0) * 1.3 * disc : 0.0;
        float l = disc * (0.62 - 0.38 * seas) + limb + halo * (1.0 - disc) + lip;
        fragColor = vec4(hot(l) * a * above, disc * 0.80 * a * above);
    } else if (effect == 24) {                                              // FULLMOON: a pale disc with its seas, its halo around
        float disc = smoothstep(0.56, 0.54, r);
        float seas = smoothstep(0.42, 0.66, grain(p * 0.22).r) * 0.45 + smoothstep(0.50, 0.75, grain(p * 0.55).g) * 0.16;
        float round_ = 0.80 + 0.25 * sqrt(max(0.0, 1.0 - r * r / 0.314));
        float halo = exp(-max(r - 0.55, 0.0) * 6.0) * 0.38 + exp(-abs(r - 0.80) * 38.0) * 0.16;
        vec3 face = mix(vec3(1.0), tint.rgb, 0.30 + seas) * round_ * (1.0 - 0.45 * seas);
        fragColor = vec4((face * disc + tint.rgb * halo * (1.0 - disc) * smoothstep(1.0, 0.75, r)) * a, disc * 0.92 * a);
    } else if (effect == 1) {                                               // CUT: a line of light, x across, thin at both ends
        float thin = pow(max(1.0 - y * y, 0.0), 0.6);
        float d = ax / max(thin, 0.02);
        float l = exp(-d * d * 260.0) * 2.2 + exp(-d * 7.0) * 0.55;
        fragColor = vec4(hot(l * smoothstep(1.0, 0.75, ax)) * a, 0.0);
    } else if (effect == 2) {                                               // STAR: flare with crossed rays
        float glow = exp(-r * 6.5) * 1.5;
        float cross1 = exp(-ax * 46.0) * exp(-abs(y) * 3.2) + exp(-abs(y) * 60.0) * exp(-ax * 2.2) * 1.3;
        float thinrays = pow(max(sin(w * 7.0 + seed), 0.0), 24.0) * exp(-r * 6.0) * 0.8;
        fragColor = vec4(hot((glow + cross1 * 1.6 + thinrays) * smoothstep(1.0, 0.6, r)) * a, 0.0);
    } else if (effect == 3) {                                               // SPARK: a streak, its head at y = 1
        float k = y * 0.5 + 0.5;
        float l = exp(-ax * ax * mix(40.0, 9.0, k)) * pow(k, 1.8) * smoothstep(1.0, 0.86, k);
        fragColor = vec4(hot(l * 2.0) * a, 0.0);
    } else if (effect == 4) {                                               // SMOKE: hides a little, lit by the tint
        vec3 n = grain(p * 0.16 + vec2(0.0, Temps * 0.015));
        vec3 n2 = grain(p * 0.16 + vec2(0.035, 0.05 + Temps * 0.015));
        float d = smoothstep(0.25, 0.95, (1.0 - r) * 1.15 + (n.r - 0.5) * 1.3 + (n.g - 0.5) * 0.5) * smoothstep(1.0, 0.7, r) * smoothstep(-0.85, -0.25, y);
        float relief = clamp(0.5 + (n.r - n2.r) * 5.0 + (n.b - 0.5) * 0.4, 0.0, 1.0);
        fragColor = vec4(mix(tint.rgb * 0.22, mix(tint.rgb, vec3(1.0), 0.35), relief) * d * a, d * a);
    } else if (effect == 5) {                                               // RIFT: a tear, black inside, burning at its lips
        float shape = pow(max(1.0 - y * y, 0.0), 1.3) * 0.62 + (grain(vec2(y * 0.35, sign(x) * 0.2)).r - 0.5) * 0.45 * (1.0 - y * y);
        float d = ax - max(shape, 0.0);
        float inside = smoothstep(0.02, -0.03, d);
        float lip = exp(-abs(d) * 26.0) * 1.7 + exp(-abs(d) * (d < 0.0 ? 11.0 : 6.5)) * 0.55;
        vec3 deep = grain(p * vec2(0.10, 0.24) + Temps * vec2(0.012, 0.03));
        float stars = (smoothstep(0.50, 0.85, deep.r) * 0.16 + smoothstep(0.80, 0.95, grain(p * vec2(0.4, 1.0) - Temps * vec2(0.0, 0.03)).b)) * inside;
        float ends = smoothstep(1.0, 0.86, abs(y)) * smoothstep(1.0, 0.8, ax);
        fragColor = vec4((hot(lip) + tint.rgb * stars) * a * ends, inside * a);
    } else if (effect == 6) {                                               // BLADE: a sword of light, its point at y = 1
        float k = y;
        float half_ = k > -0.52 ? 0.20 * smoothstep(1.0, 0.72, k) + 0.02 : 0.07;
        float guard = smoothstep(0.045, 0.02, abs(k + 0.56)) * smoothstep(0.62, 0.55, ax);
        float handle = step(-0.93, k);
        float steel = smoothstep(half_ + 0.02, half_ - 0.02, ax) * handle * smoothstep(1.0, 0.98, k);
        float halo = exp(-max(ax - half_, 0.0) * 5.5) * 0.45 * smoothstep(-1.0, -0.75, k) * smoothstep(1.0, 0.80, k) * smoothstep(1.0, 0.6, ax);
        float ridge = exp(-ax * 38.0) * 0.9 + smoothstep(half_ - 0.06, half_, ax) * 0.5;
        fragColor = vec4(hot(max(steel * (0.62 + ridge), guard) + halo) * a, max(steel, guard) * 0.55 * a);
    } else if (effect == 7) {                                               // SHOCK: a ring racing on the ground
        float k = smoothstep(0.55, 0.93, r) * smoothstep(1.0, 0.95, r);
        float rays = grain(vec2(w * 0.95, r * 0.05)).b;
        float l = k * k * (0.35 + 1.5 * smoothstep(0.42, 0.75, rays)) + exp(-pow((r - 0.93) * 60.0, 2.0)) * 1.2;
        fragColor = vec4(hot(l) * a, 0.0);
    } else if (effect == 8) {                                               // GROUND: cracks that glow, and light spread around
        vec3 n = grain(p * 0.55);
        float cracks = pow(clamp(1.0 - abs(n.r - 0.5) * 9.0, 0.0, 1.0), 2.0) * smoothstep(0.35, 0.6, n.g + 0.35 * (1.0 - r));
        float f = pow(max(1.0 - r, 0.0), 1.4);
        fragColor = vec4((hot(cracks * 1.7 * f) + tint.rgb * f * f * 0.55) * a, 0.0);
    } else if (effect == 9) {                                               // MOON: a crescent, open towards the upper left
        float disc = smoothstep(0.62, 0.60, r), bite = smoothstep(0.54, 0.57, length(p - vec2(-0.20, 0.13)));
        float l = disc * bite * (0.95 + 0.35 * grain(p * 0.3).r) + exp(-max(r - 0.45, 0.0) * 7.0) * 0.16 * smoothstep(1.0, 0.7, r);
        fragColor = vec4(hot(l) * a, disc * bite * a);
    } else if (effect == 10) {                                              // PILLAR: light rising, x across, foot at y = -1
        float n = grain(vec2(x * 0.30, y * 0.10 - Temps * 0.55)).r * 0.6 + grain(vec2(x * 0.7, y * 0.16 - Temps * 0.9)).b * 0.4;
        float l = exp(-ax * ax * 26.0) * 1.3 + smoothstep(0.40, 0.75, n) * exp(-ax * ax * 5.0) * 0.8;
        fragColor = vec4(hot(l) * smoothstep(1.0, 0.0, y) * smoothstep(1.0, 0.7, ax) * a, 0.0);
    } else if (effect == 11) {                                              // NIGHT: the world behind goes dark
        fragColor = vec4(tint.rgb * 0.05 * a, a);
    } else if (effect == 12) {                                              // FLAME: a wall of fire, its foot at y = -1
        float k = y * 0.5 + 0.5;
        float n = grain(vec2(x * 0.30, y * 0.16 - Temps * 0.45)).r * 0.65 + grain(vec2(x * 0.8, y * 0.35 - Temps * 0.8)).b * 0.35;
        float d = k * 1.25 + (0.5 - n) * 1.7 - 0.55 * (1.0 - ax * ax);
        float l = smoothstep(0.40, -0.45, d) * smoothstep(0.0, 0.10, k) * smoothstep(1.0, 0.75, ax) * smoothstep(1.0, 0.8, k);
        fragColor = vec4((tint.rgb * l * 1.5 + vec3(1.0, 0.75, 0.4) * pow(l, 3.0) * 0.7) * a, 0.25 * l * a);
    } else if (effect == 13) {                                              // SCALES: the body of a spirit serpent, x across, y along
        float round_ = sqrt(max(1.0 - x * x, 0.0));
        vec2 q = vec2(x * 2.5, y * 1.5);
        q.x += 0.5 * mod(floor(q.y), 2.0);
        vec2 f = fract(q) - vec2(0.5, 0.0);
        float scale = smoothstep(0.16, 0.02, abs(length(f) - 0.52)) * round_;
        float l = pow(1.0 - round_, 1.5) * 1.6 * smoothstep(1.0, 0.94, ax) + scale * 0.75 + exp(-ax * 11.0) * 0.7 + 0.10;
        fragColor = vec4(hot(l * smoothstep(1.0, 0.95, ax)) * a, 0.55 * smoothstep(1.0, 0.9, ax) * a);
    } else if (effect == 14) {                                              // PETAL: its point at y = 1
        float side = 0.62 * pow(max(1.0 - y * y, 0.0), 0.7) * (1.0 - 0.35 * y);
        float inside = smoothstep(0.03, -0.05, ax - side);
        float edge = exp(-abs(ax - side) * 24.0) * smoothstep(1.0, 0.9, abs(y));
        float veins_ = 0.5 + 0.5 * cos(x * 26.0 / max(side, 0.15));
        float l = inside * (0.22 + 0.42 * (y * 0.5 + 0.5) + 0.12 * veins_) + edge * 0.8;
        fragColor = vec4(hot(l) * a, inside * 0.35 * a);
    } else if (effect == 15) {                                              // ECLIPSE: a black sun and its crown
        float disc = smoothstep(0.44, 0.42, r);
        float crown = grain(vec2(w * 0.95, r * 0.10 - Temps * 0.02)).r;
        float out_ = max(r - 0.43, 0.0);
        float l = (exp(-out_ * 34.0) * 1.7 + exp(-out_ * (4.0 + 9.0 * crown)) * (0.25 + 0.9 * smoothstep(0.35, 0.7, crown))) * (1.0 - disc) * smoothstep(1.0, 0.65, r);
        fragColor = vec4(hot(l) * a, disc * a);
    } else if (effect == 16) {                                              // EYE: a slit pupil; squeezed by the size of the square
        float lid = 0.62 * pow(max(1.0 - x * x, 0.0), 0.8);
        float inside = smoothstep(0.02, -0.04, abs(y) - lid);
        float edge = exp(-abs(abs(y) - lid) * 20.0) * smoothstep(1.0, 0.92, ax);
        float iris = smoothstep(0.58, 0.54, r) * inside;
        float fibres = 0.55 + 0.75 * grain(vec2(w * 1.3, r * 0.2)).b;
        float pupil = smoothstep(0.02, -0.03, ax - 0.15 * (1.0 - pow(min(abs(y) / 0.54, 1.0), 2.0)));
        float l = iris * fibres * (0.35 + 1.1 * r) * (1.0 - pupil) + edge * 1.3 + exp(-abs(r - 0.56) * 40.0) * inside * 0.8;
        fragColor = vec4(hot(l) * a, inside * 0.92 * a);
    } else if (effect == 17) {                                              // TAIJI: one half light, one half night
        float disc = smoothstep(0.92, 0.90, r);
        float up = length(p - vec2(0.0, 0.45)), low = length(p + vec2(0.0, 0.45));
        float yang = low < 0.45 ? 0.0 : (up < 0.45 || x > 0.0) ? 1.0 : 0.0;
        if (up < 0.13) yang = 0.0;
        if (low < 0.13) yang = 1.0;
        float border = exp(-abs(r - 0.93) * 45.0) * 1.5;
        float smoke = grain(p * 0.4 + Temps * 0.02).r;
        fragColor = vec4((hot(yang * (0.45 + 0.5 * smoke) * disc) + tint.rgb * border) * a, disc * mix(0.80, 0.25, yang) * a);
    } else if (effect == 18) {                                              // SHARD: a splinter with cut faces, its point at y = 1
        float half_ = 0.62 * min((y + 1.0) * 3.0, (1.0 - y) * 0.62);
        float inside = smoothstep(0.03, -0.03, ax - half_);
        float ridge = 0.12 * sin(y * 3.0 + float(seed));
        float face = x > ridge ? 0.75 : 0.30;
        face *= 0.7 + 0.5 * grain(vec2(x * 0.3, y * 0.4) + float(seed) * 0.17).r;
        float l = inside * (face + exp(-abs(x - ridge) * 30.0) * 0.8 + smoothstep(0.10, 0.0, abs(ax - half_)) * 0.7) + exp(-max(ax - half_, 0.0) * 9.0) * 0.22 * smoothstep(1.0, 0.8, abs(y)) * smoothstep(1.0, 0.7, ax);
        fragColor = vec4(hot(l) * a, inside * 0.6 * a);
    } else if (effect == 19) {                                              // SEAL: the circle of the forge, five elements in a ring of trigrams
        float q = w + Temps * 0.12;
        float l = exp(-abs(r - 0.96) * 90.0) + 0.8 * exp(-abs(r - 0.91) * 130.0) + 0.9 * exp(-abs(r - 0.66) * 110.0);
        float part_ = q * 24.0 / 6.2832, of = fract(part_);
        for (int i = 0; i < 3; i++) {
            float whole = step(0.5, fract(sin(floor(mod(part_, 24.0)) * 12.9 + float(i) * 4.7) * 43758.5));
            float bar = smoothstep(0.012, 0.004, abs(r - 0.725 - 0.06 * float(i))) * step(0.14, of) * step(of, 0.86);
            l += 0.75 * bar * max(whole, step(0.07, abs(of - 0.5)));
        }
        float q2 = -Temps * 0.08;
        for (int i = 0; i < 5; i++) {
            float a0 = q2 + float(i) * 1.25664, a1 = a0 + 2.51327;
            vec2 from = 0.66 * vec2(cos(a0), sin(a0)), to = 0.66 * vec2(cos(a1), sin(a1)), d = to - from;
            float along = clamp(dot(p - from, d) / dot(d, d), 0.0, 1.0);
            l += 0.65 * exp(-length(p - from - d * along) * 95.0);
            float node = length(p - from);
            l += 1.1 * exp(-abs(node - 0.075) * 80.0) + 0.8 * smoothstep(0.045, 0.02, node);
        }
        l += 0.12 * smoothstep(1.0, 0.0, r);
        fragColor = vec4(hot(l * (0.75 + 0.35 * grain(p * 0.3 + Temps * 0.01).r)) * smoothstep(1.0, 0.985, r) * a, 0.0);
    } else if (effect == 20) {                                              // MOLTEN: a drop of liquid metal
        float wobble = 0.05 * (grain(vec2(w * 0.32, Temps * 0.05)).r - 0.5) * 2.0;
        float edge = 0.62 + wobble, inside = smoothstep(edge, edge - 0.03, r);
        float z = sqrt(max(0.0, 1.0 - r * r / (edge * edge)));
        vec2 on = p / (0.6 + z) * 0.35;
        float crust = grain(on + vec2(Temps * 0.03, -Temps * 0.02)).r * 0.6 + grain(on * 2.1 - Temps * 0.04).g * 0.4;
        vec3 liquid = mix(vec3(0.75, 0.10, 0.02), vec3(1.0, 0.45, 0.08), smoothstep(0.32, 0.52, crust));
        liquid = mix(liquid, vec3(1.0, 0.92, 0.62), smoothstep(0.50, 0.72, crust) + 0.35 * z * z);
        float out_ = max(r - edge, 0.0);
        fragColor = vec4((liquid * inside + tint.rgb * exp(-out_ * 7.0) * 0.7 * (1.0 - inside) * smoothstep(1.0, 0.7, r)) * a, inside * a);
    } else if (effect == 21) {                                              // SIGIL: the circle of a weapon, richer with its rank (the seed)
        float turn = w + Temps * 0.35, back = w - Temps * 0.22;
        float l = exp(-abs(r - 0.96) * 80.0) + 0.7 * exp(-abs(r - 0.76) * 120.0);
        float cell = turn * 16.0 / 6.2832, id = mod(floor(cell), 16.0);     // runes: three strokes drawn at random in a small square
        vec2 q = vec2(fract(cell) * 2.0 - 1.0, (r - 0.86) / 0.06);
        for (int i = 0; i < 3; i++) {
            vec4 h = fract(sin(id * 12.9 + float(i) * 4.7 + vec4(0.0, 1.3, 2.7, 4.1)) * 43758.5) * 1.5 - 0.75;
            vec2 d = h.zw - h.xy;
            float along = clamp(dot(q - h.xy, d) / max(dot(d, d), 0.01), 0.0, 1.0);
            l += 0.8 * smoothstep(0.20, 0.06, length(q - h.xy - d * along)) * step(abs(q.y), 1.0);
        }
        float sides = 3.0 + seed;                                           // two stars, one turning each way
        for (int i = 0; i < 2; i++) {
            float part_ = 6.2832 / sides, at = i == 0 ? back : -back + 0.4;
            float edge = 0.75 * cos(part_ / 2.0) / cos(mod(at, part_) - part_ / 2.0);
            l += (0.75 - 0.2 * float(i)) * exp(-abs(r - edge) * 95.0);
        }
        if (seed > 2.5) l += 0.7 * exp(-abs(r - 0.34) * 110.0) + 0.5 * exp(-abs(r - 0.30) * 110.0) + 0.5 * exp(-abs(sin(turn * 6.0)) * r * 26.0) * step(0.34, r) * step(r, 0.5);
        l += 0.16 * smoothstep(1.0, 0.2, r);
        fragColor = vec4(hot(l * (0.75 + 0.4 * grain(p * 0.3 + Temps * 0.02).r)) * smoothstep(1.0, 0.985, r) * a, 0.0);
    } else if (effect == 25) {                                              // BOLT: lightning, x across, y along; it jumps many times a second
        float jump = floor(Temps * 18.0) * 0.37;
        float way = (grain(vec2(y * 0.21 + jump, jump)).r - 0.5) * 1.5 + (grain(vec2(y * 0.8 - jump, 0.3 + jump)).b - 0.5) * 0.5;
        float d = abs(x - way * (1.0 - y * y * 0.6) * 0.8);
        float twig = abs(x - way * 0.4 - (grain(vec2(y * 0.45, jump + 0.5)).g - 0.5) * 2.2);
        float l = exp(-d * 34.0) * 2.4 + exp(-d * 6.0) * 0.6 + exp(-twig * 60.0) * 0.8 * step(0.5, fract(y * 1.5 + jump));
        fragColor = vec4(hot(l * smoothstep(1.0, 0.75, ax)) * a, 0.0);
    } else if (effect == 26) {                                              // PALM: an open hand, its fingers at y = 1
        float d = length(max(abs(p - vec2(0.0, -0.38)) - vec2(0.24, 0.20), 0.0)) - 0.20;
        d = min(d, segment(p, vec2(-0.33, -0.10), vec2(-0.43, 0.52)) - 0.105);
        d = min(d, segment(p, vec2(-0.11, -0.05), vec2(-0.14, 0.78)) - 0.112);
        d = min(d, segment(p, vec2(0.12, -0.05), vec2(0.14, 0.74)) - 0.110);
        d = min(d, segment(p, vec2(0.33, -0.10), vec2(0.41, 0.48)) - 0.098);
        d = min(d, segment(p, vec2(0.34, -0.50), vec2(0.72, -0.12)) - 0.115);
        float inside = smoothstep(0.012, -0.012, d);
        float wheel = length(p - vec2(0.0, -0.36)), spoke = atan(p.y + 0.36, p.x);
        float mark_ = exp(-abs(wheel - 0.20) * 90.0) + exp(-abs(wheel - 0.07) * 90.0) + exp(-abs(sin(spoke * 4.0)) * wheel * 60.0) * step(0.07, wheel) * step(wheel, 0.20);
        float joints = 0.0;
        for (int i = 0; i < 2; i++) joints += exp(-abs(y - 0.10 - 0.26 * float(i) + ax * 0.25) * 70.0) * 0.35;
        float skin = 0.34 + 0.45 * smoothstep(-0.16, 0.0, d) + 0.20 * grain(p * 0.35 + Temps * 0.03).r;
        float l = inside * (skin + mark_ * 0.9 + joints) + exp(-max(d, 0.0) * 16.0) * 0.45 * (1.0 - inside) * smoothstep(1.0, 0.86, max(ax, abs(y)));
        fragColor = vec4(hot(l) * a, inside * 0.72 * a);
    } else if (effect == 27) {                                              // FLOWER: a plum blossom of five round petals, seen from above
        float d = 9.0, part_ = 0.0;
        for (int i = 0; i < 5; i++) {
            float w0 = float(i) * 1.256637 + 1.5708;
            float one = length(p - 0.48 * vec2(cos(w0), sin(w0))) - 0.40;
            part_ = max(part_, smoothstep(0.03, 0.0, abs(one)) * step(0.30, r));
            d = min(d, one);
        }
        float inside = smoothstep(0.015, -0.015, d);
        float veins_ = grain(vec2(w * 0.95, r * 0.12)).b;
        float stamen = exp(-abs(sin(w * 7.5)) * r * 30.0) * smoothstep(0.42, 0.10, r) + exp(-abs(r - 0.36) * 40.0) * step(0.82, cos(w * 15.0)) + exp(-r * 13.0) * 1.4;
        float l = inside * (0.24 + 0.55 * r * r + 0.22 * veins_ + 0.35 * part_) + stamen + exp(-abs(d) * 26.0) * 0.8;
        fragColor = vec4(hot(l * smoothstep(1.0, 0.94, r)) * a, inside * 0.50 * a);
    } else if (effect == 28) {                                              // TALISMAN: yellow paper written in cinnabar; the tint is the ink
        vec2 q = abs(p) - vec2(0.36, 0.90);
        float paper = smoothstep(0.012, -0.004, max(q.x, q.y));
        float ink = segment(p, vec2(0.0, 0.62), vec2(0.0, -0.70));
        ink = min(ink, segment(p, vec2(-0.20, 0.62), vec2(0.20, 0.62)));
        ink = min(ink, abs(length(p - vec2(0.0, 0.36)) - 0.13));
        for (int i = 0; i < 4; i++) {
            float up = 0.12 - 0.20 * float(i), side_ = mod(float(i), 2.0) * 2.0 - 1.0;
            ink = min(ink, segment(p, vec2(-0.20 * side_, up), vec2(0.20 * side_, up - 0.10)));
        }
        ink = min(ink, abs(max(ax - 0.29, abs(y) - 0.82)));
        float written = smoothstep(0.034, 0.016, ink);
        float halo = exp(-max(max(q.x, q.y), 0.0) * 9.0) * 0.30 * smoothstep(1.0, 0.8, ax);
        vec3 sheet = vec3(1.0, 0.84, 0.42) * (0.80 + 0.25 * grain(p * 0.3).b);
        fragColor = vec4((mix(sheet, tint.rgb * 1.1 + 0.05, written) * paper + tint.rgb * (halo * (1.0 - paper) + written * paper * 0.5)) * a, paper * a);
    } else if (effect == 29) {                                              // BANNER: a tall flag, its pole at x = -1; it waves
        float wind = sin(y * 3.0 + Temps * 5.0 + x * 2.2) * 0.07 * (x + 1.0);
        float yy = y + wind, right_ = 0.80 + 0.10 * sin(yy * 5.0 + Temps * 3.0);
        float cloth = smoothstep(-0.93, -0.91, x) * smoothstep(right_, right_ - 0.02, x) * smoothstep(-0.72 - 0.16 * abs(sin(x * 7.0)), -0.70 - 0.16 * abs(sin(x * 7.0)), yy) * smoothstep(0.93, 0.91, yy);
        float trim = smoothstep(0.05, 0.03, min(min(right_ - 0.10 - x, 0.84 - yy), min(abs(yy + 0.60), 1.0))) * cloth;
        float sign_ = exp(-abs(length(vec2(x + 0.05, yy - 0.14) * vec2(1.0, 0.75)) - 0.30) * 40.0) + exp(-segment(vec2(x + 0.05, yy - 0.14), vec2(0.0, 0.34), vec2(0.0, -0.34)) * 45.0);
        float fold = 0.62 + 0.38 * cos(x * 6.0 + yy * 2.0 + Temps * 5.0);
        float pole = smoothstep(-1.0, -0.985, x) * smoothstep(-0.915, -0.93, x);
        vec3 gold = vec3(1.0, 0.80, 0.42);
        vec3 c = tint.rgb * fold * cloth + gold * (trim * 0.8 + sign_ * cloth * 0.9) + vec3(0.75, 0.55, 0.38) * pole;
        fragColor = vec4(c * a, max(cloth * 0.88, pole) * a);
    } else if (effect == 30) {                                              // GUST: the skin of a whirlwind; x goes once round, y up
        float rise = y * 0.5 + 0.5;
        vec3 n = grain(vec2(x * 1.0 + rise * 0.55 - Temps * 0.85, rise * 0.35 - Temps * 0.18));
        vec3 m = grain(vec2(x * 2.0 + rise * 1.1 - Temps * 1.5, rise * 0.8));
        float streak = smoothstep(0.48, 0.78, n.r * 0.55 + m.b * 0.55);
        float thin = exp(-abs(fract(x * 2.0 + rise * 1.6 - Temps * 1.3) - 0.5) * 22.0);
        float shown = smoothstep(0.0, 0.08, rise) * smoothstep(1.0, 0.72, rise);
        float l = (streak * 0.75 + thin * 0.65 * n.g * 1.6) * shown;
        fragColor = vec4(hot(l) * a, (0.10 + 0.42 * streak) * shown * a);
    } else if (effect == 31) {                                              // BELL: the wall of a bell of light; x goes once round, y up
        float up = y * 0.5 + 0.5;
        float bands = exp(-abs(up - 0.06) * 60.0) * 1.3 + exp(-abs(up - 0.14) * 90.0) + exp(-abs(up - 0.52) * 90.0) + exp(-abs(up - 0.57) * 90.0) + exp(-abs(up - 0.90) * 80.0);
        float ribs = exp(-abs(fract(x * 4.0) - 0.5) * 60.0) * step(0.14, up) * step(up, 0.90) * 0.6;
        vec2 cell = vec2(floor(x * 12.0), floor(up * 14.0)), q = vec2(fract(x * 12.0), fract(up * 14.0)) * 2.0 - 1.0;
        float signs = 0.0;
        for (int i = 0; i < 3; i++) {
            vec4 h = fract(sin(cell.x * 12.9 + cell.y * 7.3 + float(i) * 4.7 + vec4(0.0, 1.3, 2.7, 4.1)) * 43758.5) * 1.4 - 0.7;
            signs += smoothstep(0.22, 0.08, segment(q, h.xy, h.zw + 0.01));
        }
        signs *= step(0.17, up) * step(up, 0.50) + step(0.62, up) * step(up, 0.86);
        float sheen = 0.16 + 0.30 * smoothstep(0.4, 0.7, grain(vec2(x * 1.0, up * 0.2 - Temps * 0.12)).r);
        fragColor = vec4(hot(sheen + bands * 0.8 + ribs + signs * 0.45) * a, 0.30 * a);
    } else if (effect == 32) {                                              // TIGER: the head of a tiger of Qi that roars, seen from ahead
        vec2 q = vec2(ax, y);
        float skull = length(q * vec2(0.92, 1.0) - vec2(0.0, 0.05)) - 0.66;
        skull = min(skull, length(q - vec2(0.46, 0.60)) - 0.20);
        skull = min(skull, length((q - vec2(0.36, -0.30)) * vec2(1.0, 0.9)) - 0.36);
        float inside = smoothstep(0.03, -0.03, skull + (grain(vec2(w * 0.95, 0.2)).b - 0.5) * 0.10);
        float maw = length((q - vec2(0.0, -0.40)) * vec2(1.0, 0.80)) - 0.27;
        float mouth = smoothstep(0.02, -0.02, maw);
        float fang = smoothstep(0.012, -0.012, max(abs(ax - 0.155) - 0.045 * (y + 0.44) / 0.24, max(y + 0.20, -0.44 - y)));
        fang = max(fang, smoothstep(0.012, -0.012, max(abs(ax - 0.125) - 0.035 * (-0.40 - y) / 0.18, max(-0.60 - y, y + 0.42))));
        vec2 e = q - vec2(0.27, 0.12); e = vec2(e.x * 0.90 - e.y * 0.42, e.x * 0.42 + e.y * 0.90);
        float eye = smoothstep(0.02, -0.02, abs(e.y) - 0.052 * (1.0 - pow(min(abs(e.x) / 0.15, 1.0), 2.0))) * step(abs(e.x), 0.15);
        float stripes = 0.0;
        for (int i = 0; i < 3; i++) {
            float k = float(i);
            stripes = max(stripes, smoothstep(0.035, 0.0, segment(q, vec2(0.62 - 0.04 * k, 0.30 - 0.24 * k), vec2(0.40 + 0.02 * k, 0.22 - 0.22 * k)) - 0.012));
            stripes = max(stripes, smoothstep(0.03, 0.0, segment(q, vec2(0.0, 0.62 - 0.12 * k), vec2(0.17 - 0.03 * k, 0.68 - 0.12 * k)) - 0.010));
        }
        float nose = smoothstep(0.02, -0.02, max(ax - 0.10 - (y + 0.10) * 0.6, abs(y + 0.09) - 0.045));
        float fur = 0.42 + 0.40 * grain(vec2(w * 0.95, r * 0.10)).b + 0.35 * smoothstep(-0.20, 0.0, skull);
        float body_ = inside * (1.0 - mouth) * (1.0 - stripes * 0.92) * (1.0 - nose * 0.8);
        vec3 c = hot(body_ * fur) + vec3(1.0, 0.95, 0.82) * fang * 1.1 + vec3(1.0, 0.93, 0.55) * eye * 1.5 + tint.rgb * mouth * inside * exp(maw * 9.0) * 0.5;
        c += tint.rgb * exp(-max(skull, 0.0) * 7.0) * 0.55 * (1.0 - inside) * smoothstep(1.0, 0.75, r);
        fragColor = vec4(c * a, max(inside * 0.86, fang) * a);
    } else if (effect == 33) {                                              // SURF: the face of a great wave, x across, its crest at y = 1
        float up = y * 0.5 + 0.5;
        float lines = grain(vec2(x * 0.9, up * 0.16 + Temps * 0.25)).b * 0.6 + grain(vec2(x * 2.4, up * 0.10 + Temps * 0.35)).g * 0.4;
        float threads = smoothstep(0.50, 0.66, lines);
        float foam = smoothstep(0.62, 1.0, up + (grain(vec2(x * 0.8 + Temps * 0.05, up * 0.5 - Temps * 0.2)).r - 0.5) * 0.7);
        float ends = smoothstep(1.0, 0.82, ax) * smoothstep(1.0, 0.94, up + 0.05 * sin(x * 21.0 + Temps * 7.0));
        vec3 deep = mix(tint.rgb * 0.30, tint.rgb * 0.95, up) + tint.rgb * threads * 0.45;
        fragColor = vec4(mix(deep, vec3(0.94, 0.98, 1.0), clamp(foam + threads * up * 0.35, 0.0, 1.0)) * ends * a, ends * (0.72 + 0.24 * foam) * a);
    } else if (effect == 34) {                                              // FIGURE: a giant in a robe, made of light. The seed: 0 both arms raise something, 1 one arm does, 2 hands joined
        float shape = length(p - vec2(0.0, 0.62)) - 0.085;
        shape = min(shape, segment(p, vec2(0.0, 0.73), vec2(0.0, 0.79)) - 0.030);
        shape = min(shape, segment(p, vec2(-0.17, 0.40), vec2(0.17, 0.40)) - 0.085);
        shape = min(shape, segment(p, vec2(0.0, 0.40), vec2(0.0, 0.10)) - 0.15);
        float hem = 0.17 + 0.30 * pow(clamp((0.20 - y) / 1.2, 0.0, 1.0), 1.3);
        shape = min(shape, max(ax - hem, max(y - 0.20, -0.98 - y)));
        vec2 rh = seed < 0.5 ? vec2(0.05, 0.88) : seed < 1.5 ? vec2(0.36, 0.84) : vec2(0.0, 0.24);
        vec2 lh = seed < 0.5 ? vec2(-0.04, 0.84) : seed < 1.5 ? vec2(-0.36, 0.08) : vec2(0.0, 0.24);
        vec2 re = seed < 1.5 ? vec2(0.34, 0.60) : vec2(0.30, 0.18), le = seed < 0.5 ? vec2(-0.34, 0.58) : vec2(-0.30, 0.18);
        shape = min(shape, min(segment(p, vec2(0.21, 0.40), re), segment(p, re, rh)) - 0.050);
        shape = min(shape, min(segment(p, vec2(-0.21, 0.40), le), segment(p, le, lh)) - 0.050);
        shape = min(shape, segment(p, re + vec2(0.0, -0.05), mix(re, rh, 0.6) + vec2(0.02, -0.16)) - 0.060);
        shape = min(shape, segment(p, le + vec2(0.0, -0.05), mix(le, lh, 0.6) + vec2(-0.02, -0.16)) - 0.060);
        float inside = smoothstep(0.010, -0.010, shape);
        float folds = grain(vec2(x * 0.9, y * 0.10 - Temps * 0.05)).b * 0.6 + grain(vec2(x * 2.2 + y * 0.2, y * 0.06)).g * 0.4;
        float belt = exp(-abs(y - 0.13) * 60.0) * step(ax, 0.2) + exp(-abs(ax - (0.40 - y) * 0.42) * 50.0) * step(0.13, y) * step(y, 0.44);
        float eyes_ = exp(-length(vec2(ax - 0.032, (y - 0.625) * 2.0)) * 90.0) * 2.0;
        float low = smoothstep(-1.0, -0.45, y);
        float l = inside * (0.16 + 0.55 * smoothstep(0.45, 0.72, folds) + belt * 0.7) + exp(-abs(shape) * 60.0) * 0.9 + exp(-max(shape, 0.0) * 11.0) * 0.25 * (1.0 - inside) + eyes_;
        fragColor = vec4(hot(l) * low * smoothstep(1.0, 0.95, max(ax, abs(y))) * a, inside * 0.42 * low * a);
    } else if (effect == 35) {                                              // GATE: a pale door between the living and the dead; dark inside
        float arch = y > 0.45 ? length(vec2(x, (y - 0.45) * 1.05)) : ax;
        float inside = smoothstep(0.52, 0.50, arch) * step(-0.97, y);
        float frame = smoothstep(0.76, 0.74, arch) * (1.0 - inside) * step(-0.97, y);
        float bones = 0.55 + 0.45 * smoothstep(0.35, 0.65, grain(vec2(arch * 0.9, (y > 0.45 ? w * 0.4 : y) * 0.8)).b) - exp(-abs(fract(y * 5.0) - 0.5) * 30.0) * 0.4;
        float souls = smoothstep(0.52, 0.80, grain(vec2(x * 0.35 + sin(y * 4.0 + Temps) * 0.03, y * 0.22 - Temps * 0.10)).r) * 0.8;
        float lip = exp(-abs(arch - 0.51) * 40.0) * 1.3 + exp(-max(arch - 0.75, 0.0) * 14.0) * 0.35 * step(0.75, arch);
        fragColor = vec4((mix(tint.rgb, vec3(1.0), 0.4) * frame * bones * 0.75 + hot(lip) + tint.rgb * souls * inside) * smoothstep(1.0, 0.92, max(ax, abs(y))) * a, max(inside * 0.96, frame * 0.92) * a);
    } else if (effect == 36) {                                              // INK: a stroke of a dry brush, x across, y along; the tint is that of its light edge
        float hairs = grain(vec2(x * 0.65, y * 0.03)).b * 0.6 + grain(vec2(x * 1.9, y * 0.05)).g * 0.4;
        float k = y * 0.5 + 0.5;
        float wet = smoothstep(0.30, 0.52, hairs + 0.42 * k - 0.35 * ax) * smoothstep(1.0, 0.80, ax) * smoothstep(0.0, 0.25, k) * smoothstep(1.0, 0.97, k);
        float edge = exp(-abs(ax - 0.80) * 26.0) * 0.5 * smoothstep(0.1, 0.7, k);
        fragColor = vec4((vec3(0.02, 0.02, 0.035) * wet + tint.rgb * edge) * a, wet * 0.95 * a);
    } else if (effect == 37) {                                              // SPEAR: a lance of light, its point at y = 1
        float half_ = y > 0.62 ? 0.30 * smoothstep(1.0, 0.70, y) * smoothstep(0.62, 0.70, y) : 0.0;
        float head = smoothstep(0.02, -0.02, ax - half_) * step(0.62, y);
        float shaft = smoothstep(0.075, 0.055, ax) * step(y, 0.66) * smoothstep(-1.0, -0.6, y);
        float tassel = smoothstep(0.24, 0.10, abs(x + 0.10 * sin(y * 18.0 + Temps * 9.0))) * smoothstep(0.36, 0.44, y) * smoothstep(0.62, 0.58, y);
        float halo = exp(-ax * 5.0) * 0.45 * smoothstep(-1.0, 0.5, y) * smoothstep(1.0, 0.85, y);
        fragColor = vec4((vec3(1.0) * (head * (0.75 + 0.6 * exp(-ax * 40.0)) + shaft * 0.85) + tint.rgb * (halo + tassel)) * smoothstep(1.0, 0.8, ax) * a, max(max(head, shaft), tassel) * 0.75 * a);
    } else if (effect == 38) {                                              // LOTUS: rows of pointed petals, seen from above
        float l = exp(-r * 9.0) * 1.2, solid = 0.0;
        for (int i = 0; i < 3; i++) {
            float big = 0.95 - 0.27 * float(i), turn = w + float(i) * 0.3927;
            float side_ = abs(mod(turn, 0.785398) - 0.392699) / 0.392699;
            float edge = big * (1.0 - 0.55 * pow(side_, 1.6));
            float in_ = smoothstep(edge + 0.012, edge - 0.012, r) * step(big * 0.30, r);
            l += exp(-abs(r - edge) * 55.0) * 0.8 + in_ * (0.10 + 0.22 * smoothstep(big * 0.3, big, r) + 0.12 * exp(-side_ * 9.0));
            solid = max(solid, in_);
        }
        fragColor = vec4(hot(l * smoothstep(1.0, 0.97, r)) * a, solid * 0.30 * a);
    } else if (effect == 39) {                                              // CHAIN: x across, y along; the seed: how many links. One lies flat, the next stands on edge
        float k = (y * 0.5 + 0.5) * seed;
        float one = mod(floor(k), 2.0), f = fract(k) - 0.5;
        vec2 q = vec2(ax, max(abs(f) * 2.9 - 0.75, 0.0));
        float ring = abs(length(q) - 0.62) - 0.20;
        float bar = max(ax - 0.20, abs(f) * 2.9 - 1.75);
        float d = one < 0.5 ? ring : bar;
        float solid = smoothstep(0.10, -0.06, d);
        float shine = 0.45 + 0.75 * smoothstep(0.0, -0.18, d) * (0.6 + 0.4 * sin(f * 9.0 + x * 3.0)) + 0.35 * exp(-abs(fract(y * 0.5 - Temps * 0.45) - 0.5) * 16.0);
        float halo = exp(-max(d, 0.0) * 4.5) * 0.30 * (1.0 - solid) * smoothstep(1.0, 0.75, ax);
        fragColor = vec4((mix(tint.rgb, vec3(1.0), 0.25 * shine) * shine * solid + tint.rgb * halo) * a, solid * 0.88 * a);
    } else if (effect == 40) {                                              // PRINT: the shadow of an open hand, one shape; the seed: how near it is, 0 to 63. The fingers are those of PrintShape.FINGERS
        vec2 q = p * 1.5;
        float shape = length(q) - 0.42;
        shape = blend(shape, finger(q, vec2(-0.20, -0.30), -49.0, 0.86, 0.10));
        shape = blend(shape, finger(q, vec2(-0.335, 0.30), -23.0, 0.80, 0.10));
        shape = blend(shape, finger(q, vec2(-0.115, 0.34), -7.0, 0.92, 0.105));
        shape = blend(shape, finger(q, vec2(0.115, 0.33), 8.0, 0.86, 0.10));
        shape = blend(shape, finger(q, vec2(0.325, 0.25), 25.0, 0.69, 0.09));
        float near = seed / 63.0;
        float inside = smoothstep(0.006, -0.006, shape);
        float veins = grain(q * 0.55 + vec2(0.0, Temps * 0.03)).b * 0.6 + grain(q * 1.3 - vec2(0.0, Temps * 0.05)).g * 0.4;
        float fire = smoothstep(0.10, 0.0, abs(veins - 0.5)) * near;
        float l = inside * (0.10 + 0.30 * near + 0.35 * fire + 0.35 * exp(shape * 16.0)) + exp(-abs(shape) * 110.0) * 1.1 + exp(-max(shape, 0.0) * 26.0) * 0.22 * (1.0 - inside);
        fragColor = vec4(hot(l) * a, inside * (0.42 + 0.20 * near) * a);
    } else if (effect == 41) {                                              // NIGHTFIRE: one tongue of black fire, its foot at y = -1, that burns red all around
        float k = y * 0.5 + 0.5;
        float sway = (grain(vec2(0.31, k * 0.20 - Temps * 0.30)).r - 0.5) * 1.5 * k * k;
        float lick = grain(vec2(x * 0.30, y * 0.16 - Temps * 0.42)).b * 0.6 + grain(vec2(x * 0.75, y * 0.36 - Temps * 0.70)).g * 0.4 - 0.5;
        float wide = 0.60 * pow(max(1.0 - k, 0.0), 0.75) * smoothstep(-0.10, 0.22, k);
        float d = abs(x + sway) - wide - lick * (0.30 + 0.75 * k);
        float core = smoothstep(-0.01, -0.12, d);
        float burns = exp(-abs(d + 0.05) * 20.0) + exp(-max(d, 0.0) * 9.0) * 0.15 * step(0.0, d);
        float ends = smoothstep(1.0, 0.72, ax) * smoothstep(1.0, 0.70, y) * smoothstep(-1.0, -0.86, y);
        vec3 fire = mix(tint.rgb, vec3(1.0, 0.62, 0.36), 0.55 * exp(-abs(d + 0.09) * 24.0));
        fragColor = vec4((fire * burns * 1.15 + vec3(0.03, 0.01, 0.02) * core) * ends * a, core * 0.94 * ends * a);
    } else if (effect == 42) {                                              // SCORCH: a round burn, dark, its ragged rim still red
        float rag = grain(p * 0.32).b * 0.6 + grain(p * 0.85).g * 0.4 - 0.5;
        float d = r - 0.72 - rag * 0.55;
        float dark = smoothstep(0.04, -0.22, d);
        float veins = smoothstep(0.045, 0.0, abs(grain(p * 0.50 + vec2(0.0, Temps * 0.02)).r - 0.5)) * smoothstep(0.0, -0.25, d);
        float ends = smoothstep(1.0, 0.86, r);
        fragColor = vec4(tint.rgb * (exp(-abs(d) * 16.0) * 0.85 + veins * 0.65) * ends * a, dark * 0.82 * ends * a);
    } else if (effect == 43) {                                              // NIGHTARC: a stroke of black fire, y along, its head at 1; x across: its outer side burns away
        float k = y * 0.5 + 0.5;
        float lick = grain(vec2(y * 0.60 + Temps * 0.10, x * 0.13 - Temps * 0.22)).b * 0.6 + grain(vec2(y * 1.50 + Temps * 0.16, x * 0.28 - Temps * 0.40)).g * 0.4 - 0.5;
        float d = x - 0.08 - lick * 2.1;
        float hairs = grain(vec2(x * 0.60, y * 0.035)).b * 0.6 + grain(vec2(x * 1.7, y * 0.06)).g * 0.4;
        float body = smoothstep(0.05, -0.16, d) * smoothstep(-1.0, -0.62, x) * smoothstep(0.24, 0.50, hairs + 0.45 * k);
        float ends = smoothstep(0.0, 0.30, k) * smoothstep(1.0, 0.95, k) * smoothstep(1.0, 0.80, x) * smoothstep(-1.0, -0.90, x);
        float rim = exp(-abs(d + 0.05) * 15.0) * (0.35 + 0.65 * k) + exp(-max(d, 0.0) * 7.0) * 0.12 * step(0.0, d);
        vec3 fire = mix(tint.rgb, vec3(1.0, 0.70, 0.50), 0.45 * exp(-abs(d + 0.06) * 34.0));
        fragColor = vec4((vec3(0.02, 0.01, 0.02) * body + fire * rim) * ends * a, body * 0.96 * ends * a);
    } else if (effect == 44) {                                              // PYRE: one fire, black, with a thin red hem; its foot at y = -1
        float k = y * 0.5 + 0.5;
        float lick = grain(vec2(x * 0.40, y * 0.13 - Temps * 0.30)).b * 0.6 + grain(vec2(x * 1.00, y * 0.30 - Temps * 0.52)).g * 0.4 - 0.5;
        float d = k - 0.52 * (1.0 - ax * ax) - lick * (0.45 + 1.1 * k);
        float body = smoothstep(0.03, -0.09, d);
        float ends = smoothstep(1.0, 0.78, ax) * smoothstep(1.0, 0.72, y) * smoothstep(-1.0, -0.50, y - 0.25 * ax * ax);
        float rim = exp(-abs(d + 0.03) * 24.0) * 0.85 + exp(-max(d, 0.0) * 9.0) * 0.12 * step(0.0, d);
        fragColor = vec4((vec3(0.03, 0.01, 0.02) * body + mix(tint.rgb, vec3(1.0, 0.70, 0.50), 0.35 * exp(-abs(d + 0.04) * 46.0)) * rim) * ends * a, body * 0.94 * ends * a);
    } else if (effect == 45) {                                              // FIREWALL: black fire all around a place, x around it, its foot at y = -1, a thin red hem on top
        float k = y * 0.5 + 0.5;
        float lick = grain(vec2(x * 1.5, k * 0.26 - Temps * 0.20)).b * 0.6 + grain(vec2(x * 3.5, k * 0.55 - Temps * 0.36)).g * 0.4 - 0.5;
        float d = k - 0.40 - lick * (0.45 + 0.95 * k);
        float body = smoothstep(0.03, -0.10, d);
        float ends = smoothstep(1.0, 0.82, k);
        float rim = exp(-abs(d + 0.03) * 24.0) * 0.85 + exp(-max(d, 0.0) * 9.0) * 0.10 * step(0.0, d) + exp(-k * 16.0) * 0.45;
        fragColor = vec4((vec3(0.03, 0.01, 0.02) * body + mix(tint.rgb, vec3(1.0, 0.70, 0.50), 0.35 * exp(-abs(d + 0.04) * 46.0)) * rim) * ends * a, body * 0.90 * ends * a);
    } else if (effect == 46) {                                              // RING: a plain circle to aim at, its color always readable
        float line = smoothstep(0.10, 0.06, abs(r - 0.88)), rim = smoothstep(0.17, 0.10, abs(r - 0.88));
        fragColor = vec4(mix(vec3(0.05), tint.rgb, line) * rim, rim) * a;
    } else if (effect == 47) {                                              // LIQUID: metal that floats, white inside, darker where it cools
        vec3 q = vec3(p, 1.0);
        float d = 1.0;
        for (int i = 0; i < 26 && d > 0.004 && q.z > -1.0; i++) {
            d = drop(q);
            q.z -= max(d, 0.003) * 0.9;
        }
        if (d > 0.02) discard;
        vec2 e = vec2(0.012, 0.0);
        vec3 n = normalize(vec3(drop(q + e.xyy) - drop(q - e.xyy), drop(q + e.yxy) - drop(q - e.yxy), drop(q + e.yyx) - drop(q - e.yyx)));
        vec2 on = q.xy * 0.13 + n.xy * 0.04;
        float flow = grain(on + vec2(Temps * 0.020, -Temps * 0.014)).r * 0.6 + grain(on * 2.3 - Temps * 0.03).g * 0.4;
        float heat = clamp(smoothstep(0.30, 0.72, flow) * 0.70 + 0.22 * n.z + 0.05 * sin(Temps * 1.7), 0.0, 1.0);
        vec3 color = mix(vec3(0.42, 0.05, 0.015), vec3(1.0, 0.36, 0.05), smoothstep(0.05, 0.5, heat));
        color = mix(color, vec3(1.0, 0.88, 0.52), smoothstep(0.55, 1.05, heat) * 0.85);
        float shine = pow(max(dot(n, normalize(vec3(-0.45, 0.75, 0.7))), 0.0), 38.0) + 0.35 * pow(max(dot(n, normalize(vec3(0.7, -0.2, 0.6))), 0.0), 18.0);
        color += vec3(1.0, 0.95, 0.85) * shine * 0.9 + tint.rgb * pow(1.0 - max(n.z, 0.0), 2.5) * 0.6;     // lit at its rim by its flame
        fragColor = vec4(color * a, a);
    }
}
