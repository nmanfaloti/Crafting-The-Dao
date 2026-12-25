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
    } else if (effect == 22) {                                              // RING: a plain circle to aim at, its color always readable
        float line = smoothstep(0.10, 0.06, abs(r - 0.88)), rim = smoothstep(0.17, 0.10, abs(r - 0.88));
        fragColor = vec4(mix(vec3(0.05), tint.rgb, line) * rim, rim) * a;
    } else if (effect == 23) {                                              // LIQUID: metal that floats, white inside, darker where it cools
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
