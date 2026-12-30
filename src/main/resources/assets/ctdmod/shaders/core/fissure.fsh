#version 150

// Broken ground (see Fissure.java). Each pixel follows the eye down into the crack until it meets a wall or the
// magma. Lengths are in blocks.
uniform sampler2D Sampler0;
uniform float GameTime;

in vec3 fromEye;
in vec2 coords;
in vec4 tint;
in vec3 daylight;
out vec4 fragColor;

const float MAGMA = 0.90;                                // depth of the magma
const float STEEP = 9.0;                                 // slope of the walls
const float WIDEST = 0.36;                               // half width of the main cracks

float radius;
float seed;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7)) + seed * 17.0) * 43758.5453);
}

float soft(vec2 p) {
    vec2 i = floor(p);
    vec2 f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

// Distance to the nearest edge between two slabs, for slabs of about one unit.
float rift(vec2 p) {
    vec2 cell = floor(p);
    vec2 local = p - cell;
    vec2 mine = vec2(9.0);
    vec2 slabs[9];
    for (int i = 0; i < 9; i++) {
        vec2 c = vec2(float(i % 3), float(i / 3)) - 1.0;
        vec2 q = c + 0.2 + 0.6 * vec2(hash(cell + c), hash(cell + c + 71.0)) - local;
        slabs[i] = q;
        if (dot(q, q) < dot(mine, mine)) {
            mine = q;
        }
    }
    float edge = 9.0;
    for (int i = 0; i < 9; i++) {
        vec2 q = slabs[i];
        if (dot(q - mine, q - mine) > 1e-4) {
            edge = min(edge, dot(0.5 * (mine + q), normalize(q - mine)));
        }
    }
    return edge;
}

// Half width of the cracks there, 0 where the ground is whole.
float widest(vec2 p) {
    float far = length(p) / radius + (soft(p * 0.9 + 5.0) - 0.5) * 0.35;
    float grown = smoothstep(0.0, 0.35, tint.a * 1.35 - far);                               // it opens from the middle
    return WIDEST * grown * smoothstep(1.0, 0.25, far);
}

// How far inside a crack p is; negative on the slabs.
float inside(vec2 p) {
    float wide = widest(p);
    vec2 bent = p + (vec2(soft(p * 2.3), soft(p * 2.3 + 9.0)) - 0.5) * 0.42;
    float main_ = wide * mix(0.35, 1.15, soft(p * 0.7 + 30.0)) - rift(bent * 0.52) / 0.52;
    float small = wide * 0.42 * (soft(p * 1.1 + 50.0) - 0.45) - rift(bent * 1.05 + 20.0) / 1.05;   // a few only
    return max(main_, small) - 0.25 * smoothstep(0.05, 0.0, wide);
}

float stone(vec2 p) {
    return texture(Sampler0, p * 0.30).r * 0.45 + texture(Sampler0, p * 0.85 + 0.3).g * 0.35 + texture(Sampler0, p * 2.3).b * 0.20;
}

vec3 magma(vec2 p) {
    float t = GameTime * 1200.0;
    vec2 q = p + (vec2(soft(p * 1.6 + t * 0.12), soft(p * 1.6 + 9.0 - t * 0.10)) - 0.5) * 0.9;
    float n = soft(q * 2.4 + vec2(t * 0.16, 0.0)) * 0.55 + stone(q * 0.8 + vec2(0.0, t * 0.02)) * 0.55;
    float burns = smoothstep(0.0, 0.4, max(tint.r, max(tint.g, tint.b)));               // black: dry ground
    vec3 crust = tint.rgb * tint.rgb * vec3(0.40, 0.16, 0.14);
    vec3 c = mix(crust, tint.rgb * vec3(1.15, 0.62, 0.45), smoothstep(0.36, 0.52, n));
    c = mix(c, min(tint.rgb * 1.25 + vec3(0.05, 0.16, 0.05), vec3(1.0)), smoothstep(0.50, 0.62, n));
    return mix(c, vec3(1.0, 0.95, 0.70), smoothstep(0.62, 0.76, n)) * burns;
}

void main() {
    radius = floor(coords.x / 4.0) / 8.0;
    seed = floor(coords.y / 4.0);
    vec2 p = (coords - 4.0 * vec2(floor(coords.x / 4.0), seed) - 2.0) * radius;
    float rough = (stone(p * 1.6) - 0.5) * 0.10;         // ragged lips
    float open = inside(p);
    open += rough * smoothstep(0.15, 0.0, abs(open));
    float blur = max(fwidth(open), 1e-4);
    float hole = smoothstep(-blur, blur, open) * smoothstep(0.0, 0.05, tint.a);

    // on the slabs: scorched lips, and the light from below
    float glow = exp(min(open, 0.0) * 4.5) * smoothstep(0.02, 0.6, tint.a) * smoothstep(1.05, 0.4, length(p) / radius);
    float dark = smoothstep(-0.14, 0.0, open) * 0.62;
    vec3 light = tint.rgb * vec3(1.0, 0.70, 0.55) * glow * 0.24;
    float cover = dark;

    if (hole > 0.0) {
        vec3 eye = normalize(fromEye);
        vec2 slide = eye.xz / max(-eye.y, 0.08);         // sideways way for each block of depth
        float pace = 0.8 / (length(slide) + 1.0 / STEEP);
        float depth = 0.0;
        vec2 at = p;
        float gap = max(open, 0.004);
        for (int i = 0; i < 26 && depth < MAGMA; i++) {  // each step stops short of the walls
            depth += max(gap, 0.002) * pace;
            at = p + slide * depth;
            gap = inside(at) - depth / STEEP;
            if (gap < 0.0015) {
                break;
            }
        }
        vec3 colour;
        if (depth >= MAGMA) {
            at = p + slide * MAGMA;
            float shore = smoothstep(0.0, 0.10, inside(at) - MAGMA / STEEP);
            colour = magma(at) * mix(0.45, 1.0, shore);
        } else {
            const float H = 0.02;
            float here = inside(at);
            vec2 grad = vec2(inside(at + vec2(H, 0.0)) - here, inside(at + vec2(0.0, H)) - here) / H;
            vec2 along = vec2(-grad.y, grad.x);
            vec2 face = vec2(dot(at, normalize(along + 1e-4)), depth * 1.4);                 // the wall, laid flat
            float grit = stone(face * 1.3);
            float bump = stone(face * 1.3 + vec2(0.02, 0.03)) - grit;
            vec3 normal = normalize(vec3(grad.x * STEEP, 1.6, grad.y * STEEP) + bump * 9.0);
            float bed = smoothstep(0.16, 0.34, depth + (grit - 0.5) * 0.35);
            vec3 rock = mix(vec3(0.30, 0.20, 0.13), vec3(0.22, 0.20, 0.20), bed) * (0.45 + 1.1 * grit);
            float sky = (0.35 + 0.65 * max(dot(normal, normalize(vec3(0.35, 0.85, 0.40))), 0.0)) * mix(1.0, 0.10, smoothstep(0.0, 0.60, depth));
            float lava = smoothstep(0.0, 0.9, tint.a) * exp((depth - MAGMA) * 4.2) * (0.7 + 0.9 * grit);
            colour = rock * sky * daylight + (rock * 2.2 + 0.05) * tint.rgb * vec3(1.35, 0.62, 0.35) * lava * 1.6;
        }
        light = mix(light, colour, hole);
        cover = mix(cover, 1.0, hole);
    }
    if (max(light.r, light.g) + cover < 0.01) {
        discard;
    }
    fragColor = vec4(light, cover);
}
