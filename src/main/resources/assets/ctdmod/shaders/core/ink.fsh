#version 150

// The two inks of Wudang (see InkBrush.java), black and white, thick enough to hide what is behind. The whole part of the
// coordinates tells which shape it is and its seed, the rest is the place in its square, from -1 to 1.
uniform sampler2D Sampler0;
uniform float Time;

in vec2 uv;
in vec4 tint;                                            // which ink, 0 black to 1 white; two numbers of the shape; how much it is seen
in vec3 place;
out vec4 fragColor;

const float PACK = 8.0;
const vec3 BLACK = vec3(0.012, 0.014, 0.024);
const vec3 WHITE = vec3(0.95, 0.96, 0.975);

float noise(vec2 p) {
    return textureLod(Sampler0, p, 0.0).r;
}

vec3 ink(float tone) {
    return mix(BLACK, WHITE, clamp(tone, 0.0, 1.0));
}

vec2 turned(vec2 p, float a) {
    float c = cos(a), s = sin(a);
    return vec2(c * p.x - s * p.y, s * p.x + c * p.y);
}

// A stroke of the brush: y goes from its tail to its head. Dry, the hairs leave gaps.
vec4 stroke(vec2 p, float tone, float dry, float seed) {
    float along = p.y * 0.5 + 0.5;
    float wide = (0.30 + 0.70 * smoothstep(0.0, 0.45, along)) * sqrt(clamp((1.0 - along) * 11.0, 0.0, 1.0));
    float rough = noise(vec2(p.x * 0.11 + seed * 0.23, along * 0.8 + seed * 0.07)) - 0.5;
    float edge = abs(p.x) / max(wide, 0.001) + 0.55 * rough;
    float hair = 0.7 * noise(vec2(p.x * 0.42 + seed * 0.137, along * 0.10 + seed * 0.31)) + 0.3 * noise(vec2(p.x * 1.3 + seed * 0.4, along * 0.22));
    float gap = mix(0.52, 0.22, along) + 0.55 * dry - 0.10;
    float body = smoothstep(1.0, 0.86, edge) * smoothstep(gap - 0.07, gap + 0.05, hair);
    // a thin line of the other ink round it: seen on any ground
    float rim = smoothstep(1.16, 1.0, edge) * smoothstep(gap - 0.10, gap + 0.02, hair);
    float wet = smoothstep(0.62, 0.80, hair) * 0.16 * (1.0 - 2.0 * tone) + 0.10 * tone * (hair - 0.6);
    return vec4(mix(ink(1.0 - tone), ink(tone) + wet, body), max(body, 0.75 * rim));
}

// Above 0 in the white half, under it in the black one, as Halves.java tells it.
float half_(vec2 p) {
    float f = p.y > 0.0 ? max(p.x, 0.5 - length(p - vec2(0.0, 0.5))) : min(p.x, length(p + vec2(0.0, 0.5)) - 0.5);
    f = min(f, length(p - vec2(0.0, 0.5)) - 0.15);
    return max(f, 0.15 - length(p + vec2(0.0, 0.5)));
}

// Lines of the other ink that thicken as the strike comes.
float veins(float boil, float come) {
    float wide = 0.008 + 0.030 * come;
    float line = min(min(abs(boil - 0.42), abs(boil - 0.52)), abs(boil - 0.62));
    return smoothstep(wide + 0.006, wide, line);
}

// The two halves. a: how near the black one is to strike, b: the same for the white one. What does not strike fades.
vec4 halves(vec2 p, float a, float b) {
    float r = length(p);
    float f = half_(p);
    float aa = fwidth(f) + 0.002;
    float white = smoothstep(-aa, aa, f);
    float mine = mix(a, b, white);
    float other = mix(b, a, white);
    float grain = noise(place.xz * 0.045) * 0.6 + noise(place.xz * 0.16 + 0.4) * 0.4;
    vec3 c = ink(white) + (0.5 - white) * 0.22 * smoothstep(0.45, 0.75, grain);
    // it boils before it strikes
    float boil = noise(place.xz * 0.13 + vec2(0.0, Time * 0.10)) * 0.5 + noise(place.xz * 0.21 - vec2(Time * 0.13, 0.0)) * 0.5;
    c = mix(c, ink(1.0 - white), step(0.01, mine) * veins(boil, mine));
    // the line between them, and the outline
    float line = smoothstep(0.030, 0.014, abs(f)) * step(0.001, a + b);
    c = mix(c, ink(1.0 - white), line);
    float rim = smoothstep(0.955, 0.965, r);
    c = mix(c, r < 0.982 ? BLACK : WHITE, rim);
    float seen = mix(1.0, 0.34, step(0.02, other) * (1.0 - step(0.02, mine)) * (1.0 - rim) * (1.0 - line));
    return vec4(c, seen * smoothstep(1.0, 0.992, r));
}

// A ring that one stroke draws. a: how much of it is there, b: how thick it is.
vec4 circle(vec2 p, float tone, float a, float b, float seed) {
    float r = length(p);
    float turn = fract(atan(p.y, p.x) / 6.2831853 + 0.5);
    float thick = 0.02 + 0.30 * b;
    float middle = 0.97 - thick;
    vec4 c = stroke(vec2((r - middle) / thick, 2.0 * turn / max(a, 0.01) - 1.0), tone, 0.10, seed);
    return vec4(c.rgb, c.a * step(turn, a));
}

// Water that goes down in its middle. a: how fast, b: how wide the hole is.
vec4 swirl(vec2 p, float a, float b) {
    float r = length(p);
    float deep = log(r + 0.06);
    vec2 q = turned(p, 2.6 * deep + Time * (1.2 + 3.0 * a));
    float arms = 0.5 + 0.5 * sin(3.0 * atan(q.y, q.x));
    vec2 w = turned(p, 3.4 * deep + Time * (0.9 + 2.4 * a));
    float hair = noise(w * 0.30 + 0.5) * 0.6 + noise(w * 0.85) * 0.4;
    float white = smoothstep(0.50, 0.62, 0.42 * arms + 0.58 * hair + 0.05);
    float foam = smoothstep(0.90, 1.0, arms) * smoothstep(0.35, 0.6, hair);
    vec3 c = mix(BLACK, vec3(0.55, 0.60, 0.68), 0.55 * white);
    c = mix(c, WHITE, max(foam, smoothstep(0.66, 0.74, 0.42 * arms + 0.58 * hair)));
    c = mix(BLACK, c, smoothstep(b, b + 0.22, r));
    float rim = smoothstep(0.945, 0.955, r);
    c = mix(c, r < 0.978 ? WHITE : BLACK, rim);
    return vec4(c, smoothstep(1.0, 0.99, r) * mix(0.94, 1.0, rim));
}

// Ink that was thrown. a: from 0, when it bursts, to 1, when nothing is left.
vec4 splash(vec2 p, float tone, float a, float seed) {
    float r = length(p);
    float turn = atan(p.y, p.x) / 6.2831853;
    float grown = 1.0 - (1.0 - a) * (1.0 - a);
    float ray = textureLod(Sampler0, vec2(turn * 2.0 + seed * 0.17, seed * 0.31), 0.0).r * 0.6 + textureLod(Sampler0, vec2(turn * 5.0 + seed * 0.07, seed * 0.13 + 0.4), 0.0).r * 0.4;
    float far = grown * (0.30 + 1.05 * smoothstep(0.40, 0.75, ray));
    float f = r - far;
    // drops that left it
    vec2 cell = vec2(turn * 13.0, r * 5.0 - grown * 4.0);
    vec2 in_ = fract(cell) - 0.5;
    float chance = fract(sin(dot(floor(cell) + seed, vec2(12.9898, 78.233))) * 43758.5453);
    float drop = length(in_ * vec2(r * 3.0, 1.0)) - 0.34 * chance;
    f = min(f, chance > 0.55 && r < 0.95 * grown ? drop * 0.12 : 1.0);
    float hollow = smoothstep(0.55, 1.0, a) * 1.1;                                        // it goes from the middle outwards
    float left = smoothstep(hollow - 0.25, hollow, r + 0.35 * noise(p * 0.3 + seed * 0.1));
    float body = smoothstep(0.012, -0.004, f) * left;
    float rim = smoothstep(0.034, 0.016, f) * left;
    return vec4(mix(ink(1.0 - tone), ink(tone), body), max(body, 0.7 * rim) * smoothstep(1.0, 0.9, r));
}

// Squares of both inks. The seed is how many of them there are from the middle to the edge; a tells which one strikes, under
// one half the black ones, and how near that is; b how much of what struck still boils.
vec4 squares(vec2 p, float a, float b, float many) {
    float r = length(p);
    vec2 cell = p * many;
    vec2 at = floor(cell);
    float white = mod(at.x + at.y, 2.0) < 0.5 ? 1.0 : 0.0;
    vec2 in_ = abs(fract(cell) - 0.5) * 2.0;
    float edge = max(in_.x, in_.y);
    float strikes = a < 0.5 ? 1.0 - white : white;
    float come = a < 0.5 ? a * 2.0 : a * 2.0 - 1.0;
    float grain = noise(place.xz * 0.05) * 0.6 + noise(place.xz * 0.17 + 0.4) * 0.4;
    vec3 c = ink(white) + (0.5 - white) * 0.16 * smoothstep(0.45, 0.75, grain);
    // the frame closes on the middle: when it is there, it strikes
    float frame = abs(edge - (1.0 - come) * 0.88);
    float aa = fwidth(edge) * 1.5;
    float drawn = smoothstep(0.12 + aa, 0.10, frame) * step(0.01, come);
    float boil = noise(place.xz * 0.15 + vec2(0.0, Time * 0.12)) * 0.5 + noise(place.xz * 0.24 - vec2(Time * 0.15, 0.0)) * 0.5;
    float hot = strikes * step(0.01, come) * 0.8 * veins(boil, come);
    c = mix(c, ink(1.0 - white), max(strikes * drawn, max(hot, (1.0 - strikes) * b * smoothstep(0.50, 0.54, boil))));
    // what is safe loses its colour and lies still: told at one glance
    c = mix(c, vec3(0.30 + 0.28 * white), (1.0 - strikes) * smoothstep(0.02, 0.22, come));
    c = mix(c, vec3(0.5), smoothstep(0.96, 1.0, edge) * 0.8);
    float rim = smoothstep(0.980, 0.984, r);
    c = mix(c, r < 0.993 ? BLACK : WHITE, rim);
    return vec4(c, smoothstep(1.0, 0.998, r));
}

// Black water over all the ground; x is how far from its edge, in blocks.
vec4 cover(vec2 p, float tone) {
    float far = max(p.x, 0.0) * 20.0;
    float wave = noise(place.xz * 0.030 + vec2(Time * 0.012, 0.0)) * 0.5 + noise(place.xz * 0.075 - vec2(0.0, Time * 0.018)) * 0.5;
    float line = smoothstep(0.030, 0.010, abs(wave - 0.5)) * 0.32 + smoothstep(0.022, 0.006, abs(wave - 0.61)) * 0.22;
    float lap = smoothstep(0.24, 0.12, far) + 0.55 * smoothstep(0.10, 0.04, abs(far - 0.55 - 0.35 * sin(Time * 2.4)));
    vec3 c = mix(ink(tone), ink(1.0 - tone), clamp(max(line * smoothstep(0.0, 3.0, far), lap), 0.0, 1.0));
    return vec4(c, 1.0);
}

// A wave that stands: x goes round, y up. Its crest is torn into foam.
vec4 surge(vec2 p, float tone, float seed) {
    float up = p.y * 0.5 + 0.5;
    float turn = p.x * 0.5;
    float claw = textureLod(Sampler0, vec2(turn * 6.0 + seed * 0.1, 0.3 + Time * 0.05), 0.0).r * 0.6 + textureLod(Sampler0, vec2(turn * 15.0, 0.7 - Time * 0.09), 0.0).r * 0.4;
    float top = 0.58 + 0.85 * (claw - 0.42);
    float body = smoothstep(top + 0.02, top - 0.02, up);
    float run = noise(vec2(turn * 9.0, up * 0.35 - Time * 0.35)) * 0.6 + noise(vec2(turn * 24.0, up * 0.6 - Time * 0.55)) * 0.4;
    float foam = max(smoothstep(top - 0.17, top - 0.11, up), smoothstep(0.60, 0.68, run) * 0.75);
    return vec4(mix(ink(tone), ink(1.0 - tone), foam), body * smoothstep(0.0, 0.10, up));
}

// A drop of ink that flies: round at its head, drawn out behind it. a: how much of its length its head is.
vec4 drop(vec2 p, float tone, float a, float seed) {
    float behind = clamp((1.0 - 2.0 * a - p.y) / max(2.0 - 2.0 * a, 0.01), 0.0, 1.0);          // 0 at its head, 1 at the end of its tail
    float ahead = clamp((p.y - 1.0 + a) / max(a, 0.01), 0.0, 1.0);
    float wide = 0.84 * sqrt(1.0 - ahead * ahead) * pow(1.0 - behind, 1.5);
    float bent = 0.7 * (noise(vec2(behind * 0.35 + seed * 0.17, seed * 0.29)) - 0.5) * behind;
    float f = abs(p.x - bent) - wide;
    float body = smoothstep(0.06, -0.06, f);
    float rim = smoothstep(0.20, 0.08, f) * step(behind, 0.96);
    float shine = smoothstep(0.24, 0.10, length(vec2(p.x + 0.28, (p.y - 1.0 + a * 1.1) / max(a, 0.01) * 0.8))) * 0.75;
    return vec4(mix(ink(1.0 - tone), mix(ink(tone), vec3(tone < 0.5 ? 0.85 : 1.0), shine) - 0.16 * tone * smoothstep(-0.2, 0.7, p.x), body), max(body, 0.65 * rim));
}

// A jet that comes out of the ground: three tongues of ink that bend and tear, and drops that go on. a: from 0 to 1, its whole life.
vec4 jet(vec2 p, float tone, float a, float seed) {
    float up = p.y * 0.5 + 0.5;
    float top = sin(3.1416 * pow(a, 0.55)) * 0.90;
    float edge = 1.0;
    float hair = noise(vec2(p.x * 0.35 + seed * 0.19, up * 0.16 - Time * 0.30));
    for (int i = 0; i < 3; i++) {
        float own = fract(seed * 0.618 + float(i) * 0.37);
        float mine = top * (i == 1 ? 1.0 : 0.50 + 0.32 * own);
        float k = up / max(mine, 0.01);
        float bend = (float(i) - 1.0 + 0.5 * (own - 0.5)) * 0.62 * k * k;
        float wave = 0.22 * (noise(vec2(up * 0.45 - Time * 0.5 + seed * 0.21, own)) - 0.5) * k;
        float wide = (i == 1 ? 0.27 : 0.17) * pow(max(1.0 - k, 0.0), 0.45) * (0.75 + 0.9 * (hair - 0.3)) + 0.05 * smoothstep(0.75, 0.92, k) * step(k, 1.0);
        edge = min(edge, k < 1.0 ? abs(p.x - bend - wave) - wide : 1.0);
    }
    // it spreads at its foot
    edge = min(edge, abs(p.x) - 0.62 * exp(-up * 16.0) * smoothstep(0.0, 0.25, top) * (0.8 + 0.5 * hair));
    // what it throws higher than itself
    for (int i = 0; i < 6; i++) {
        float own = fract(seed * 0.37 + float(i) * 0.618);
        float high = sin(3.1416 * clamp(a * (0.85 + 0.3 * own), 0.0, 1.0)) * (0.55 + 0.42 * fract(own * 7.3));
        vec2 at = vec2((own - 0.5) * 1.5 * (0.35 + a), high);
        edge = min(edge, (length((vec2(p.x, up) - at) * vec2(1.0, 3.4)) - 0.055 - 0.05 * fract(own * 3.7)));
    }
    float body = smoothstep(0.015, -0.015, edge);
    float rim = smoothstep(0.085, 0.035, edge);
    return vec4(mix(ink(1.0 - tone), ink(tone) + (0.5 - tone) * 0.7 * smoothstep(0.58, 0.72, hair), body), max(body, 0.8 * rim));
}

// Rings on the water. a: from 0 to 1, their whole life.
vec4 ripples(vec2 p, float a) {
    float r = length(p);
    float grown = 1.0 - (1.0 - a) * (1.0 - a);
    float seen = 0.0;
    float white = 0.0;
    float bent = 0.030 * (noise(vec2(atan(p.y, p.x) / 6.2831853 * 3.0, 0.2)) - 0.5);
    for (int i = 0; i < 4; i++) {
        float at = grown - 0.17 * float(i);
        float wide = 0.040 * (1.0 - 0.18 * float(i)) * (1.0 - 0.6 * a);
        float off = abs(r + bent - at);
        float here = at > 0.02 ? smoothstep(wide, wide * 0.7, off) * (1.0 - 0.2 * float(i)) : 0.0;
        white = here > seen ? (r + bent > at ? 1.0 : 0.0) : white;
        seen = max(seen, here);
    }
    return vec4(ink(white), seen * (1.0 - a * a) * smoothstep(1.0, 0.94, r));
}

// A pool that spreads on the ground, its edge as water on paper. a: how much of its square it covers.
vec4 pool(vec2 p, float tone, float a, float seed) {
    float r = length(p);
    vec2 on = p / max(r, 0.001);
    float edge = 0.55 * (noise(on * 0.22 + seed * 0.13) - 0.5) + 0.22 * (noise(on * 0.75 + seed * 0.31) - 0.5);
    float f = r - a * (0.84 + edge);
    float grain = noise(place.xz * 0.06);
    float body = smoothstep(0.02, -0.01, f);
    float rim = smoothstep(0.055, 0.03, f);
    return vec4(mix(ink(1.0 - tone), ink(tone) + (0.5 - tone) * 0.2 * smoothstep(0.5, 0.8, grain), body), max(body * 0.96, 0.8 * rim));
}

void main() {
    vec2 which = floor(uv / PACK);
    vec2 p = uv - which * PACK - PACK * 0.5;
    int kind = int(which.x + 0.5);
    float seed = which.y;
    vec4 c = kind == 0 ? stroke(p, tint.r, tint.g, seed)
            : kind == 1 ? halves(p, tint.g, tint.b)
            : kind == 2 ? circle(p, tint.r, tint.g, tint.b, seed)
            : kind == 3 ? swirl(p, tint.g, tint.b)
            : kind == 4 ? splash(p, tint.r, tint.g, seed)
            : kind == 5 ? squares(p, tint.g, tint.b, max(seed, 1.0))
            : kind == 6 ? cover(p, tint.r)
            : kind == 7 ? surge(p, tint.r, seed)
            : kind == 8 ? drop(p, tint.r, tint.g, seed)
            : kind == 9 ? jet(p, tint.r, tint.g, seed)
            : kind == 10 ? ripples(p, tint.g)
            : pool(p, tint.r, tint.g, seed);
    float seen = clamp(c.a, 0.0, 1.0) * tint.a;
    if (seen < 0.004) {
        discard;
    }
    fragColor = vec4(clamp(c.rgb, 0.0, 1.0) * seen, seen);
}
