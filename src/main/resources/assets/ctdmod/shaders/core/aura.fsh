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

// ---- inside the balls

// Noise in a volume, from two slices of the texture.
float cloud(vec3 v) {
    float n = grain(v.xy * 0.115 + v.z * 0.063).r + grain(v.yz * 0.108 + v.x * 0.070 + 0.4).r;
    return clamp((n - 1.0) * 1.7 + 0.5, 0.0, 1.0);
}

// Point of the shell of radius s seen through p, turned round the vertical by a.
vec3 shell(vec2 p, float s, float a) {
    vec3 v = vec3(p, sqrt(max(s * s - dot(p, p), 0.0)));
    v.xz = turn(a) * v.xz;
    return v;
}

// Rim and reflections of a glassy ball.
vec3 sheen(vec2 p, float r, vec3 tone) {
    float key = smoothstep(0.26, 0.0, length((p - vec2(-0.42, 0.58)) * turn(-0.65) * vec2(1.0, 2.6)));
    float low = smoothstep(0.09, 0.0, abs(r - 0.87)) * smoothstep(0.3, 1.0, dot(p, vec2(0.64, -0.77)) / max(r, 1e-3));
    return tone * (pow(r, 5.0) * 0.85 + smoothstep(0.91, 0.97, r) * 0.45) + vec3(key * 0.75) + tone * low * 0.5;
}

// How deep p is in a tapering stroke from a to b; negative outside.
float stroke(vec2 p, vec2 a, vec2 b, float ra, float rb) {
    vec2 ab = b - a;
    float k = clamp(dot(p - a, ab) / max(dot(ab, ab), 1e-5), 0.0, 1.0);
    return mix(ra, rb, k) - length(p - a - ab * k);
}

// Place on its winding path of a point of a serpent, k = 0 at the head.
vec3 path(float phase, float reach, float wave, float slope) {
    vec3 v = vec3(cos(phase), wave * (0.55 * sin(phase * 1.5 + 0.6) + 0.45 * sin(phase * 4.0)), sin(phase));
    v.xy = turn(slope) * v.xy;
    return normalize(v) * reach;
}

// Body of a serpent. Returns (depth in the body, position along it 0-1, z, side -1 to 1); x <= 0 when missed.
// front: 1 = only what is nearer than the ball's middle, -1 = only what is behind.
vec4 serpent(vec2 p, float head, float reach, float wave, float slope, float len, float thick, float front) {
    vec4 best = vec4(-1.0, 0.0, -9.0, 0.0);
    vec3 a = path(head, reach, wave, slope);
    for (int i = 1; i <= 40; i++) {
        float k = float(i) / 40.0;
        vec3 b = path(head - k * len, reach, wave, slope);
        float z = (a.z + b.z) * 0.5;
        if (z * front >= 0.0) {
            float girth = thick * (0.72 + 0.5 * smoothstep(0.0, 0.25, k)) * pow(1.0 - k, 0.55) * (1.0 + 0.22 * z);
            vec2 ab = b.xy - a.xy;
            float m = clamp(dot(p - a.xy, ab) / max(dot(ab, ab), 1e-5), 0.0, 1.0);
            vec2 off = p - a.xy - ab * m;
            float deep = 1.0 - length(off) / max(girth, 1e-4);
            if (deep > best.x) {
                float side = sign(ab.x * off.y - ab.y * off.x) * (1.0 - deep);
                best = vec4(deep, k - (1.0 - m) / 40.0, z, side);
            }
        }
        a = b;
    }
    return best;
}

const vec3 DEEP_GOLD = vec3(0.40, 0.12, 0.02);
const vec3 GOLD = vec3(1.0, 0.64, 0.14);
const vec3 PALE_GOLD = vec3(1.0, 0.95, 0.70);

// Draws colour over what is there.
void over(inout vec3 light, inout float cover, vec3 colour, float amount) {
    light = mix(light, colour, amount);
    cover = mix(cover, 1.0, amount);
}

// Height of a bolt of lightning along x.
float bolt(float x, float beat) {
    return (grain(vec2(x * 0.10, hash(beat))).r - 0.5) * 1.6 + (grain(vec2(x * 0.42, hash(beat + 3.0))).r - 0.5) * 0.35;
}

vec3 gilded(float lit) {
    return mix(mix(DEEP_GOLD, GOLD, smoothstep(0.05, 0.60, lit)), PALE_GOLD, smoothstep(0.62, 1.0, lit));
}

// The dragon of light: coiled round the ball, in profile, chasing its pearl. The whole coil turns.
const float COIL = 0.76;

float coil(float k, float t) {
    return COIL + 0.045 * sin(k * 15.0 - t * 2.4) * smoothstep(0.0, 0.15, k);
}

void claw(vec2 p, float at, float back, float t, inout vec3 light, inout float cover) {
    vec2 out_ = vec2(cos(-at), sin(-at));
    vec2 along = vec2(out_.y, -out_.x);                          // towards the tail
    vec2 hip = out_ * (COIL + 0.02 * back);
    float step_ = 0.03 * sin(t * 3.0 + at * 4.0);
    vec2 knee = hip + out_ * 0.10 * back - along * (0.07 + step_);
    vec2 foot = knee + out_ * 0.055 * back + along * -0.085;
    float limb = max(stroke(p, hip, knee, 0.050, 0.030), stroke(p, knee, foot, 0.030, 0.020));
    for (int i = -1; i <= 1; i++) {
        vec2 toe = foot - along * 0.055 + out_ * (float(i) * 0.034 + 0.01 * back);
        limb = max(limb, stroke(p, foot, toe, 0.014, 0.003));
    }
    over(light, cover, vec3(0.14, 0.04, 0.01), smoothstep(-0.014, -0.004, limb));
    over(light, cover, gilded(0.28 + limb * 20.0), smoothstep(0.0, 0.010, limb));
}

void dragon(vec2 p, float t, inout vec3 light, inout float cover) {
    const float LENGTH = 5.0;
    p = turn(-t * 0.55) * p;                                     // the head stays at angle 0, going up
    float r = length(p);
    float pixel = fwidth(p.x) + fwidth(p.y);
    claw(p, 1.05, 1.0, t, light, cover);
    claw(p, 1.35, -1.0, t, light, cover);
    claw(p, 2.95, 1.0, t, light, cover);
    claw(p, 3.25, -1.0, t, light, cover);

    float k = mod(-atan(p.y, p.x), 6.28318) / LENGTH;            // 0 at the neck, 1 at the tip of the tail
    if (k < 1.0) {
        float girth = 0.088 * mix(0.78, 1.0, smoothstep(0.0, 0.22, k)) * pow(1.0 - k, 0.55);
        float side = (r - coil(k, t)) / max(girth, 1e-4);        // 1 = back (outside), -1 = belly
        float saw = fract(k * 34.0);
        float crest = 1.0 + 0.62 * pow(1.0 - saw, 1.4) * smoothstep(0.0, 0.10, saw);
        float px = min(pixel / max(girth, 1e-4), 0.6);
        float fin = smoothstep(crest + px, crest - px, side) * step(0.0, side);
        over(light, cover, mix(vec3(0.85, 0.22, 0.03), PALE_GOLD, smoothstep(1.0, 1.55, side)), fin * smoothstep(1.0, 0.94, k));
        float body = smoothstep(1.0 + px, 1.0 - px, abs(side));
        if (body > 0.0) {
            vec2 out_ = p / r;
            vec3 n = vec3(out_ * side, sqrt(max(1.0 - side * side, 0.0)));
            vec2 c = vec2(k * 62.0, side * 2.6);                 // overlapping scales
            c.x += 0.5 * mod(floor(c.y), 2.0);
            vec2 f = vec2(fract(c.x), fract(c.y) - 0.5);
            float plate = length(vec2(f.x - 0.15, f.y * 1.1));
            float scale = mix(1.0, 0.55, smoothstep(0.52, 0.80, plate)) + 0.18 * smoothstep(0.55, 0.10, plate);
            float bands = mix(0.72, 1.0, smoothstep(0.0, 0.25, fract(k * 48.0)));
            float belly = smoothstep(-0.30, -0.42, side);
            vec3 toLight = normalize(vec3(turn(-t * 0.55) * vec2(-0.45, 0.65), 0.75));
            float lit = max(dot(n, toLight), 0.0);
            vec3 skin = gilded(lit * scale * 1.05 + 0.04);
            skin = mix(skin, mix(vec3(0.62, 0.30, 0.08), PALE_GOLD, lit * 0.6 + 0.45) * bands, belly);
            skin = mix(vec3(0.14, 0.04, 0.01), skin, smoothstep(1.0, 0.86, abs(side)));
            over(light, cover, skin, body);
        }
    }
    vec2 tip = vec2(cos(-LENGTH), sin(-LENGTH));                 // flaming tail
    vec2 away = vec2(tip.y, -tip.x);
    for (int i = -1; i <= 1; i++) {
        vec2 end = tip * (COIL + float(i) * 0.085) + away * (0.19 - 0.05 * abs(float(i))) + tip * 0.02 * sin(t * 4.0 + float(i));
        float tuft = stroke(p, tip * COIL - away * 0.06, end, 0.030, 0.0);
        over(light, cover, mix(vec3(0.95, 0.28, 0.04), PALE_GOLD, smoothstep(0.0, 0.024, tuft)), smoothstep(0.0, 0.010, tuft));
    }

    // head frame: snout to +x (the way it swims), brow to +y (outside)
    vec2 q = turn(-0.16) * vec2(p.y + 0.02, p.x - COIL) / 0.245;
    if (abs(q.x) < 2.4 && abs(q.y) < 1.6) {
        float jaw = 0.13 + 0.05 * sin(t * 2.1);
        for (int i = 0; i < 7; i++) {                            // mane, blown back
            float j = float(i);
            float sway = 0.10 * sin(t * 3.2 + j * 1.1);
            vec2 root = vec2(0.02 - 0.05 * j, 0.42 - 0.14 * j);
            vec2 mid = root + vec2(-0.42, 0.24 - 0.09 * j + sway * 0.4);
            vec2 end = mid + vec2(-0.44, 0.02 + 0.16 * (1.0 - j / 3.0) + sway);
            float lock_ = max(stroke(q, root, mid, 0.13, 0.095), stroke(q, mid, end, 0.095, 0.0));
            over(light, cover, vec3(0.30, 0.05, 0.01), smoothstep(-0.035, -0.005, lock_));
            over(light, cover, mix(vec3(0.95, 0.30, 0.04), PALE_GOLD, smoothstep(0.0, 0.10, lock_)), smoothstep(0.0, 0.03, lock_));
        }
        float skull = max(stroke(q, vec2(-0.16, 0.02), vec2(0.20, 0.10), 0.36, 0.28), stroke(q, vec2(0.16, 0.12), vec2(0.72, 0.06), 0.24, 0.15));
        float nose = max(stroke(q, vec2(0.74, 0.12), vec2(0.86, 0.16), 0.12, 0.085), stroke(q, vec2(0.82, 0.05), vec2(0.86, -0.04), 0.075, 0.04));
        skull = max(skull, nose);
        float under = max(stroke(q, vec2(-0.06, -0.18), vec2(0.42, -0.28 - jaw * 0.7), 0.16, 0.095),
                          stroke(q, vec2(0.42, -0.28 - jaw * 0.7), vec2(0.66, -0.22 - jaw), 0.095, 0.055));
        float throat = stroke(q, vec2(0.10, -0.08), vec2(0.55, -0.14 - jaw * 0.4), 0.16, 0.06);
        float beard = max(stroke(q, vec2(0.36, -0.36 - jaw * 0.6), vec2(0.10, -0.74), 0.080, 0.0), stroke(q, vec2(0.14, -0.30), vec2(-0.18, -0.62), 0.085, 0.0));
        float horn = max(stroke(q, vec2(0.00, 0.34), vec2(-0.30, 0.68), 0.085, 0.062), stroke(q, vec2(-0.30, 0.68), vec2(-0.84, 0.78), 0.062, 0.0));
        horn = max(horn, stroke(q, vec2(-0.26, 0.64), vec2(-0.40, 0.98), 0.045, 0.0));
        float ear = stroke(q, vec2(-0.14, 0.20), vec2(-0.52, 0.38), 0.10, 0.0);
        float aa = 0.03;
        over(light, cover, vec3(0.12, 0.03, 0.01), smoothstep(-0.05, -0.02, max(max(skull, under), max(max(horn, beard), ear))));
        over(light, cover, mix(vec3(0.60, 0.55, 0.50), vec3(1.0, 0.97, 0.88), smoothstep(0.0, 0.05, horn)), smoothstep(0.0, aa, horn));
        over(light, cover, mix(vec3(0.90, 0.30, 0.05), PALE_GOLD, smoothstep(0.0, 0.07, beard)), smoothstep(0.0, aa, beard));
        over(light, cover, mix(vec3(0.50, 0.03, 0.02), vec3(1.0, 0.45, 0.10), smoothstep(0.02, 0.14, throat)), smoothstep(0.0, aa, throat));
        over(light, cover, gilded(under * 7.0), smoothstep(0.0, aa, under));
        for (int i = 0; i < 4; i++) {                            // teeth
            float x = 0.38 + 0.13 * float(i);
            float fang = max(stroke(q, vec2(x, -0.05), vec2(x + 0.02, -0.17 - (i == 3 ? 0.07 : 0.0)), 0.035, 0.0),
                             stroke(q, vec2(x - 0.08, -0.22 - jaw * (0.6 + 0.12 * float(i))), vec2(x - 0.06, -0.10 - jaw * (0.6 + 0.12 * float(i))), 0.030, 0.0));
            over(light, cover, vec3(1.0, 0.98, 0.90), smoothstep(0.0, 0.015, fang));
        }
        over(light, cover, gilded(skull * 2.4 + q.y * 0.55 + 0.24), smoothstep(0.0, aa, skull));
        over(light, cover, gilded(ear * 9.0), smoothstep(0.0, aa, ear));
        float cheek = abs(length(q - vec2(-0.10, -0.02)) - 0.20);
        over(light, cover, DEEP_GOLD * 1.4, smoothstep(0.030, 0.008, cheek) * 0.6 * step(0.05, skull) * step(q.x, 0.05));
        float eye = length((q - vec2(0.24, 0.13)) * vec2(0.75, 1.15));
        over(light, cover, vec3(0.12, 0.03, 0.01), smoothstep(0.115, 0.095, eye));
        over(light, cover, vec3(0.70, 0.95, 1.0) * 1.15, smoothstep(0.085, 0.060, eye));
        over(light, cover, vec3(0.02, 0.06, 0.20), smoothstep(0.030, 0.015, abs(q.x - 0.25)) * smoothstep(0.075, 0.055, eye));
        float brow = stroke(q, vec2(0.02, 0.30), vec2(0.40, 0.20), 0.075, 0.030);
        over(light, cover, mix(vec3(0.85, 0.28, 0.04), PALE_GOLD, smoothstep(0.0, 0.06, brow)), smoothstep(0.0, aa, brow));
        over(light, cover, vec3(0.12, 0.03, 0.01), smoothstep(0.050, 0.030, length((q - vec2(0.84, 0.17)) * vec2(0.8, 1.2))));
        float bend = 0.10 * sin(t * 2.6);
        float whisker = max(stroke(q, vec2(0.80, 0.06), vec2(1.02, 0.42 + bend), 0.034, 0.026), stroke(q, vec2(1.02, 0.42 + bend), vec2(0.72, 0.86 + bend * 1.5), 0.026, 0.0));
        over(light, cover, PALE_GOLD, smoothstep(0.0, 0.02, whisker));
    }
    vec2 pearl = p - COIL * vec2(cos(0.62), sin(0.62)) * (1.0 + 0.03 * sin(t * 3.0));   // the pearl it chases
    float d = length(pearl);
    float glow = smoothstep(0.20, 0.0, d);
    light += vec3(0.55, 0.80, 1.0) * glow * glow * 0.9;
    cover = max(cover, glow * 0.4);
    over(light, cover, mix(vec3(0.62, 0.82, 1.0), vec3(1.0), smoothstep(0.05, 0.0, length(pearl - vec2(-0.012, 0.014)))), smoothstep(0.056, 0.046, d));
}

// Openwork of carved scrolls on a ball: each of the volutes curls round its own point, and all touch.
// v is on the unit ball. Returns (height of the carving, 0 in the holes; tone of the volute).
vec2 filigree(vec3 v) {
    const float COUNT = 26.0;
    float best = 9.0;
    float next = 9.0;
    vec3 heart = vec3(0.0, 1.0, 0.0);
    float id = 0.0;
    for (int i = 0; i < 26; i++) {
        float k = float(i);
        float y = 1.0 - 2.0 * (k + 0.5) / COUNT;
        float a = k * 2.39996;
        vec3 c = vec3(cos(a) * sqrt(1.0 - y * y), y, sin(a) * sqrt(1.0 - y * y));
        float dist = length(v - c);
        if (dist < best) {
            next = best;
            best = dist;
            heart = c;
            id = k;
        } else {
            next = min(next, dist);
        }
    }
    vec3 east = normalize(cross(vec3(0.31, 0.90, 0.29), heart));
    vec3 north = cross(heart, east);
    float a = atan(dot(v, north), dot(v, east)) * (mod(id, 2.0) < 0.5 ? 1.0 : -1.0) + id * 1.7;
    float rho = best / 0.40;
    float arm = fract(a / 6.28318 + 1.75 * pow(rho, 0.8));        // distance to the nearest turn of the spiral
    float line = 1.0 - abs(arm - 0.5) / mix(0.34, 0.21, clamp(rho, 0.0, 1.0));
    line *= smoothstep(1.12, 0.95, rho);
    float bud = 1.0 - rho / 0.17;
    float bridge = 1.0 - (next - best) / 0.085;                   // where two volutes meet
    return vec2(max(max(line, bud), bridge), hash(id + 3.0));
}

// Blue jade lit from the upper left; v is where it is on the ball, high the height of the carving.
vec3 sapphire(vec3 v, float high, float tone) {
    float lit = clamp(dot(v, normalize(vec3(-0.45, 0.62, 0.65))) * 0.6 + 0.5, 0.0, 1.0);
    float round = sqrt(clamp(high, 0.0, 1.0));
    vec3 stone = mix(vec3(0.01, 0.05, 0.28), mix(vec3(0.05, 0.30, 0.88), vec3(0.10, 0.45, 0.95), tone), round * (0.35 + 0.75 * lit));
    return stone + vec3(0.65, 0.88, 1.0) * pow(round, 4.0) * pow(lit, 3.0) * 0.75;
}

// A lotus petal from root towards angle a; returns (inside, how far along).
vec2 petal(vec2 p, vec2 root, float a, float len, float wide) {
    vec2 d = turn(a) * (p - root);
    float k = d.y / len;
    float w = wide * pow(max(sin(3.1416 * pow(clamp(k, 0.0, 1.0), 0.72)), 0.0), 0.8);
    return vec2(smoothstep(0.0, 0.022, w - abs(d.x)) * step(0.0, k) * step(k, 1.0), k + abs(d.x) / wide * 0.12);
}

// ---- fire with a shape

// Smooth noise: the texture is made for clouds, and would tear the tongues of a fire.
float soft(vec2 p) {
    vec2 i = floor(p);
    vec2 f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    vec4 h = fract(sin(vec4(0.0, 1.0, 57.0, 58.0) + dot(i, vec2(1.0, 57.0)) + floor(seed * 0.5) * 37.0) * 43758.5453);
    return mix(mix(h.x, h.y, f.x), mix(h.z, h.w, f.x), f.y);
}

// The tongues of a fire, 0 to 1: long, rising, twisted by their own draught.
float tongues(vec2 p, float t) {
    vec2 q = vec2(p.x * 4.0, p.y * 1.5 - t * 2.2);
    q.x += (soft(q * vec2(0.6, 0.9) + 4.0) - 0.5) * 2.0;
    float n = soft(q) * 0.56;
    q = vec2(q.x * 2.0 + (n - 0.28) * 1.8, q.y * 1.7 - t * 1.0);
    n += soft(q) * 0.29;
    q = vec2(q.x * 2.0 + 1.7, q.y * 1.5 - t * 1.4);
    return n + soft(q) * 0.15;
}

// A fire in the shape given by its depth (negative outside): sheets of tongues, the hotter the smaller, one before the other.
// rise: how much its edges are torn, from its foot (0) to its top (1). Returns the light and how much it hides.
vec4 burning(vec2 p, float depth, float rise, float t) {
    vec3 ember = tint.rgb * tint.rgb * 0.32;
    vec3 deep = tint.rgb * mix(vec3(0.72), tint.rgb, 0.65);
    vec3 bright = min(tint.rgb * 1.10 + vec3(0.22, 0.24, 0.06), vec3(1.0));
    vec3 heart = mix(bright, vec3(1.0, 0.97, 0.80), 0.75);
    vec4 fire = vec4(tint.rgb * 0.30 * pow(smoothstep(-0.55, 0.10, depth), 2.0), 0.0);
    for (int i = 0; i < 5; i++) {
        float k = float(i);
        float n = tongues(p * (1.0 + k * 0.10) + k * 5.3, t * (1.0 + k * 0.09));
        float field = depth - k * 0.062 + (n - 0.5) * mix(0.34, 0.95, rise) - 0.02 * k * rise;
        float sheet = smoothstep(0.0, 0.05 + 0.03 * k, field);
        vec3 c = i == 0 ? ember : i == 1 ? deep : i == 2 ? mix(deep, bright, 0.55) : i == 3 ? bright : heart;
        c *= 0.88 + 0.06 * k + 0.22 * smoothstep(0.14, 0.0, field) + 0.35 * (n - 0.5);     // brighter at its edge
        fire.rgb = mix(fire.rgb, c, sheet * (i == 0 ? 0.60 : 0.88));
        fire.a = max(fire.a, sheet * 0.45);
    }
    fire.rgb += tint.rgb * 0.16 * smoothstep(0.0, 0.25, depth);                              // its own glow
    return fire;
}

// Fades a fire before the sides of its square.
float within(vec2 p) {
    return smoothstep(-1.0, -0.80, p.y) * smoothstep(1.0, 0.85, abs(p.x)) * smoothstep(1.0, 0.80, p.y);
}

// Head of a beast, seen from the front: 0 a wolf, 1 a tiger, 2 horned. melt: how far its ears are gone.
float beast(vec2 p, int kind, float melt) {
    vec2 q = vec2(abs(p.x), p.y);
    float head = 0.235 - length((q - vec2(0.0, 0.05)) * vec2(0.92, 1.12));
    head = max(head, stroke(q, vec2(0.12, 0.02), vec2(0.36, -0.20), 0.15, 0.01));            // cheeks
    head = max(head, stroke(q, vec2(0.0, -0.05), vec2(0.0, -0.36), 0.17, 0.075));            // muzzle
    float ear;
    if (kind == 0) {
        ear = stroke(q, vec2(0.15, 0.16), vec2(0.30, 0.62), 0.16, 0.012);
    } else if (kind == 1) {
        ear = max(stroke(q, vec2(0.12, 0.10), vec2(0.235, 0.255), 0.17, 0.075), stroke(q, vec2(0.10, -0.06), vec2(0.40, -0.10), 0.17, 0.02));
        ear = max(ear, stroke(q, vec2(0.06, -0.20), vec2(0.17, -0.34), 0.13, 0.03));          // heavy jaw
    } else {
        ear = max(stroke(q, vec2(0.14, 0.22), vec2(0.46, 0.27), 0.105, 0.080), stroke(q, vec2(0.46, 0.27), vec2(0.52, 0.68), 0.080, 0.012));
    }
    return max(head, ear - melt);
}

// ---- the flames of the Earthly rank

// Fire on a petal: x across (-1 to 1), y along (0 to 1). Dark at its root, its edge white-hot, embers running in its veins.
vec3 petalFire(vec2 q, float t, float n) {
    float edge = smoothstep(0.55, 1.0, abs(q.x) + 0.35 * smoothstep(0.75, 1.0, q.y));
    float rib = pow(0.5 + 0.5 * cos(q.x * (9.0 - 4.0 * q.y)), 5.0) * smoothstep(0.02, 0.25, q.y) * smoothstep(0.95, 0.5, q.y);
    vec3 bright = mix(tint.rgb, vec3(1.0), 0.72);
    vec3 tone = mix(tint.rgb * tint.rgb * 0.22, tint.rgb * 0.85, smoothstep(0.0, 0.85, q.y + (n - 0.5) * 0.7));
    tone += tint.rgb * rib * 0.35 * (0.5 + n);
    tone = mix(tone, bright, edge * (0.55 + 0.45 * n) * smoothstep(0.05, 0.4, q.y));
    return tone + tint.rgb * smoothstep(0.50, 0.80, tongues(vec2(q.x * 0.9, q.y * 1.3), t * 0.6)) * 0.35;
}

// Water that burns: the net of light on it, 0 to 1.
float caustic(vec2 p, float t) {
    vec2 q = p + (vec2(soft(p * 1.3 + t * 0.35), soft(p * 1.3 + 9.0 - t * 0.30)) - 0.5) * 1.3;
    float a = abs(soft(q * 2.2 + vec2(0.0, -t * 0.7)) - 0.5);
    float b = abs(soft(q * 2.2 + vec2(5.0, t * 0.5)) - 0.5);
    return pow(1.0 - clamp(min(a, b) * 3.4, 0.0, 1.0), 4.0);
}

// The breaking wave of the sea flame: how deep p is in it. surge: -1 to 1, its breath.
float breaker(vec2 p, float surge) {
    vec2 a = vec2(-0.30, -0.62);
    float depth = -1.0;
    for (int i = 1; i <= 14; i++) {
        float k = float(i) / 14.0;
        float round_ = 3.9 * k * k * (1.0 + 0.08 * surge);                // it curls over more and more
        vec2 b = a + vec2(sin(round_ - 0.30), cos(round_ - 0.30)) * 0.128 * (1.0 - 0.35 * k);
        depth = max(depth, stroke(p, a, b, mix(0.36, 0.035, pow(k - 1.0 / 14.0, 0.75)), mix(0.36, 0.035, pow(k, 0.75))));
        a = b;
    }
    return depth;
}

// ---- the flames of the Heavenly and Divine ranks

// The shape of a tall fire: how deep p is in it.
float plume(vec2 p, float t) {
    float rise = smoothstep(-0.9, 0.6, p.y);
    vec2 w = vec2(p.x + (soft(vec2(p.y * 1.5 - t * 1.6, 3.0)) - 0.5) * 0.36 * rise, p.y);
    return max(0.38 - length((w - vec2(0.0, -0.44)) * vec2(1.0, 0.90)), stroke(w, vec2(0.0, -0.40), vec2(0.0, 0.72), 0.37, 0.03));
}

// The night: stars at three depths over drifting clouds of light.
vec3 nightSky(vec2 q, float t) {
    float n = grain(turn(t * 0.010) * q * 0.22).r;
    float m = grain(turn(-t * 0.008) * q * 0.31 + n * 0.10 + 0.37).g;
    vec3 sky = vec3(0.010, 0.006, 0.040) + tint.rgb * smoothstep(0.42, 0.85, n) * 0.50 + vec3(0.10, 0.16, 0.60) * smoothstep(0.50, 0.85, m) * 0.45;
    for (int i = 0; i < 3; i++) {
        float k = float(i);
        vec2 s = (q + vec2(t * 0.008 * (k + 1.0), k * 3.7)) * (5.0 + 3.5 * k);
        vec2 cell = floor(s);
        float h = hash(dot(cell, vec2(12.7, 47.3)) + k * 5.0);
        vec2 v = fract(s) - 0.5 - (vec2(hash(h * 91.0), hash(h * 57.0)) - 0.5) * 0.6;
        float big = step(0.45, h) * (0.35 + h) * (0.65 + 0.35 * sin(t * (1.5 + 3.0 * h) + h * 40.0));
        float dist = length(v);
        float cross_ = exp(-abs(v.x) * 60.0) * exp(-abs(v.y) * 11.0) + exp(-abs(v.y) * 60.0) * exp(-abs(v.x) * 11.0);
        sky += mix(vec3(0.80, 0.85, 1.0), mix(tint.rgb, vec3(1.0), 0.5), hash(h * 13.0)) * big * (exp(-dist * dist * 420.0) * 1.5 + cross_ * 0.35 * step(0.85, h));
    }
    return sky;
}

// Lightning along a crooked line from a to b.
float spark(vec2 p, vec2 a, vec2 b, float t, float k) {
    vec2 ab = b - a;
    float m = clamp(dot(p - a, ab) / dot(ab, ab), 0.0, 1.0);
    float beat = floor(t * 9.0 + k * 3.0);
    vec2 side = normalize(vec2(-ab.y, ab.x));
    float jag = (soft(vec2(m * 7.0 + beat * 5.0, k * 9.0)) - 0.5) * 0.30 + (soft(vec2(m * 19.0 + beat * 3.0, k * 5.0)) - 0.5) * 0.12;
    float d = length(p - a - ab * m - side * jag * sin(3.14 * m));
    return (exp(-d * 95.0) * 1.6 + exp(-d * 20.0) * 0.40) * step(0.35, hash(beat + k * 17.0));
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
    } else if (effect < 9.5) {                           // COSMOS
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
    } else if (effect < 10.5) {                          // NECTAR
        float inside = smoothstep(1.0, 0.975, r);
        float beat = pow(0.5 + 0.5 * sin(t * 2.4), 6.0) + 0.55 * pow(0.5 + 0.5 * sin(t * 2.4 - 0.9), 10.0);
        vec3 melt = mix(vec3(0.30, 0.02, 0.02), vec3(0.72, 0.13, 0.03), 1.0 - r * r);
        for (int i = 0; i < 3; i++) {                    // golden streams at three depths
            float k = float(i);
            float s = 1.0 - 0.24 * k;
            if (r < s) {
                vec3 v = shell(p, s, t * (0.16 + 0.07 * k) + k * 1.9) * (1.0 + 0.35 * k);
                float bend = cloud(v * 0.8 + vec3(0.0, -t * 0.05, k));
                float n = cloud(v * 1.15 + bend * 0.9 + vec3(t * 0.02, 0.0, k * 2.0));
                float stream = veins(n, 2.6);
                float fade = smoothstep(s, s * 0.72, r);
                melt += (vec3(1.0, 0.42, 0.06) * smoothstep(0.35, 0.85, bend) * 0.42 + vec3(1.0, 0.74, 0.22) * stream * 0.62
                       + vec3(1.0, 0.95, 0.70) * pow(stream, 5.0) * 0.55) * fade * (1.0 - 0.2 * k);
            }
        }
        melt += vec3(1.0, 0.70, 0.30) * exp(-r * r * (9.0 - 3.5 * beat)) * (0.55 + 0.65 * beat);
        melt += vec3(1.0, 0.55, 0.20) * smoothstep(0.05, 0.0, abs(r - fract(t * 0.382) * 1.1)) * (1.0 - r) * 0.35;
        light = (melt + sheen(p, r, mix(tint.rgb, vec3(1.0, 0.85, 0.5), 0.4))) * inside;
        cover = inside;
    } else if (effect < 11.5) {                          // WHIRLPOOL
        float inside = smoothstep(1.0, 0.975, r);
        vec2 e = p - vec2(0.0, 0.03);
        e.y *= 1.12;
        float a = length(e);
        vec2 q = turn(t * 0.9 + 2.3 / (a + 0.22)) * e;
        float n = grain(q * 0.33 + 0.13).r;
        float fine = grain(turn(0.8) * q * 0.62 + vec2(t * 0.02, 0.0)).b;
        float streams = smoothstep(0.38, 0.80, n * 0.75 + fine * 0.35);
        float threads = veins(n, 4.0);
        vec3 water = mix(vec3(0.0, 0.05, 0.14), vec3(0.01, 0.26, 0.40), smoothstep(1.0, 0.1, a));
        water += tint.rgb * streams * 0.72 + vec3(0.75, 1.0, 1.0) * threads * threads * 0.55;
        float ripple = pow(0.5 + 0.5 * sin(a * 30.0 + t * 3.2 + (n - 0.5) * 9.0), 10.0);
        water += vec3(1.0, 0.86, 0.50) * ripple * smoothstep(0.10, 0.30, a) * smoothstep(0.98, 0.70, a) * 0.60;
        water *= mix(0.45, 1.0, smoothstep(0.16, 0.34, a));       // the funnel
        float pearl = smoothstep(0.155, 0.135, a);
        vec3 nacre = mix(vec3(0.55, 0.90, 0.95), vec3(1.0, 0.97, 0.86), smoothstep(0.10, -0.10, dot(e, vec2(0.6, -0.8))));
        water = mix(water, nacre, pearl) + vec3(0.65, 1.0, 1.0) * exp(-a * a * 26.0) * (0.55 + 0.15 * sin(t * 2.0));
        light = (water + sheen(p, r, tint.rgb)) * inside;
        cover = inside;
    } else if (effect < 12.5) {                          // LOTUS
        float inside = smoothstep(1.0, 0.975, r);
        vec3 v = shell(p, 1.0, t * 0.10);
        float haze = cloud(v * 0.9 + vec3(0.0, -t * 0.03, 0.0));
        vec3 pool = mix(vec3(0.02, 0.20, 0.20), vec3(0.16, 0.52, 0.44), smoothstep(-0.9, 0.7, p.y + haze * 0.5));
        pool += vec3(0.55, 0.95, 0.80) * smoothstep(0.5, 0.95, haze) * 0.30;
        float shafts = smoothstep(0.50, 0.85, grain(vec2(p.x * 0.35 + p.y * 0.10 + t * 0.012, 0.2)).r) * smoothstep(-0.5, 0.9, p.y);
        pool += vec3(0.80, 1.0, 0.85) * shafts * 0.28;
        vec2 w = vec2(p.x, (p.y + 0.40) * 3.4);                   // rings on the water
        float rings = pow(0.5 + 0.5 * sin(length(w) * 22.0 - t * 2.6), 8.0) * smoothstep(1.0, 0.25, length(w)) * smoothstep(-0.18, -0.34, p.y);
        pool += vec3(0.85, 1.0, 0.92) * rings * 0.55;
        pool += vec3(1.0, 0.93, 0.70) * exp(-dot(p - vec2(0.0, -0.05), p - vec2(0.0, -0.05)) * 5.0) * 0.55;
        vec2 root = vec2(0.0, -0.40);
        float open = 1.0 + 0.07 * sin(t * 1.1);
        for (int i = 0; i < 13; i++) {                            // back petals first
            float k = float(i);
            float row = i < 5 ? 0.0 : i < 9 ? 1.0 : 2.0;
            float at = i < 5 ? (k - 2.0) * 0.50 : i < 9 ? (k - 6.5) * 0.62 : (k - 10.5) * 0.78;
            float len = row < 0.5 ? 0.82 : row < 1.5 ? 0.68 : 0.46;
            vec2 leaf = petal(p, root, at * open, len * (1.0 - 0.10 * abs(at)), 0.145 + 0.018 * row);
            vec3 tone = mix(vec3(0.97, 0.98, 0.90), vec3(1.0, 0.70, 0.80), smoothstep(0.45, 1.05, leaf.y));
            tone = mix(vec3(0.60, 0.86, 0.66), tone, smoothstep(0.0, 0.35, leaf.y)) * (0.66 + 0.17 * row);
            pool = mix(pool, tone, leaf.x * 0.96);
        }
        pool += vec3(1.0, 0.84, 0.35) * exp(-dot(p + vec2(0.0, 0.22), p + vec2(0.0, 0.22)) * 42.0) * 0.8;
        light = (pool + sheen(p, r, mix(tint.rgb, vec3(1.0), 0.2))) * inside;
        cover = inside;
    } else if (effect < 13.5) {                          // VENOM
        float inside = smoothstep(1.0, 0.975, r);
        vec3 v = shell(p, 1.0, t * 0.14);
        float bend = cloud(v * 0.9 + vec3(0.0, -t * 0.10, 0.0));
        float n = cloud(v * 1.3 + bend + vec3(0.0, -t * 0.06, 1.7));
        vec3 brew = mix(vec3(0.005, 0.035, 0.012), vec3(0.03, 0.20, 0.05), bend);
        brew += tint.rgb * smoothstep(0.55, 0.95, n) * 0.50 + vec3(0.75, 1.0, 0.20) * veins(n, 3.0) * 0.40;
        brew += vec3(0.25, 0.02, 0.30) * smoothstep(0.60, 0.20, n) * 0.35;                  // purple dregs
        for (int j = 0; j < 3; j++) {
            float k = float(j);
            vec4 b = serpent(p, t * (0.75 - 0.12 * k) * (j == 1 ? -1.0 : 1.0) + k * 2.2, 0.70 - 0.13 * k, 0.90, 0.5 + 1.2 * k,
                             (j == 1 ? -1.0 : 1.0) * 2.5, 0.105, 1.0);
            if (b.x > 0.0) {
                float back = mix(0.55, 1.0, smoothstep(0.1, 0.5, fract(b.y * 24.0 + abs(b.w) * 0.8)));
                vec3 skin = mix(vec3(0.02, 0.12, 0.02), vec3(0.66, 1.0, 0.20), smoothstep(0.0, 0.9, b.x) * back);
                brew = mix(brew, skin, smoothstep(0.0, 0.22, b.x) * 0.95);
            }
            float way = j == 1 ? -1.0 : 1.0;                      // its head
            float at = t * (0.75 - 0.12 * k) * way + k * 2.2;
            vec3 h = path(at, 0.70 - 0.13 * k, 0.90, 0.5 + 1.2 * k);
            if (h.z > 0.0) {
                vec2 f = normalize(path(at + 0.08 * way, 0.70 - 0.13 * k, 0.90, 0.5 + 1.2 * k).xy - h.xy + 1e-4);
                vec2 q = vec2(dot(p - h.xy, f), dot(p - h.xy, vec2(-f.y, f.x))) / 0.11;
                float face = max(stroke(q, vec2(-0.3, 0.0), vec2(0.25, 0.0), 0.85, 0.95), stroke(q, vec2(0.25, 0.0), vec2(1.15, 0.0), 0.85, 0.42));
                float tongue = max(stroke(q, vec2(1.4, 0.0), vec2(2.1, 0.0), 0.09, 0.08), stroke(q, vec2(2.1, 0.0), vec2(2.6, 0.35 * sign(q.y)), 0.08, 0.02));
                brew = mix(brew, vec3(1.0, 0.15, 0.25), smoothstep(0.0, 0.05, tongue) * step(0.0, sin(t * 5.0 + k)));
                brew = mix(brew, mix(vec3(0.03, 0.16, 0.03), vec3(0.72, 1.0, 0.25), smoothstep(0.0, 0.7, face)), smoothstep(0.0, 0.12, face));
                brew = mix(brew, vec3(1.0, 0.75, 0.10), smoothstep(0.26, 0.16, length(q - vec2(0.45, 0.48 * sign(q.y)))));
                brew = mix(brew, vec3(0.05, 0.0, 0.0), smoothstep(0.12, 0.05, length(q - vec2(0.50, 0.48 * sign(q.y)))));
            }
        }
        for (int i = 0; i < 9; i++) {                             // bubbles
            float k = float(i);
            float life = fract(t * (0.16 + 0.12 * hash(k)) + hash(k + 20.0));
            vec2 at = vec2((hash(k + 5.0) - 0.5) * 1.2 + 0.05 * sin(t * 2.0 + k), life * 1.9 - 0.95);
            float size = 0.035 + 0.075 * hash(k + 9.0) * life;
            float dist = length(p - at);
            brew += vec3(0.80, 1.0, 0.45) * (smoothstep(0.022, 0.0, abs(dist - size)) * 0.65
                  + smoothstep(size * 0.45, 0.0, length(p - at - size * vec2(-0.35, 0.4))) * 0.6) * smoothstep(1.0, 0.8, life);
        }
        light = (brew + sheen(p, r, tint.rgb)) * inside;
        cover = inside;
    } else if (effect < 14.5) {                          // FILIGREE
        float inside = smoothstep(1.0, 0.985, r);
        float spin = t * 0.28;
        float haze = exp(-r * r * 2.2) * inside;
        light = vec3(0.10, 0.45, 1.0) * haze * 0.55;
        cover = haze * 0.55;
        vec3 far = vec3(p, -sqrt(max(1.0 - r * r, 0.0)));         // the far side, seen through the holes
        vec3 near = vec3(p, -far.z);
        vec3 a = far, b = near;
        a.xz = turn(spin) * a.xz;
        b.xz = turn(spin) * b.xz;
        vec2 behind = filigree(a);
        float solid = smoothstep(0.0, 0.16, behind.x) * inside;
        over(light, cover, sapphire(-far, behind.x, behind.y) * vec3(0.35, 0.42, 0.55), solid);
        float beat = 0.5 + 0.5 * sin(t * 1.8);                    // the heart of Qi
        float heart = 0.60 + 0.02 * beat;
        float hr = r / heart;
        if (hr < 1.0) {
            vec2 h = p / heart;
            vec3 v = shell(h, 1.0, -t * 0.35);
            float bend = cloud(v * 0.9 + vec3(0.0, -t * 0.12, 0.0));
            float n = cloud(v * 1.3 + bend * 0.9 + vec3(0.0, -t * 0.08, 2.0));
            vec3 qi = mix(vec3(0.03, 0.28, 0.75), vec3(0.25, 0.80, 1.0), smoothstep(0.2, 0.9, bend));
            qi += vec3(0.75, 0.97, 1.0) * veins(n, 2.6) * 0.65 + vec3(0.85, 0.98, 1.0) * exp(-hr * hr * 4.0) * (0.55 + 0.35 * beat);
            qi += vec3(0.35, 0.80, 1.0) * pow(hr, 4.0) * 0.5;
            over(light, cover, qi, smoothstep(1.0, 0.94, hr));
        }
        float shade = filigree(normalize(b + vec3(0.05, -0.07, 0.0))).x;    // its shadow on the heart
        light *= 1.0 - 0.45 * smoothstep(0.0, 0.3, shade) * inside;
        light += vec3(0.25, 0.70, 1.0) * smoothstep(heart + 0.30, heart, r) * smoothstep(heart - 0.1, heart, r) * 0.45;
        vec2 front = filigree(b);
        solid = smoothstep(0.0, 0.14, front.x) * inside;
        vec3 jade = sapphire(near, front.x, front.y);
        jade += vec3(0.20, 0.65, 1.0) * smoothstep(0.35, 0.0, front.x) * smoothstep(1.0, 0.3, r) * (0.35 + 0.25 * beat);   // edges lit from within
        jade += tint.rgb * pow(r, 6.0) * 0.45;
        over(light, cover, jade, solid);
        float key = smoothstep(0.26, 0.0, length((p - vec2(-0.42, 0.58)) * turn(-0.65) * vec2(1.0, 2.6)));
        light += vec3(key * 0.55) * (0.25 + 0.75 * solid);
    } else if (effect < 15.5) {                          // DRAGON
        vec2 b = p / 0.60;
        float br = length(b);
        float inside = smoothstep(1.0, 0.97, br);
        if (inside > 0.0) {
            vec3 v = shell(b, 1.0, t * 0.12);
            float bend = cloud(v * 0.8 + vec3(t * 0.03, 0.0, 0.0));
            float n = cloud(v * 1.2 + bend * 0.8);
            vec3 storm = mix(vec3(0.012, 0.016, 0.08), vec3(0.17, 0.22, 0.52), smoothstep(0.25, 0.85, bend * 0.6 + n * 0.4));
            for (int i = 0; i < 3; i++) {                         // lightning, each bolt with its own rhythm
                float k = float(i);
                float pace = t * (1.3 + 0.5 * k) + k * 0.37;
                float beat = floor(pace);
                float flash = step(0.30, hash(beat + k * 7.0)) * pow(1.0 - fract(pace), 1.6);
                vec2 q = turn(hash(beat + k * 31.0) * 6.28) * b;
                float slope = (bolt(q.x + 0.02, beat) - bolt(q.x - 0.02, beat)) / 0.04;
                float off = abs(q.y - bolt(q.x, beat)) / sqrt(1.0 + slope * slope);
                storm += (vec3(0.90, 0.97, 1.0) * smoothstep(0.045, 0.005, off) * 1.3 + vec3(0.30, 0.50, 1.0) * smoothstep(0.34, 0.0, off) * 0.6) * flash;
            }
            storm += GOLD * exp(-br * br * 6.0) * (0.42 + 0.12 * sin(t * 1.9));
            over(light, cover, storm + sheen(b, br, GOLD), inside);
        }
        dragon(p, t, light, cover);
    } else if (effect < 16.5) {                            // RIBBON, across x, along y
        float a = abs(p.x);
        float n = grain(vec2(p.x * 0.10, p.y * 0.55 - t * 0.35)).r * 0.7 + grain(vec2(p.x * 0.22, p.y * 1.4 - t * 0.8)).b * 0.3;
        float body = pow(clamp(1.0 - a, 0.0, 1.0), 1.6);
        float thread = veins(n, 3.0) * body;
        float core = pow(clamp(1.0 - a * 1.9, 0.0, 1.0), 3.0);
        light = tint.rgb * (body * (0.25 + 0.55 * n) + thread * 0.55) + hot * (core * 0.75 + thread * thread * 0.35);
        cover = clamp(body * 0.35 + core * 0.3, 0.0, 0.7);
    } else if (effect < 17.5) {                          // BEAM, across x, up y
        float a = abs(p.x);
        float flow = grain(vec2(p.x * 0.35, p.y * 0.30 - t * 0.22)).r;
        float body = pow(clamp(1.0 - a, 0.0, 1.0), 2.0) * (0.45 + 0.75 * flow);
        float core = pow(clamp(1.0 - a * 2.6, 0.0, 1.0), 2.0);
        float foot = smoothstep(-1.0, -0.94, p.y) * smoothstep(1.0, 0.2, p.y);
        light = (tint.rgb * body + hot * core * 0.9) * foot;
        cover = (body * 0.3 + core * 0.35) * foot;
    } else if (effect < 18.5) {                          // WAVE, a ring on the rim of the square
        float n = grain(d * 0.45 + r * 0.2 - t * 0.02).r;
        float front = smoothstep(0.80, 0.93, r) * smoothstep(1.0, 0.955, r);
        float trail = smoothstep(0.30, 0.92, r) * smoothstep(0.97, 0.90, r) * smoothstep(0.35, 0.75, n);
        light = mix(tint.rgb, hot, front * 0.7) * front * 1.05 + tint.rgb * trail * 0.55;
        cover = clamp(front * 0.45 + trail * 0.25, 0.0, 0.8);
    } else if (effect < 19.5) {                          // CLOUD, one layer of a whirling storm; tint = light from within
        vec2 q = turn(t * 0.10 + 0.95 / (r + 0.35)) * p;
        float n = grain(q * 0.42).r * 0.62 + grain(q * 1.05 + 0.3).g * 0.38;
        float n2 = grain(q * 0.42 + vec2(0.012, 0.02)).r * 0.62 + grain(q * 1.05 + 0.33).g * 0.38;
        float arms = 0.5 + 0.5 * cos(3.0 * atan(q.y, q.x) + r * 7.0);
        float thick = smoothstep(0.34, 0.66, n + arms * 0.18 - 0.05) * smoothstep(1.0, 0.55, r) * smoothstep(0.05, 0.20, r);
        float relief = clamp((n - n2) * 3.2 + (n - 0.5) * 0.9 + 0.42, 0.0, 1.0);
        vec3 body = mix(vec3(0.030, 0.026, 0.060), vec3(0.24, 0.22, 0.36), relief * relief);
        light = (body + tint.rgb * (0.25 + relief) * smoothstep(0.35, 0.80, grain(p * 0.30 + t * 0.02).r)) * thick;
        cover = thick * 0.92;
    } else if (effect < 20.5) {                          // CUSHION, a small cloud whose billows swell, drift off and melt away
        vec2 w = p + (grain(p * 0.22 + vec2(t * 0.045, -t * 0.03)).rg - 0.5) * 0.30;
        float fray = grain(p * 0.55 + vec2(-t * 0.05, -t * 0.07)).g * 0.6 + grain(p * 1.1 + vec2(t * 0.06, -t * 0.09)).b * 0.4;
        float open = 1.0;                                         // what is still seen through
        float total = 1e-4;
        vec3 body = vec3(0.0);
        for (int i = 0; i < 14; i++) {
            float k = float(i);
            vec2 c;
            float big;
            float there;
            if (i < 4) {                                          // the heart, that only breathes
                float x = (k - 1.5) / 1.5;
                c = vec2(x * 0.34 + 0.04 * sin(t * 1.1 + k * 2.0), -0.22 + 0.04 * sin(t * 1.5 + k * 1.7));
                big = 0.27 - 0.05 * abs(x) + 0.025 * sin(t * 1.3 + k * 2.6);
                there = 0.80;
            } else {                                              // billows, born in it and carried outwards
                float pace = t * (0.26 + 0.12 * hash(k)) + hash(k + 7.0);
                float life = fract(pace);
                float born = k + 17.0 * mod(floor(pace), 13.0);
                float side = mod(k, 2.0) * 2.0 - 1.0;
                float far = side * (0.08 + 0.22 * hash(born + 1.0) + (0.30 + 0.25 * hash(born + 2.0)) * life);
                c = vec2(far, -0.24 + 0.16 * hash(born + 3.0) + (hash(born + 4.0) - 0.35) * 0.28 * life);
                big = (0.12 + 0.12 * hash(born + 5.0)) * (0.55 + 0.75 * sqrt(life));
                there = 0.85 * smoothstep(0.0, 0.22, life) * smoothstep(1.0, 0.35, life);
            }
            vec2 q = (w - c) / big;
            float s = length(q);
            float a = there * smoothstep(1.0, 0.50, s + (fray - 0.45) * 0.75);
            if (a > 0.0) {
                float z = sqrt(max(1.0 - s * s, 0.0));
                float lit = clamp(0.55 + 0.55 * dot(vec3(q, z), vec3(-0.30, 0.80, 0.25)), 0.0, 1.0);
                float side = hash(k + 3.0) < 0.5 ? -1.0 : 1.0;
                float curl = smoothstep(0.55, 1.0, cos(side * atan(q.y, q.x) + s * 7.0 + k - t * 1.6)) * smoothstep(0.15, 0.4, s) * smoothstep(1.0, 0.6, s);
                vec3 tone = mix(tint.rgb * 0.68, mix(tint.rgb, vec3(1.0), 0.80), lit);
                tone = mix(tone, tint.rgb * 0.85, curl * 0.30);
                float weight = a * (0.15 + z * big * 5.0 + 0.4 * hash(k + 5.0));
                body += tone * weight;
                total += weight;
                open *= 1.0 - a;
            }
        }
        cover = (1.0 - open) * 0.88 * smoothstep(1.0, 0.80, r) * smoothstep(-0.62, -0.30, w.y + (fray - 0.5) * 0.25);
        vec2 h = p * vec2(1.0, 1.7) + vec2(0.0, 0.35);
        float halo = exp(-dot(h, h) * 3.2) * smoothstep(1.0, 0.7, r) * (0.85 + 0.15 * sin(t * 1.7));
        light = body / total * cover + tint.rgb * halo * 0.22;
    } else if (effect < 21.5) {                          // BOLT, lightning across x
        float a = abs(p.x);
        float core = smoothstep(0.24, 0.06, a);
        float halo = pow(clamp(1.0 - a, 0.0, 1.0), 2.5);
        light = vec3(1.0) * core * 1.2 + tint.rgb * halo * 0.85;
        cover = core * 0.8 + halo * 0.2;
    } else if (effect < 22.5) {                          // EMBERS
        for (int i = 0; i < 12; i++) {
            float k = float(i);
            float life = fract(t * (0.22 + 0.16 * hash(k)) + hash(k + 20.0));
            float throwUp = (0.45 + 1.05 * hash(k + 7.0)) * 4.0 * life * (1.0 - life);
            vec2 at = vec2((hash(k + 5.0) - 0.5) * (0.5 + 1.1 * life), -0.85 + throwUp);
            vec2 q = turn(t * (hash(k + 3.0) - 0.5) * 4.0 + k) * (p - at);
            float size = 0.050 + 0.060 * hash(k + 9.0);
            vec2 e = q / size;                           // a lump of molten rock, with blunt corners
            float bumpy = length(e * vec2(1.0, 0.85 + 0.3 * hash(k + 13.0))) + 0.13 * sin(atan(e.y, e.x) * 3.0 + k) + 0.08 * sin(atan(e.y, e.x) * 5.0 + k * 2.3);
            float coal = smoothstep(1.0, 0.86, bumpy);
            float heat = smoothstep(1.0, 0.2, life) * (0.75 + 0.25 * sin(t * 5.0 + k));
            float split = 1.0 - smoothstep(0.0, 0.16, abs(soft(e * 1.7 + k * 5.0) - 0.5));  // fire in the splits of its crust
            float crust = (1.0 - split) * smoothstep(-0.2, 0.9, 1.1 - bumpy + 0.3 * e.y);
            vec3 tone = mix(tint.rgb * 0.22, mix(tint.rgb, hot, heat * 0.6), clamp(heat * 1.15 - crust * 0.85, 0.0, 1.0));
            light = mix(light, tone, coal);
            cover = max(cover, coal * 0.95);
            light += tint.rgb * exp(-dot(q, q) / (size * size * 5.0)) * heat * 0.30 * (1.0 - coal);
        }
    } else if (effect < 23.5) {                          // BEAST, a fire that takes the shape of the dark head in its heart
        float now = fract(t / 4.5);
        float which = hash(floor(t / 4.5) + 2.0);
        int kind = which < 0.34 ? 0 : which < 0.67 ? 1 : 2;
        float melt = (1.0 - smoothstep(0.0, 0.14, now) * smoothstep(1.0, 0.86, now)) * 0.16;
        float rise = smoothstep(-0.9, 0.7, p.y);
        float sway = (soft(vec2(p.y * 1.5 - t * 1.6, 3.0)) - 0.5) * 0.20 * rise;
        vec2 at = vec2(p.x + sway, p.y + 0.12);
        float depth = -1.0;
        for (int i = 0; i < 6; i++) {                    // the fire leaves the head upwards
            float k = float(i);
            depth = max(depth, beast(at + vec2(sway * k * 0.25, -k * 0.075), kind, melt) + 0.13 - k * 0.034);
        }
        depth = max(depth, stroke(at, vec2(0.0, -0.20), vec2(0.0, -0.58), 0.36, 0.25));
        vec4 fire = burning(p, depth, rise, t);
        float n = tongues(p + 7.0, t);
        float head = beast(at + (n - 0.5) * vec2(0.05, 0.10), kind, melt) + (n - 0.5) * 0.07;     // eaten by the tongues before it
        float dark = smoothstep(-0.010, 0.045, head);
        vec2 e = turn(0.52) * (vec2(abs(at.x), at.y) - vec2(0.130, 0.035));
        float eye = 1.0 - length(e / vec2(0.095, 0.026 + 0.010 * smoothstep(0.06, -0.06, e.x)));
        fire.rgb = mix(fire.rgb, tint.rgb * tint.rgb * (0.06 + 0.22 * smoothstep(0.45, 0.85, n)), dark * 0.90);
        fire.rgb += (vec3(1.0, 0.86, 0.55) * smoothstep(0.0, 0.45, eye) + tint.rgb * 0.45 * smoothstep(-1.6, 0.0, eye)) * dark;
        fire.a = mix(fire.a, 0.92, dark);
        light = fire.rgb * within(p);
        cover = fire.a * within(p);
    } else if (effect < 24.5) {                          // BUTTERFLY
        float beat = 0.30 + 0.70 * abs(cos(t * 4.2));
        vec2 q = vec2(abs(p.x) / beat, p.y - 0.04 * sin(t * 8.4));
        vec2 up = petal(q, vec2(0.02, 0.02), -0.92, 0.98, 0.32);
        vec2 low = petal(q, vec2(0.02, -0.02), -2.25, 0.70, 0.24);
        float wing = max(up.x, low.x);
        float along = up.x > 0.0 ? up.y : low.y;
        vec2 fromRoot = q - vec2(0.02, 0.0);
        float rib = pow(0.5 + 0.5 * cos(atan(fromRoot.y, fromRoot.x) * 26.0), 6.0);
        float spot = smoothstep(0.09, 0.05, abs(length(q - vec2(0.52, 0.42)) - 0.05)) + smoothstep(0.07, 0.04, length(q - vec2(0.38, -0.30)));
        vec3 tone = mix(vec3(0.36, 0.08, 0.62), tint.rgb, smoothstep(0.15, 0.85, along + (grain(q * 0.4 - t * 0.03).r - 0.5) * 0.5));
        tone = mix(tone, vec3(0.05, 0.02, 0.08), rib * 0.45 + smoothstep(0.86, 1.02, along) * 0.35);
        tone += mix(tint.rgb, vec3(1.0), 0.4) * spot * 0.7;
        light = tone * wing;
        cover = wing * 0.85;
        float trunk = max(stroke(vec2(abs(p.x), q.y), vec2(0.0, -0.26), vec2(0.0, 0.16), 0.030, 0.045),
                          stroke(vec2(abs(p.x), q.y), vec2(0.01, 0.16), vec2(0.14, 0.42), 0.012, 0.010));
        float trunkIn = smoothstep(0.0, 0.012, trunk);
        light = mix(light, mix(tint.rgb, vec3(1.0), 0.55), trunkIn);
        cover = max(cover, trunkIn);
        for (int i = 0; i < 7; i++) {                    // dust falling from the wings
            float k = float(i);
            float life = fract(t * (0.30 + 0.2 * hash(k)) + hash(k + 11.0));
            vec2 at = vec2((hash(k + 5.0) - 0.5) * 1.5 + 0.06 * sin(t * 2.0 + k), 0.1 - life);
            light += mix(tint.rgb, vec3(0.62, 0.25, 0.95), hash(k + 2.0)) * smoothstep(0.035, 0.0, length(p - at)) * (1.0 - life) * 0.9;
        }
    } else if (effect < 25.5) {                          // FIRE
        float rise = smoothstep(-0.9, 0.6, p.y);
        float sway = (soft(vec2(p.y * 1.5 - t * 1.6, 3.0)) - 0.5) * 0.36 * rise;
        vec2 w = vec2(p.x + sway, p.y);
        float depth = max(0.36 - length((w - vec2(0.0, -0.46)) * vec2(1.0, 0.90)), stroke(w, vec2(0.0, -0.40), vec2(0.0, 0.70), 0.36, 0.03));
        vec4 fire = burning(p, depth, rise, t);
        light = fire.rgb * within(p);
        cover = fire.a * within(p);
    } else if (effect < 26.5) {                          // BLAZE, a fire that parts round its heart
        bool second = mod(seed, 2.0) > 0.5;
        float heart = 0.34;
        vec2 u = vec2(p.x * (1.0 - 0.55 * exp(-dot(p, p) * 3.5)), p.y);                      // the tongues go round it
        float rise = smoothstep(-0.9, 0.7, p.y);
        float sway = (soft(vec2(p.y * 1.5 - t * 1.6, 3.0)) - 0.5) * 0.30 * rise;
        vec2 w = vec2(p.x + sway, p.y);
        float depth = 0.52 - length((w - vec2(0.0, -0.20)) * vec2(1.0, 0.95));
        depth = max(depth, stroke(w, vec2(0.0, -0.10), vec2(0.0, 0.80), 0.50, 0.04));
        float n = tongues(u + 7.0, t);
        float hole = heart * 1.10 - length(p * vec2(1.0, 1.05)) + (n - 0.5) * 0.46;
        depth -= smoothstep(-0.06, 0.24, hole) * 0.17;   // it cools towards the heart
        vec4 fire = burning(u, depth, rise, t) * mix(1.0, 0.35, smoothstep(0.02, 0.22, hole));
        if (second) {                                    // some of the tongues only
            fire *= smoothstep(0.44, 0.72, soft(vec2(u.x * 3.4 + 9.0, p.y * 1.0 - t * 1.8)) * 0.70 + n * 0.30);
        }
        light = fire.rgb * within(p);
        cover = fire.a * within(p);
    } else if (effect < 27.5) {                          // HIDE, in the pixels of the model
        vec2 q = floor((p * 0.5 + 0.5) * 64.0) / 64.0;
        float n = grain(q * 0.55 + vec2(t * 0.010, -t * 0.035)).r;
        float glow = smoothstep(0.42, 0.75, n);          // the fire breathes under the hide
        float vein = smoothstep(0.80, 0.97, 1.0 - abs(n - 0.52) * 4.0);
        light = tint.rgb * tint.rgb * mix(0.07, 0.24, glow) + mix(tint.rgb * tint.rgb, tint.rgb + vec3(0.0, 0.25, 0.0), glow) * vein * 0.65;
        cover = 1.0;
    } else if (effect < 28.5) {                          // EYES
        light = tint.rgb;
        cover = 1.0;
    } else if (effect < 29.5) {                          // BLOSSOM, a lotus of fire with eight petals
        vec2 root = vec2(0.0, -0.52);
        float breath = 1.0 + 0.06 * sin(t * 1.3);
        for (int i = 0; i < 8; i++) {                    // the ones behind first
            float k = float(i);
            float at = i < 3 ? (k - 1.0) * 0.52 : i < 5 ? (k - 3.5) * 2.30 : (k - 6.0) * 0.66;
            float row = i < 3 ? 0.0 : i < 5 ? 1.0 : 2.0;
            float a = at * breath;
            float len = (row < 0.5 ? 1.22 : row < 1.5 ? 1.0 : 0.86) * (1.0 - 0.07 * abs(at));
            float wide = row < 1.5 ? 0.25 : 0.27;
            vec2 q = turn(a) * (p - root);
            q.x += (soft(vec2(q.y * 3.0 - t * 1.5, k * 7.0)) - 0.5) * 0.09 * smoothstep(0.3, 1.0, q.y);
            float along = q.y / len;
            float w = wide * pow(max(sin(3.1416 * pow(clamp(along, 0.0, 1.0), 0.80)), 0.0), 0.75);
            float n = soft(vec2(q.x * 5.0 + k * 3.0, q.y * 3.0 - t * 1.9));
            float in_ = smoothstep(0.0, 0.02, w - abs(q.x) - 0.05 * n * smoothstep(0.5, 1.0, along)) * step(0.0, along) * step(along, 1.0);
            vec3 tone = petalFire(vec2(q.x / max(w, 1e-3), along), t + k, n) * (0.62 + 0.19 * row);
            light = mix(light, tone, in_ * 0.92);
            cover = max(cover, in_ * 0.80);
        }
        vec2 heart = p - vec2(0.0, -0.36);
        light += mix(tint.rgb, vec3(1.0, 0.98, 0.80), 0.7) * exp(-dot(heart, heart) * 26.0) * (0.75 + 0.15 * sin(t * 2.6));
        light *= within(p);
        cover *= within(p);
    } else if (effect < 30.5) {                          // SURGE, a fire as heavy as water, that rises and breaks
        float surge = sin(t * 1.5);
        vec2 q = p + vec2(0.03 * surge, 0.05 * surge);
        q += (vec2(soft(p * 2.4 + vec2(0.0, -t * 1.3)), soft(p * 2.4 + vec2(7.0, -t * 1.1))) - 0.5) * 0.13;
        float wave = breaker(q, surge);
        float back = 0.42 - length((q - vec2(-0.05, -0.55)) * vec2(0.62, 1.1));                 // the swell it comes from
        float depth = max(wave, back);
        float n = tongues(p * vec2(0.8, 0.7), t * 0.7);
        float torn = depth + (n - 0.5) * 0.24 * smoothstep(-0.3, 0.6, p.y);
        float in_ = smoothstep(0.0, 0.025, torn);
        vec3 deep = tint.rgb * tint.rgb * 0.30;
        vec3 foam = mix(tint.rgb, vec3(1.0), 0.80);
        light = mix(deep, tint.rgb * 0.95, smoothstep(0.30, 0.0, torn) * 0.75 + 0.35 * smoothstep(-0.7, 0.5, p.y));
        light += mix(tint.rgb, vec3(0.75, 1.0, 1.0), 0.5) * caustic(p * vec2(1.7, 1.2) + vec2(0.0, -t * 0.5), t) * 0.60;
        light = mix(light, foam, smoothstep(0.075, 0.015, torn) * (0.55 + 0.45 * soft(p * 9.0 - vec2(0.0, t * 3.0))));
        light *= in_;
        light += tint.rgb * 0.55 * pow(smoothstep(-0.38, 0.03, depth), 2.4) * (1.0 - in_);
        cover = in_ * 0.82;
        for (int i = 0; i < 9; i++) {                    // drops thrown by the crest
            float k = float(i);
            float life = fract(t * (0.45 + 0.25 * hash(k)) + hash(k + 11.0));
            vec2 at = vec2(0.10 + (hash(k + 5.0) - 0.35) * 1.1 * life, 0.30 + 1.3 * life * (0.75 + 0.4 * hash(k + 2.0) - 1.35 * life));
            float drop = smoothstep(0.034, 0.012, length(p - at)) * (1.0 - life);
            light = mix(light, foam, drop);
            cover = max(cover, drop * 0.7);
        }
        light *= within(p);
        cover *= within(p);
    } else if (effect < 31.5) {                          // SERPENT, a fire hardly seen, and what coils in it
        float rise = smoothstep(-0.9, 0.7, p.y);
        float depth = max(0.44 - length((p - vec2(0.0, -0.40)) * vec2(1.0, 0.9)), stroke(p, vec2(0.0, -0.35), vec2(0.0, 0.75), 0.42, 0.03));
        float n = tongues(p, t * 0.8);
        float field = depth + (n - 0.5) * mix(0.30, 0.85, rise);
        float skin = smoothstep(0.0, 0.03, field) * smoothstep(0.15, 0.02, field);               // only the edges of the tongues
        float skin2 = smoothstep(0.17, 0.20, field) * smoothstep(0.30, 0.20, field);
        light = tint.rgb * (skin * 0.40 + skin2 * 0.28 + 0.07 * smoothstep(-0.1, 0.3, field));
        cover = 0.10 * smoothstep(0.0, 0.1, field);
        float best = -1.0;
        float at = 0.0;
        float side = 0.0;
        float near = -2.0;
        vec2 a = vec2(0.0);
        float az = 0.0;
        for (int i = 0; i <= 44; i++) {                  // it climbs in a coil; k = 0 at the head
            float k = float(i) / 44.0;
            float turn_ = k * 11.5 - t * 1.1;
            float wide = 0.13 + 0.27 * smoothstep(0.0, 0.75, k);
            vec2 b = vec2(sin(turn_) * wide, 0.50 - 1.22 * k + 0.07 * cos(turn_));
            float bz = cos(turn_);
            if (i > 0) {
                float girth = 0.088 * (0.55 + 0.45 * smoothstep(0.02, 0.22, k)) * pow(1.02 - k, 0.45);
                girth += 0.034 * smoothstep(0.075, 0.03, abs(k - 0.045));                        // the head
                vec2 ab = b - a;
                float m = clamp(dot(p - a, ab) / max(dot(ab, ab), 1e-5), 0.0, 1.0);
                vec2 off = p - a - ab * m;
                float in_ = 1.0 - length(off) / girth;
                float z = mix(az, bz, m);
                if (in_ > 0.0 && (z > near + 0.35 || (z > near - 0.35 && in_ > best))) {   // the same coil, or one before it
                    best = in_;
                    at = k - (1.0 - m) / 44.0;
                    near = z;
                    side = sign(ab.x * off.y - ab.y * off.x) * (1.0 - in_);
                }
            }
            a = b;
            az = bz;
        }
        if (best > 0.0) {
            float front = 0.40 + 0.60 * smoothstep(-0.7, 0.7, near);
            float rim = pow(1.0 - best, 1.6);
            float scales = pow(0.5 + 0.5 * cos(at * 260.0 + abs(side) * 6.0), 2.0) * smoothstep(0.1, 0.7, best) * 0.6;
            vec3 body = tint.rgb * (0.16 + 0.75 * rim + 0.42 * scales) + vec3(1.0) * pow(rim, 5.0) * 0.25;
            float in_ = smoothstep(0.0, 0.12, best);
            light = mix(light, body * front, in_ * (0.45 + 0.50 * front));
            cover = max(cover, in_ * 0.55 * front);
        }
        vec2 neck = vec2(sin(-t * 1.1) * 0.13, 0.57);    // a viper's head, swaying above the coils
        vec2 h = turn(-0.45 * sin(-t * 1.1 + 0.6)) * (p - neck - vec2(0.0, 0.06));
        float jaw = max(stroke(vec2(abs(h.x), h.y), vec2(0.0, -0.10), vec2(0.055, 0.02), 0.075, 0.070), stroke(h, vec2(0.0, 0.02), vec2(0.0, 0.20), 0.105, 0.040));
        float head = smoothstep(0.0, 0.010, jaw);
        float lit = smoothstep(0.050, 0.0, jaw);
        light = mix(light, tint.rgb * (0.22 + 0.80 * lit * lit), head * 0.95);
        cover = max(cover, head * 0.70);
        vec2 e = turn(0.55) * (vec2(abs(h.x), h.y) - vec2(0.058, 0.075));
        light += vec3(1.0) * smoothstep(1.0, 0.3, length(e / vec2(0.014, 0.034))) * head;
        light *= within(p);
        cover *= within(p);
    } else if (effect < 32.5) {                          // PETAL, on a curved surface: across x, from its root up y
        float along = p.y * 0.5 + 0.5;
        float n = tongues(vec2(p.x * 0.8, along * 1.5), t * 0.7);
        float torn = 1.0 - abs(p.x) - 0.30 * n * smoothstep(0.55, 1.0, along);
        float in_ = smoothstep(0.0, 0.06, torn) * smoothstep(0.0, 0.05, 1.0 - along - 0.10 * n);
        float body = mix(0.30, 0.80, smoothstep(0.35, 1.0, max(abs(p.x), along)));              // seen through, but for its edges
        light = petalFire(vec2(p.x, along), t, n) * in_ * body;
        cover = in_ * body * 0.80;
    } else if (effect < 33.5) {                          // SURF, a wall of burning water: round x, from its foot up y
        float high = p.y * 0.5 + 0.5;
        vec2 q = vec2(p.x * 1.0, high);
        float around = p.x;
        float n = soft(vec2(around * 9.0, high * 2.2 - t * 2.0)) * 0.65 + soft(vec2(around * 21.0, high * 4.6 - t * 3.1)) * 0.35;
        float crest = 0.80 + 0.30 * (n - 0.5) + 0.06 * sin(around * 14.0 + t * 2.0);
        float in_ = smoothstep(0.0, 0.05, crest - high);
        vec3 foam = mix(tint.rgb, vec3(1.0), 0.82);
        light = mix(tint.rgb * tint.rgb * 0.28, tint.rgb * 0.95, smoothstep(0.05, 0.85, high + (n - 0.5) * 0.35));
        light += mix(tint.rgb, vec3(0.75, 1.0, 1.0), 0.5) * caustic(vec2(around * 5.5, high * 4.6 - t * 1.1), t) * 0.20 * smoothstep(0.10, 0.60, high);
        light = mix(light, foam, smoothstep(0.20, 0.03, crest - high) * (0.45 + 0.75 * soft(vec2(around * 34.0, high * 9.0 - t * 4.0))));
        light *= in_;
        cover = in_ * mix(0.55, 0.88, high);
        float foot = smoothstep(0.0, 0.10, high);
        light *= foot;
        cover *= foot;
        light += tint.rgb * 0.35 * smoothstep(0.14, 0.0, high - crest) * (1.0 - in_);
    } else if (effect < 34.5) {                          // FROST, a white fire that smokes with cold over spikes of ice
        vec4 fire = burning(p, plume(p, t * 0.6), smoothstep(-0.9, 0.6, p.y), t * 0.6);
        float white = max(fire.r, max(fire.g, fire.b));
        light = mix(tint.rgb * vec3(0.22, 0.52, 0.95), vec3(0.93, 0.98, 1.0), smoothstep(0.50, 1.05, white + 0.35 * (tongues(p * 1.2, t * 0.6) - 0.5))) * (0.30 + 0.62 * white) * smoothstep(0.0, 0.35, white);
        cover = fire.a;
        for (int i = 0; i < 6; i++) {                    // the ice: each spike has a lit side and a dark one
            float k = float(i);
            float a = (2.5 - k) * 0.24 + 0.10 * hash(k);
            float len = 0.62 + 0.42 * hash(k + 3.0) - 0.10 * abs(k - 2.5);
            vec2 q = turn(a) * (p - vec2((k - 2.5) * 0.11, -0.92));
            float w = 0.095 * smoothstep(-0.05, 0.10, q.y) * min(1.0, (len - q.y) * 5.5);
            float in_ = smoothstep(0.0, 0.012, w - abs(q.x));
            float facet = q.x > w * 0.25 ? 0.42 : q.x > -w * 0.45 ? 0.95 : 0.66;
            vec3 ice = mix(vec3(0.16, 0.42, 0.72), vec3(0.90, 0.98, 1.0), facet) * (0.55 + 0.55 * q.y / len) + vec3(0.6) * smoothstep(0.02, 0.0, w - abs(q.x));
            light = mix(light, ice, in_ * 0.85);
            cover = max(cover, in_ * 0.75);
        }
        float steam = soft(vec2(p.x * 2.6 + 5.0, p.y * 1.8 - t * 0.7)) * soft(vec2(p.x * 5.0, p.y * 3.0 - t * 1.1));
        light += vec3(0.75, 0.88, 1.0) * smoothstep(0.18, 0.60, steam) * 0.38 * smoothstep(1.0, 0.4, r);
        light *= smoothstep(-1.0, -0.90, p.y) * smoothstep(1.0, 0.85, abs(p.x)) * smoothstep(1.0, 0.80, p.y);
    } else if (effect < 35.5) {                          // STORM, a fire of silver and violet with a dragon of lightning in it
        vec4 fire = burning(p, plume(p, t * 1.15), smoothstep(-0.9, 0.6, p.y), t * 1.15);
        float lum = max(fire.r, max(fire.g, fire.b));
        light = mix(vec3(0.16, 0.06, 0.42), vec3(0.72, 0.66, 1.0), smoothstep(0.15, 0.95, lum)) * lum * 0.80;
        cover = fire.a;
        float glow = 0.0;
        float body = 0.0;
        vec2 a = vec2(0.0);
        for (int i = 0; i <= 30; i++) {                  // it climbs in a coil; k = 0 at the head
            float k = float(i) / 30.0;
            float turn_ = k * 9.5 - t * 1.6;
            vec2 b = vec2(sin(turn_) * (0.16 + 0.24 * k), 0.42 - 1.15 * k + 0.05 * cos(turn_));
            if (i > 0) {
                float front = 0.45 + 0.55 * smoothstep(-0.6, 0.6, cos(turn_));
                vec2 ab = b - a;
                float m = clamp(dot(p - a, ab) / dot(ab, ab), 0.0, 1.0);
                float d_ = length(p - a - ab * m) + (soft(p * 17.0 + floor(t * 14.0) * 3.0) - 0.5) * 0.035;
                float girth = 0.050 * pow(1.03 - k, 0.5);
                body = max(body, smoothstep(girth, girth * 0.45, d_) * front);
                glow = max(glow, exp(-max(d_ - girth, 0.0) * 13.0) * front);
            }
            a = b;
        }
        vec2 h = p - vec2(sin(-t * 1.6) * 0.16, 0.46);   // its head, from the side
        float look = cos(t * 1.6) < 0.0 ? -1.0 : 1.0;
        h = turn(-0.25) * vec2(h.x * look, h.y);
        float head = max(stroke(h, vec2(-0.02, 0.02), vec2(0.10, 0.045), 0.070, 0.045), stroke(h, vec2(0.10, 0.045), vec2(0.23, 0.035), 0.042, 0.026));
        head = max(head, stroke(h, vec2(0.02, -0.03), vec2(0.19, -0.075), 0.036, 0.012));                                // the open jaw
        head = max(head, max(stroke(h, vec2(0.0, 0.07), vec2(-0.17, 0.17), 0.026, 0.014), stroke(h, vec2(-0.17, 0.17), vec2(-0.27, 0.30), 0.014, 0.002)));
        for (int i = 0; i < 4; i++) {                    // its mane
            float k = float(i);
            head = max(head, stroke(h, vec2(-0.03, 0.03 - 0.03 * k), vec2(-0.21 + 0.03 * k, 0.05 - 0.065 * k + 0.02 * sin(t * 5.0 + k)), 0.034, 0.002));
        }
        float whisker = exp(-abs(h.y - 0.05 - 0.10 * sin((h.x - 0.21) * 11.0 - t * 3.0)) * 75.0) * step(0.20, h.x) * smoothstep(0.46, 0.25, h.x);
        body = max(body, smoothstep(0.0, 0.012, head));
        glow = max(glow, max(exp(min(head, 0.0) * 14.0), whisker));
        light = mix(light, vec3(0.93, 0.92, 1.0), body * 0.92) + mix(tint.rgb, vec3(0.6, 0.5, 1.0), 0.5) * glow * 0.75;
        light = mix(light, vec3(0.22, 0.0, 0.50), smoothstep(0.018, 0.008, length((h - vec2(0.075, 0.062)) * vec2(0.8, 1.5))));
        cover = max(cover, body * 0.8);
        for (int i = 0; i < 4; i++) {
            float k = float(i);
            float a_ = k * 1.7 + floor(t * 3.0 + k) * 2.1;
            light += mix(tint.rgb, vec3(1.0), 0.6) * spark(p, vec2(0.0, -0.2 + 0.2 * k), vec2(sin(a_) * 0.85, cos(a_) * 0.7), t, k) * 0.8;
        }
        light *= within(p);
        cover *= within(p);
    } else if (effect < 36.5) {                          // STARRY, a fire through which the night is seen
        float rise = smoothstep(-0.9, 0.6, p.y);
        float n = tongues(p, t * 0.85);
        float field = plume(p, t * 0.85) + (n - 0.5) * mix(0.30, 0.85, rise);
        float in_ = smoothstep(0.0, 0.03, field);
        light = nightSky(p * 1.25 + vec2(0.0, -t * 0.05), t) * in_ * 1.25;
        light += mix(tint.rgb, vec3(0.95, 0.80, 1.0), smoothstep(0.05, 0.0, field) * 0.65) * smoothstep(0.17, 0.0, field) * in_ * 0.95;      // its burning edge
        light += tint.rgb * 0.60 * pow(smoothstep(-0.40, 0.03, field), 2.2) * (1.0 - in_);
        light *= within(p);
        cover = in_ * 0.93 * within(p);
    } else if (effect < 37.5) {                          // LIFE, a tender fire where sprouts grow and petals fall
        vec4 fire = burning(p, plume(p, t * 0.55), smoothstep(-0.9, 0.6, p.y), t * 0.55);
        light = fire.rgb * 0.85;
        cover = fire.a;
        for (int i = 0; i < 5; i++) {                    // sprouts: a bent stem and its leaves
            float k = float(i);
            float grown = 0.55 + 0.30 * hash(k + 2.0);
            float lean = (k - 2.0) * 0.26 + 0.05 * sin(t * 1.1 + k);
            float up = clamp((p.y + 0.92) / grown, 0.0, 1.0);
            float stem = p.x - (k - 2.0) * 0.13 - lean * up * up;
            float line = smoothstep(0.022, 0.008, abs(stem)) * step(-0.92, p.y) * step(p.y, -0.92 + grown);
            vec3 green = mix(tint.rgb, vec3(0.95, 1.0, 0.75), 0.35 + 0.5 * up);
            light = mix(light, green, line * 0.9);
            for (int j = 0; j < 4; j++) {
                float at = 0.35 + 0.21 * float(j);
                vec2 root = vec2((k - 2.0) * 0.13 + lean * at * at, -0.92 + grown * at);
                vec2 leaf = petal(p, root, (mod(float(j) + k, 2.0) < 0.5 ? 1.0 : -1.0) * (j == 3 ? 0.15 : 0.95) + lean, 0.20, 0.050);
                light = mix(light, mix(tint.rgb * 0.55, vec3(0.90, 1.0, 0.70), leaf.y), leaf.x * 0.92);
                cover = max(cover, leaf.x * 0.75);
            }
        }
        for (int i = 0; i < 9; i++) {                    // petals
            float k = float(i);
            float life = fract(t * (0.13 + 0.05 * hash(k)) + hash(k + 11.0));
            vec2 q = p - vec2((hash(k + 5.0) - 0.5) * 1.5 + 0.12 * sin(life * 9.0 + k), 0.90 - 1.7 * life);
            q = turn(life * 7.0 + k) * q / vec2(0.055, 0.032 * (0.45 + 0.55 * abs(sin(life * 11.0 + k))));
            float in_ = smoothstep(1.0, 0.75, length(q)) * smoothstep(0.0, 0.15, life) * smoothstep(1.0, 0.8, life);
            light = mix(light, mix(vec3(1.0, 0.62, 0.78), vec3(1.0, 0.95, 0.96), clamp(q.x * 0.5 + 0.5, 0.0, 1.0)), in_);
            cover = max(cover, in_ * 0.7);
        }
        light *= within(p);
        cover *= within(p);
    } else if (effect < 38.5) {                          // PURITY, a white lotus with a pink heart
        vec2 root = vec2(0.0, -0.50);
        float breath = 1.0 + 0.05 * sin(t * 1.0);
        for (int i = 0; i < 13; i++) {                   // three rows, the ones behind first
            float k = float(i);
            float row = i < 4 ? 0.0 : i < 9 ? 1.0 : 2.0;
            float at = i < 4 ? (k - 1.5) * 0.36 : i < 9 ? (k - 6.0) * 0.62 : (k - 10.5) * 0.44;
            float len = (row < 0.5 ? 1.25 : row < 1.5 ? 1.10 : 0.78) * (1.0 - 0.05 * at * at);
            vec2 q = turn(at * breath) * (p - root);
            float along = q.y / len;
            float w = 0.185 * pow(max(sin(3.1416 * pow(clamp(along, 0.0, 1.0), 0.72)), 0.0), 0.85);
            float in_ = smoothstep(0.0, 0.014, w - abs(q.x)) * step(0.0, along) * step(along, 1.0);
            float rib = pow(0.5 + 0.5 * cos(q.x / max(w, 1e-3) * 9.0), 4.0);
            vec3 tone = mix(vec3(0.95, 0.25, 0.50), vec3(1.0, 0.97, 0.98), smoothstep(0.05, 0.75, along + 0.12 * abs(q.x) / max(w, 1e-3)));
            tone *= 0.60 + 0.14 * row + 0.10 * rib + 0.24 * smoothstep(0.035, 0.0, w - abs(q.x));
            light = mix(light, tone, in_ * 0.96);
            cover = max(cover, in_ * 0.85);
        }
        vec2 heart = p - vec2(0.0, -0.30);
        light += vec3(1.0, 0.72, 0.55) * exp(-dot(heart, heart) * 30.0) * (0.55 + 0.12 * sin(t * 2.2));
        light *= within(p);
        cover *= within(p);
    } else if (effect < 39.5) {                          // VOID, a black fire that drinks the light
        float rise = smoothstep(-0.9, 0.6, p.y);
        float n = tongues(p, t * 0.7);
        float field = plume(p, t * 0.7) + (n - 0.5) * mix(0.32, 0.95, rise);
        float in_ = smoothstep(0.0, 0.035, field);
        light = mix(tint.rgb, vec3(0.92, 0.80, 1.0), smoothstep(0.045, 0.0, field) * 0.7) * smoothstep(0.075, 0.0, field) * in_ * 1.1;
        light += tint.rgb * 0.13 * smoothstep(0.45, 0.75, tongues(p * 1.3 + 3.0, t * 0.5)) * in_;
        cover = max(in_ * 0.97, 0.60 * smoothstep(-0.45, 0.0, field));                          // the air round it is dark
        for (int i = 0; i < 12; i++) {                   // lights that fall into it
            float k = float(i);
            float life = fract(t * (0.35 + 0.2 * hash(k)) + hash(k + 11.0));
            float a = hash(k + floor(t * 0.4 + hash(k + 11.0))) * 6.283 + life * 1.6;
            vec2 at = vec2(cos(a), sin(a)) * 0.95 * (1.0 - life) * (1.0 - life) + vec2(0.0, -0.18) * life;
            vec2 way = normalize(at - vec2(0.0, -0.18) + 1e-3);
            vec2 q = p - at;
            float d_ = length(vec2(dot(q, vec2(-way.y, way.x)), max(abs(dot(q, way)) - 0.09 * life, 0.0)));
            light += mix(tint.rgb, vec3(1.0), 0.55) * smoothstep(0.020, 0.0, d_) * smoothstep(0.0, 0.2, life) * smoothstep(1.0, 0.75, life);
        }
        vec2 eye = p - vec2(0.0, -0.22);
        float far = length(eye);
        light = mix(light, vec3(0.0), smoothstep(0.205, 0.180, far));
        light += mix(tint.rgb, vec3(1.0, 0.92, 1.0), 0.7) * exp(-abs(far - 0.205) * 55.0) * (0.75 + 0.25 * sin(atan(eye.y, eye.x) * 2.0 + t * 1.5));
        light *= within(p);
        cover *= within(p);
    } else if (effect < 40.5) {                          // RIME, frost over the ground: round x, from the centre out y
        float far = p.y * 0.5 + 0.5;
        vec2 q = vec2(cos(p.x * 3.14159), sin(p.x * 3.14159)) * far;
        float n = grain(q * 1.1).r * 0.6 + grain(q * 2.7 + 0.2).g * 0.4;
        float needles = 0.0;
        for (int i = 0; i < 3; i++) {                    // feathers of ice, crossing
            vec2 w = turn(float(i) * 1.047) * q * 9.0;
            w.y += 0.35 * abs(fract(w.x) - 0.5);
            needles = max(needles, smoothstep(0.10, 0.02, abs(fract(w.y * 1.5) - 0.5)) * smoothstep(0.35, 0.65, soft(w * 0.55 + float(i) * 7.0)));
        }
        float front = 0.94 - 0.16 * n;
        float in_ = smoothstep(front, front - 0.05, far);
        light = mix(tint.rgb * vec3(0.30, 0.55, 0.75), vec3(0.86, 0.96, 1.0), 0.25 + 0.55 * n + 0.45 * needles) * 0.62;
        light += vec3(0.85, 0.96, 1.0) * smoothstep(0.10, 0.0, abs(far - front + 0.03)) * 0.55;
        light += vec3(1.0) * pow(hash(dot(floor(q * 60.0), vec2(3.1, 7.7))), 40.0) * (0.5 + 0.5 * sin(t * 3.0 + q.x * 90.0)) * 0.9;
        light *= in_;
        cover = in_ * (0.45 + 0.30 * n);
    } else if (effect < 41.5) {                          // NIGHT, a hole in the sky with ragged burning edges
        float a = atan(p.y, p.x);
        float n = grain(vec2(cos(a), sin(a)) * 0.35 + r * 0.25 + t * 0.006).r * 0.65 + grain(p * 0.9 - t * 0.008).g * 0.35;
        float field = 0.98 - r - 0.55 * n;
        float in_ = smoothstep(0.0, 0.10, field);
        light = nightSky(p * 2.6, t) * in_ * 1.3;
        light += mix(tint.rgb, vec3(1.0, 0.85, 1.0), 0.35) * exp(-abs(field - 0.03) * 24.0) * 0.75;
        light += tint.rgb * 0.30 * smoothstep(-0.25, 0.05, field) * (1.0 - in_);
        cover = max(in_ * 0.95, 0.45 * smoothstep(-0.20, 0.05, field)) * smoothstep(1.0, 0.92, r);
        light *= smoothstep(1.0, 0.92, r);
    } else if (effect < 42.5) {                          // SHADE, a dark band; a little of its colour is left
        cover = 0.85 * smoothstep(1.0, 0.35, abs(p.x));
        light = tint.rgb * vec3(0.10, 0.16, 0.30) * cover;
    }
    if (max(light.r, max(light.g, light.b)) + cover < 0.004) {
        discard;
    }
    fragColor = vec4(light, cover) * tint.a;
}
