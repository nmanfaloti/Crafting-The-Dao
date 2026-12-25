#version 150
// The domain of a primordial weapon, painted over the finished picture of the world: from the depth of each pixel comes its place,
// and what lies in the sphere takes the look of the domain, one for each kind of weapon (WeaponKind.java).
uniform sampler2D Sampler0;                              // noise: masses, buds, detail
uniform sampler2D Sampler1;                              // the world, its colours
uniform sampler2D Sampler2;                              // its depth
uniform mat4 Retour;                                     // from the screen to the world, seen from the camera
uniform vec3 Centre;                                     // of the sphere, seen from the camera
uniform float Rayon;
uniform float Nuit;                                      // 1 while the barrier closes: all is black inside, then the domain breaks through
uniform float Temps;
uniform int Genre;                                       // 0 sword, 1 spear, 2 sabre, 3 axe, 4 bow, 5 gauntlets, 6 dagger, 7 fan, 8 scythe
uniform float Force;                                     // 0 nothing, 1 fully there
uniform vec3 Element;
uniform vec2 Cap;                                        // where its owner looked when it opened

in vec2 ecran;
out vec4 fragColor;

vec3 grain(vec2 p) { return textureLod(Sampler0, p, 0.0).rgb; }

vec3 place(vec2 at) {
    vec4 p = Retour * vec4(at * 2.0 - 1.0, textureLod(Sampler2, at, 0.0).r * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }

// Broken cells: x the distance to the nearest crack, y the number of the cell.
vec2 cells(vec2 p) {
    vec2 c = floor(p), near = vec2(9.0), id = vec2(0.0);
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 o = c + vec2(i, j), q = o + 0.15 + 0.7 * vec2(hash(o), hash(o + 31.7)) - p;
        float d = dot(q, q);
        if (d < near.x) { near = vec2(d, near.x); id = o; } else if (d < near.y) near.y = d;
    }
    return vec2(sqrt(near.y) - sqrt(near.x), hash(id + 5.3));
}

float stars(vec2 p, float many) {
    vec2 c = floor(p);
    float chance = hash(c);
    vec2 at = 0.25 + 0.5 * vec2(hash(c + 3.1), hash(c + 8.7));
    return step(1.0 - many, chance) * smoothstep(0.16, 0.0, length(fract(p) - at)) * (0.55 + 0.45 * sin(Temps * 2.0 + chance * 900.0));
}

// Round the way its owner looked: x the distance, y the angle in turns, z how much it is ahead.
vec3 round_(vec3 d, float height) {
    vec3 sun = normalize(vec3(Cap.x, height, Cap.y));
    vec3 right = normalize(cross(sun, vec3(0.0, 1.0, 0.0))), top = cross(right, sun);
    vec2 q = vec2(dot(d, right), dot(d, top)) / max(dot(d, sun), 0.05);
    return vec3(length(q), atan(q.y, q.x) / 6.2832, smoothstep(0.0, 0.25, dot(d, sun)));
}

// Clouds seen from above, thick: what is deeper moves less.
float sea(vec2 q, vec3 ray, float scale) {
    float thick = 0.0;
    for (int i = 0; i < 5; i++) {
        vec2 at = (q + ray.xz / max(-ray.y, 0.12) * float(i) * 0.35) * scale;
        vec3 n = grain(at + Temps * vec2(0.004, 0.002));
        thick = max(thick, (n.r * 0.65 + n.g * 0.35) * (1.0 - 0.13 * float(i)));
    }
    return thick;
}

// Giant blades stuck in the horizon.
float graves(float a, float y, float many, float seed) {
    float cell = a * many + seed, id = hash(vec2(floor(cell), seed));
    float x = fract(cell) - 0.5 + (id - 0.5) * y * 1.6, tall = 0.10 + 0.34 * id * id;
    float blade = step(y, tall) * step(abs(x), 0.11 * min(1.0, (tall - y) * 14.0));
    float guard_ = step(abs(y - tall * 0.30), 0.006) * step(abs(x), 0.26);
    return max(blade, guard_) * step(0.35, id);
}

vec3 skySword(vec3 d, float up) {
    vec3 s = round_(d, 0.42);
    vec3 c = mix(vec3(0.80, 0.74, 0.70), vec3(0.40, 0.40, 0.45), smoothstep(0.0, 0.9, up));
    vec2 veil = d.xz / (up + 0.25);
    vec3 n = grain(vec2(veil.x * 0.035, veil.y * 0.10) + Temps * 0.0015);
    c *= 1.0 - 0.62 * smoothstep(0.50, 0.78, n.r * 0.7 + n.b * 0.3);        // strokes of ink
    float disc = smoothstep(0.245, 0.235, s.x) * s.z;
    c = mix(c, vec3(0.78, 0.055, 0.035) * (0.85 + 0.3 * n.g), disc * 0.94);
    c += vec3(0.45, 0.06, 0.03) * exp(-max(s.x - 0.24, 0.0) * 5.0) * s.z * (1.0 - disc) * 0.5;
    float a = atan(d.x, d.z);
    c = mix(c, vec3(0.50, 0.46, 0.46), 0.75 * graves(a, d.y, 7.0, 3.0));
    c = mix(c, vec3(0.20, 0.17, 0.18), 0.92 * graves(a, d.y, 4.0, 11.0));
    return mix(c, vec3(0.74, 0.68, 0.65), exp(-up * 14.0) * 0.8);
}

vec3 skySpear(vec3 d, float up) {
    vec3 s = round_(d, 0.34);
    vec3 c = mix(vec3(0.98, 0.62, 0.42), vec3(0.34, 0.16, 0.52), smoothstep(0.0, 0.30, up));
    c = mix(c, vec3(0.025, 0.020, 0.10), smoothstep(0.22, 0.85, up));
    c += vec3(0.85, 0.85, 1.0) * stars(d.xz / (up + 0.3) * 22.0, 0.05) * smoothstep(0.25, 0.6, up);
    c += (vec3(1.0, 0.85, 0.62) * (exp(-s.x * 9.0) * 1.8 + exp(-s.x * 2.4) * 0.45) + vec3(1.0) * smoothstep(0.10, 0.09, s.x)) * s.z;
    float a = atan(d.x, d.z);
    for (int i = 0; i < 3; i++) {                                         // banks of clouds, one before the other
        float f = float(i);
        float tall = 0.30 - 0.10 * f;
        float bank = tall * pow(grain(vec2(a * (0.32 + 0.16 * f) + 0.31 * f + Temps * 0.0012 * (f + 1.0), 0.17 + 0.2 * f)).r, 1.3) + 0.05 * grain(vec2(a * 1.9, 0.4 + 0.1 * f)).g;
        float in_ = bank - d.y;
        vec3 lit = mix(vec3(0.30, 0.18, 0.46), vec3(1.0, 0.72, 0.62), exp(-max(in_, 0.0) * 16.0) * (0.5 + 0.5 * grain(vec2(a * 1.2, d.y * 1.5)).g));
        c = mix(c, lit, smoothstep(0.0, 0.012, in_) * 0.94);
    }
    float flash = step(0.93, hash(vec2(floor(Temps * 3.0), 4.0))) * exp(-abs(d.y - 0.05) * 9.0) * smoothstep(0.5, 0.9, grain(vec2(a * 0.4 + floor(Temps * 3.0), 0.5)).r);
    return c + vec3(0.65, 0.45, 1.0) * flash * 1.4;
}

vec3 skySabre(vec3 d, float up) {
    vec2 veil = d.xz / (up + 0.20);
    vec3 n = grain(veil * 0.045 + Temps * vec2(0.004, 0.002)), n2 = grain(veil * 0.045 + 0.03 + Temps * vec2(0.004, 0.002));
    float relief = clamp(0.5 + (n.r - n2.r) * 4.0, 0.0, 1.0);
    vec3 c = mix(vec3(0.030, 0.012, 0.010), vec3(0.42, 0.10, 0.025), relief * smoothstep(0.35, 0.75, n.r));
    c += vec3(0.95, 0.26, 0.04) * exp(-up * 5.5) * (0.55 + 0.45 * n.g);
    vec3 s = round_(d, 0.30);
    float a = atan(d.x, d.z);
    float ahead = abs(atan(d.x * Cap.y - d.z * Cap.x, dot(d.xz, Cap)));   // a volcano right ahead
    float cone = max(0.0, 0.40 - 0.62 * ahead) - 0.06 * smoothstep(0.12, 0.0, ahead);
    float ridge = max(cone, 0.03 + 0.16 * pow(grain(vec2(a * 0.6, 0.23)).r, 1.6)) + 0.02 * grain(vec2(a * 3.0, 0.7)).b;
    float in_ = ridge - d.y;
    float plume = exp(-ahead * (9.0 - 7.0 * up)) * smoothstep(0.30, 0.36, d.y);
    c = mix(c, mix(vec3(0.06, 0.02, 0.015), vec3(1.0, 0.36, 0.06), grain(vec2(ahead * 1.2, d.y * 0.6 - Temps * 0.03)).r * exp(-(d.y - 0.34) * 3.5)), plume * 0.85);
    float run = pow(clamp(1.0 - abs(grain(vec2(a * 0.75 + 0.05 * grain(vec2(a, d.y * 2.0)).g, d.y * 0.25 + 0.31)).r - 0.5) * 9.0, 0.0, 1.0), 3.0);
    vec3 rock = vec3(0.022, 0.010, 0.010) + vec3(1.0, 0.33, 0.04) * run * 1.5 * step(0.05, cone) + vec3(0.40, 0.08, 0.02) * exp(-d.y * 16.0);
    c = mix(c, rock, smoothstep(0.0, 0.004, in_));
    return c + vec3(1.0, 0.45, 0.10) * exp(-length(vec2(ahead, d.y - 0.33)) * 9.0) * 1.1;
}

vec3 skyAxe(vec3 d, float up) {
    vec3 s = round_(d, 0.48);
    vec2 veil = d.xz / (up + 0.22);
    float turn = s.y + 0.5 * log(s.x + 0.06) - Temps * 0.008;
    vec3 n = grain(vec2(turn * 2.0, log(s.x + 0.06) * 0.25));
    vec3 c = mix(vec3(0.10, 0.075, 0.075), vec3(0.42, 0.30, 0.27), smoothstep(0.35, 0.8, grain(veil * 0.04 + Temps * 0.002).r));
    c = mix(c, vec3(0.42, 0.13, 0.08), (0.7 * smoothstep(0.45, 0.8, n.r)) * s.z * exp(-s.x * 0.7));
    // the sky is a broken stone: its pieces have slipped, and light comes through
    vec2 where_ = vec2(s.y * 12.0, log(s.x + 0.10) * 2.4);
    vec2 piece = cells(where_);
    float near = exp(-s.x * 0.9) * s.z;
    c *= mix(1.0, 0.55 + 0.9 * piece.y, near);
    float crack = smoothstep(0.10 * near + 0.005, 0.0, piece.x) * smoothstep(0.02, 0.25, near);
    c = mix(c, vec3(1.0, 0.50, 0.24) * 1.5, crack);
    c = mix(c, vec3(1.0, 0.88, 0.72) * 1.3, smoothstep(0.17, 0.10, s.x + 0.05 * n.g) * s.z);
    c += vec3(1.0, 0.34, 0.12) * exp(-s.x * 3.2) * 0.6 * s.z;
    float a = atan(d.x, d.z), tooth = abs(fract(a * 2.6) - 0.5);
    float ridge = 0.05 + 0.40 * pow(grain(vec2(a * 0.5, 0.63)).r, 2.2) + 0.14 * tooth * hash(vec2(floor(a * 2.6), 2.0));
    float in_ = ridge - d.y;
    vec3 rock = mix(vec3(0.045, 0.035, 0.038), vec3(0.24, 0.15, 0.12), exp(-max(in_, 0.0) * 9.0) * grain(vec2(a * 2.0, d.y * 3.0)).b);
    return mix(c, rock, smoothstep(0.0, 0.004, in_));
}

vec3 galaxy(vec3 d) {
    vec3 s = round_(d, 0.50);
    vec3 axis = normalize(vec3(0.55 * Cap.y, 0.75, -0.55 * Cap.x) + 0.25 * vec3(Cap.x, 0.0, Cap.y));
    float band = dot(d, axis);
    vec3 far = normalize(d - axis * band);
    float along = atan(dot(far, cross(axis, vec3(0.0, 0.0, 1.0))), far.z) / 6.2832;
    vec3 n = grain(vec2(along * 3.0, band * 0.8) + Temps * 0.0008), n2 = grain(vec2(along * 7.0, band * 2.0));
    float milk = exp(-band * band * 14.0) * (0.35 + 1.1 * n.r);
    float dust = smoothstep(0.45, 0.75, n2.r) * exp(-band * band * 50.0);
    vec3 c = vec3(0.012, 0.012, 0.045) + mix(vec3(0.22, 0.10, 0.52), vec3(0.95, 0.55, 0.80), n.g * milk) * milk * 0.75 * (1.0 - 0.8 * dust);
    c += vec3(0.05, 0.22, 0.42) * smoothstep(0.45, 0.8, n2.g) * exp(-band * band * 5.0) * 0.7;
    vec2 p = vec2(atan(d.x, d.z) * 9.0, asin(clamp(d.y, -1.0, 1.0)) * 9.0);
    c += vec3(0.85, 0.90, 1.0) * (stars(p * 2.6, 0.16) * 0.7 + stars(p * 5.2 + 7.0, 0.30 * clamp(milk + 0.25, 0.0, 1.0)) * 0.6) + vec3(1.0, 0.85, 1.0) * stars(p * 0.9 + 3.0, 0.10) * 1.4;
    return c;
}

vec3 skyBow(vec3 d, float up) {
    vec3 c = galaxy(d);
    vec3 s = round_(d, 0.42);                                             // an eye of light, where every way meets
    float turn = s.y * 2.0 + 0.9 * log(s.x + 0.04) + Temps * 0.02;
    float arm = smoothstep(0.35, 0.8, grain(vec2(turn, log(s.x + 0.04) * 0.12)).r);
    c += (vec3(0.62, 0.42, 1.0) * arm * exp(-s.x * 3.4) * 1.1 + vec3(1.0, 0.93, 1.0) * exp(-s.x * 16.0) * 1.8) * s.z;
    return c + vec3(0.20, 0.10, 0.42) * exp(-up * 7.0);
}

vec3 skyGauntlets(vec3 d, float up) {
    vec3 s = round_(d, 0.45);
    vec3 c = mix(vec3(1.0, 0.80, 0.48), vec3(0.52, 0.25, 0.10), smoothstep(0.0, 0.95, up));
    vec2 veil = d.xz / (up + 0.25);
    c = mix(c, vec3(1.0, 0.90, 0.70), 0.65 * smoothstep(0.50, 0.75, grain(veil * 0.05 + Temps * 0.0015).r) * smoothstep(0.02, 0.3, up));
    float rays = smoothstep(0.45, 0.9, 0.5 + 0.5 * cos(s.y * 6.2832 * 24.0 + Temps * 0.10)) * exp(-s.x * 1.4);
    float halo = 0.0;
    for (int i = 0; i < 4; i++) {
        float f = float(i), at = 0.24 + 0.17 * f, wide = 0.006 + 0.004 * mod(f, 2.0);
        halo += smoothstep(wide, 0.0, abs(s.x - at)) + 0.7 * smoothstep(0.030, 0.0, abs(s.x - at - 0.05)) * step(0.55, 0.5 + 0.5 * cos(s.y * 6.2832 * (12.0 + 8.0 * f) + (mod(f, 2.0) - 0.5) * Temps * 0.5));
    }
    c += vec3(1.0, 0.86, 0.50) * (rays * 0.35 + halo * 0.65 * exp(-s.x * 0.8)) * s.z;
    c = mix(c, vec3(1.0, 0.97, 0.86) * 1.15, smoothstep(0.185, 0.175, s.x) * s.z);
    float a = atan(d.x, d.z), cell = a * 5.0, x = abs(fract(cell) - 0.5);  // the pillars of a temple without roof
    float tall = 0.36 + 0.10 * hash(vec2(floor(cell), 1.0));
    float shaft = step(x, 0.085 + 0.05 * smoothstep(tall - 0.045, tall - 0.02, d.y) + 0.05 * smoothstep(0.05, 0.03, d.y)) * step(d.y, tall);
    vec3 marble = mix(vec3(0.50, 0.27, 0.11), vec3(1.0, 0.80, 0.50), smoothstep(0.10, -0.06, fract(cell) - 0.5)) * (0.75 + 0.25 * cos(x * 160.0));
    c = mix(c, mix(marble, vec3(1.0, 0.82, 0.54), 0.30), shaft);
    return mix(c, vec3(1.0, 0.86, 0.60), exp(-up * 15.0) * 0.75);
}

// An eye with a slit; q goes from -1 to 1 across it.
vec4 eye(vec2 q, float open, float look) {
    float lid = open * 0.52 * pow(max(1.0 - q.x * q.x, 0.0), 0.75), in_ = smoothstep(0.02, -0.03, abs(q.y) - lid);
    vec2 g = q - vec2(look, 0.0);
    float r = length(g), w = atan(g.y, g.x) / 6.2832;
    float slit = smoothstep(0.03, -0.03, abs(g.x) - 0.085 * sqrt(max(1.0 - pow(g.y / 0.46, 2.0), 0.0)));
    float iris = smoothstep(0.50, 0.44, r), thread = grain(vec2(w * 3.0, r * 0.16)).b;
    vec3 c = mix(vec3(0.05, 0.01, 0.09), mix(vec3(0.75, 0.38, 1.0), vec3(0.24, 0.05, 0.60), smoothstep(0.08, 0.46, r)) * (0.45 + 1.1 * thread), iris) * (1.0 - slit);
    return vec4(c * in_ + Element * exp(-abs(abs(q.y) - lid) * 26.0) * step(abs(q.x), 1.0) * open * 0.8, in_);
}

vec3 skyDagger(vec3 d, float up) {
    vec2 veil = d.xz / (up + 0.3);
    vec3 n = grain(veil * 0.05 + Temps * 0.002);
    vec3 c = vec3(0.004, 0.002, 0.008) + Element * 0.045 * smoothstep(0.45, 0.8, n.r) + Element * 0.07 * exp(-up * 6.0);
    vec3 sun = normalize(vec3(Cap.x, 0.46, Cap.y)), right = normalize(cross(sun, vec3(0.0, 1.0, 0.0))), top = cross(right, sun);
    if (dot(d, sun) > 0.05) {
        vec2 q = vec2(dot(d, right), dot(d, top)) / dot(d, sun) / 0.62;
        float blink = 1.0 - 0.95 * smoothstep(0.965, 1.0, sin(Temps * 0.9));
        vec4 e = eye(q, blink, 0.10 * sin(Temps * 0.35));
        c = mix(c, vec3(0.0), e.a) + e.rgb + Element * 0.22 * exp(-length(q * vec2(0.8, 1.5)) * 1.7);
    }
    vec2 p = vec2(atan(d.x, d.z) * 1.9, d.y * 3.2), cell = floor(p);      // and all the others
    float id = hash(cell + 9.0), wide = 0.18 + 0.20 * hash(cell + 2.0);
    float blink = smoothstep(-0.55, -0.15, sin(Temps * (0.35 + 0.5 * id) + id * 60.0));
    if (id > 0.42 && d.y > 0.0 && dot(d, sun) < 0.80) {
        vec4 e = eye((fract(p) - 0.5) / wide, blink, 0.22 * sin(Temps * 0.3 + id * 9.0));
        c = mix(c, vec3(0.0), e.a) + e.rgb * 0.75;
    }
    return c;
}

vec3 dusk(float up) {
    return mix(vec3(1.0, 0.78, 0.66), mix(vec3(0.86, 0.46, 0.62), vec3(0.30, 0.42, 0.72), smoothstep(0.25, 0.8, up)), smoothstep(0.0, 0.40, up));
}

vec3 skyFan(vec3 d, float up) {
    vec3 c = dusk(up * 0.9);
    float a = atan(d.x, d.z);
    vec3 s = round_(d, 0.14);
    c += vec3(1.0, 0.80, 0.55) * (exp(-s.x * 7.0) * 1.2 + smoothstep(0.075, 0.070, s.x)) * s.z;
    c = mix(c, vec3(1.0, 0.93, 0.92), 0.6 * smoothstep(0.52, 0.75, grain(vec2(a * 0.5 + Temps * 0.002, d.y * 1.6)).r) * smoothstep(0.35, 0.10, up));
    // the land hangs overhead: peaks point down, then forests, fields and a river, upside down
    float far = 0.38 - 0.10 * pow(grain(vec2(a * 0.42, 0.37)).r, 1.5) - 0.03 * grain(vec2(a * 2.2, 0.7)).b;
    float near = 0.52 - 0.26 * pow(grain(vec2(a * 0.70 + 0.4, 0.81)).r, 2.4) - 0.04 * grain(vec2(a * 3.1, 0.2)).g;
    c = mix(c, vec3(0.62, 0.50, 0.68), smoothstep(0.0, 0.004, d.y - far) * 0.85);
    float over = smoothstep(0.0, 0.004, d.y - near);
    if (over > 0.0) {
        vec2 q = d.xz / max(d.y, 0.08) * 9.0;
        vec3 n = grain(q * 0.030), n2 = grain(q * 0.030 + 0.012), fine = grain(q * 0.16);
        float relief = clamp(0.55 + (n.r - n2.r) * 5.0, 0.0, 1.0);
        vec3 land = mix(vec3(0.10, 0.24, 0.20), vec3(0.42, 0.52, 0.30), smoothstep(0.35, 0.7, n.r)) * (0.45 + 0.9 * relief) * (0.7 + 0.6 * fine.b);
        land = mix(land, vec3(0.92, 0.55, 0.62) * (0.6 + 0.6 * fine.g), smoothstep(0.60, 0.72, n.g) * 0.85);     // orchards in flower
        float river = smoothstep(0.035, 0.015, abs(grain(q * 0.016 + 0.4).r - 0.5));
        land = mix(land, vec3(0.80, 0.80, 0.92), river);
        vec2 lamp = floor(q * 1.6);
        land += vec3(1.0, 0.72, 0.35) * step(0.965, hash(lamp)) * smoothstep(0.35, 0.0, length(fract(q * 1.6) - 0.5)) * 1.3;
        c = mix(c, mix(dusk(0.35), land, smoothstep(0.10, 0.75, d.y - near + 0.20)), over);
    }
    return c;
}

// The sky of the last day.
vec3 skyScythe(vec3 d) {
    float up = max(d.y, 0.0);
    vec3 c = mix(vec3(0.42, 0.07, 0.16) + Element * 0.16, vec3(0.020, 0.010, 0.040), smoothstep(0.0, 0.55, up));
    vec3 sun = normalize(vec3(Cap.x, 0.42, Cap.y));
    vec3 right = normalize(cross(sun, vec3(0.0, 1.0, 0.0))), top = cross(right, sun);
    vec2 q = vec2(dot(d, right), dot(d, top)) / max(dot(d, sun), 0.05);
    float r = length(q), w = atan(q.y, q.x) / 6.2832, ahead = smoothstep(0.0, 0.25, dot(d, sun));
    // clouds drawn into the dead sun
    float turn = w + 0.35 * log(r + 0.05) + Temps * 0.006;
    vec3 cloud = grain(vec2(turn * 2.0, log(r + 0.05) * 0.22 - Temps * 0.010));
    float bank = smoothstep(0.42, 0.80, cloud.r * 0.65 + cloud.g * 0.35);
    c = mix(c, c * 0.25 + vec3(0.60, 0.16, 0.30) * pow(bank, 2.0) * (0.25 + 0.9 * exp(-r * 1.3)), 0.85 * bank * ahead);
    vec2 veil = d.xz / (up + 0.22);
    float high = smoothstep(0.45, 0.85, grain(veil * 0.055 + Temps * 0.0025).r);
    c += (Element * 0.35 + vec3(0.12, 0.02, 0.05)) * high * smoothstep(0.02, 0.35, up) * 0.55;
    vec2 cell = floor(veil * 26.0);
    float chance = fract(sin(dot(cell, vec2(12.9898, 78.233))) * 43758.5453);
    c += vec3(0.85, 0.75, 1.0) * step(0.985, chance) * smoothstep(0.45, 0.05, length(fract(veil * 26.0) - 0.5)) * smoothstep(0.10, 0.40, up) * (0.4 + 0.6 * sin(Temps * 2.0 + chance * 900.0));
    // the sun: a hole with a crown
    float disc = smoothstep(0.215, 0.208, r) * ahead, past = max(r - 0.21, 0.0);
    float crown = grain(vec2(w * 3.0, r * 0.12 - Temps * 0.012)).r;
    float light = exp(-past * 55.0) * 2.2 + exp(-past * (5.0 + 16.0 * crown)) * (0.35 + 1.1 * smoothstep(0.35, 0.75, crown)) + exp(-past * 2.6) * 0.28;
    c += (mix(Element, vec3(1.0, 0.35, 0.40), 0.35) * light + vec3(1.0) * exp(-past * 60.0)) * ahead * (1.0 - disc);
    c *= 1.0 - disc;
    // graves and dead peaks on the horizon
    float a = atan(d.x, d.z);
    float ridge = 0.05 + 0.16 * pow(grain(vec2(a * 0.55, 0.13)).r, 2.0) + 0.035 * grain(vec2(a * 2.4, 0.57)).b;
    float stone = a * 19.0, of = fract(stone) - 0.5, id = fract(sin(floor(stone) * 91.7) * 437.5);
    float grave = id > 0.45 ? (0.020 + 0.055 * id) * step(abs(of), 0.10 + 0.10 * id) : 0.0;
    grave = max(grave, id > 0.80 ? 0.115 * step(abs(of), 0.035) : 0.0);
    grave = max(grave, id > 0.80 && abs(d.y - 0.085) < 0.008 ? 0.12 * step(abs(of), 0.17) : 0.0);
    float land = max(ridge, 0.030 + grave);
    float edge = land - d.y;
    vec3 far = mix(vec3(0.012, 0.006, 0.020), vec3(0.20, 0.04, 0.10) + Element * 0.10, 0.55 * smoothstep(0.03, -0.02, d.y - 0.03 * grain(vec2(a * 3.0, Temps * 0.01)).r));
    return mix(c, far, smoothstep(0.0, 0.004, edge));
}

vec3 sky(vec3 d) {
    float up = max(d.y, 0.0);
    if (Genre == 0) return skySword(d, up);
    if (Genre == 1) return skySpear(d, up);
    if (Genre == 2) return skySabre(d, up);
    if (Genre == 3) return skyAxe(d, up);
    if (Genre == 4) return skyBow(d, up);
    if (Genre == 5) return skyGauntlets(d, up);
    if (Genre == 6) return skyDagger(d, up);
    if (Genre == 7) return skyFan(d, up);
    return skyScythe(d);
}

// The look of what lies flat; q from the centre of the domain, ray from the eye.
vec3 ground(vec2 q, vec3 ray, vec3 world) {
    vec3 n = grain(q * 0.06), fine = grain(q * 0.31);
    float glance = pow(1.0 - max(-ray.y, 0.0), 3.0);
    vec3 back = reflect(ray, vec3(0.0, 1.0, 0.0));
    if (Genre == 0) {                                                     // ash and ink
        vec3 ash = mix(vec3(0.38, 0.35, 0.35), vec3(0.72, 0.67, 0.64), n.r) * (0.78 + 0.35 * fine.b);
        vec2 c = cells(q * 0.42 + 0.3 * n.rg);
        ash *= 1.0 - 0.75 * smoothstep(0.07, 0.0, c.x);
        return ash + vec3(0.75, 0.05, 0.03) * smoothstep(0.035, 0.0, c.x) * smoothstep(0.45, 0.7, n.g) * (0.7 + 0.3 * sin(Temps * 1.5 + q.x));
    }
    if (Genre == 1) {                                                     // clouds under the feet
        float thick = sea(q, ray, 0.045);
        vec3 c = mix(vec3(0.13, 0.07, 0.30), vec3(1.0, 0.80, 0.80), smoothstep(0.38, 0.66, thick));
        float flash = step(0.90, hash(vec2(floor(Temps * 4.0), 7.0))) * smoothstep(0.62, 0.40, thick);
        return mix(c, vec3(1.0, 0.74, 0.60), 0.35 * glance) + Element * flash * 0.9;
    }
    if (Genre == 2) {                                                     // a crust over the fire
        vec2 flow = q + 0.9 * (n.rg - 0.5) + vec2(Temps * 0.05, 0.0);
        vec2 c = cells(flow * 0.50);
        float hot = smoothstep(0.20, 0.0, c.x) + 0.35 * smoothstep(0.55, 0.8, grain(flow * 0.10 + Temps * 0.01).r);
        vec3 crust = mix(vec3(0.020, 0.012, 0.012), vec3(0.13, 0.065, 0.050), fine.b * (0.5 + c.y));
        return crust + mix(vec3(0.85, 0.10, 0.01), vec3(1.0, 0.80, 0.30), smoothstep(0.5, 1.2, hot)) * hot * (0.85 + 0.25 * sin(Temps * 1.3 + c.y * 20.0)) * 1.15;
    }
    if (Genre == 3) {                                                     // slabs that no longer hold together
        vec2 c = cells(q * 0.34 + 0.12 * fine.rg);
        vec3 stone = mix(vec3(0.13, 0.105, 0.10), vec3(0.44, 0.36, 0.32), c.y * 0.6 + n.b * 0.4) * (0.65 + 0.6 * fine.r);
        stone *= 0.55 + 0.45 * smoothstep(0.0, 0.16, c.x);
        float wave = exp(-pow((length(q) - 26.0 * fract(Temps * 0.22)) * 0.55, 2.0));
        return stone + vec3(1.0, 0.36, 0.12) * smoothstep(0.075, 0.0, c.x) * (0.55 + 1.6 * wave);
    }
    if (Genre == 4) {                                                     // glass over the night
        vec3 below = galaxy(normalize(vec3(ray.x + 0.02 * q.x, ray.y, ray.z + 0.02 * q.y)));
        vec2 c = cells(q * 0.22);
        float beat = 0.35 + 0.65 * exp(-pow((length(q) - 26.0 * fract(Temps * 0.16)) * 0.35, 2.0));
        return below * 0.75 + skyBow(back, back.y) * (0.20 + 0.75 * glance) + Element * smoothstep(0.018, 0.0, c.x) * beat;
    }
    if (Genre == 5) {                                                     // marble and gold, a wheel around the centre
        float r = length(q), w = atan(q.y, q.x) / 6.2832;
        float veins_ = pow(clamp(1.0 - abs(grain(q * 0.045 + 0.05 * fine.rg).r - 0.5) * 7.0, 0.0, 1.0), 4.0);
        vec3 marble = mix(vec3(0.84, 0.74, 0.60), vec3(0.98, 0.91, 0.80), n.r) - 0.22 * veins_;
        float ring = smoothstep(0.10, 0.04, abs(fract(r / 4.0) - 0.5) * 4.0);
        float many = 8.0 * floor(1.0 + r / 4.0), x = abs(fract(w * many + 0.25 * mod(floor(r / 4.0 + 0.5), 2.0)) - 0.5) / many * 6.2832 * r;
        float petal = smoothstep(0.09, 0.03, abs(x - 0.9 * pow(abs(sin(3.1416 * fract(r / 4.0 + 0.5))), 0.7)));
        float gold = clamp(ring + petal, 0.0, 1.0);
        vec3 c = mix(marble * 0.72, vec3(1.0, 0.66, 0.20) * (0.75 + 0.5 * fine.b) * (0.85 + 0.35 * sin(Temps * 1.2 - r * 0.6)), gold);
        return mix(c, skyGauntlets(back, back.y), 0.12 + 0.45 * glance);
    }
    if (Genre == 6) {                                                     // the scales of what has swallowed the world
        vec2 p = q * vec2(1.1, 0.8), row = vec2(0.5 * mod(floor(p.y), 2.0), 0.0);
        vec2 f = fract(p + row) - vec2(0.5, 0.0);
        float edge = length(vec2(f.x, f.y * 0.9)), breath = 0.5 + 0.5 * sin(Temps * 1.1 - length(q) * 0.35);
        float rim = smoothstep(0.10, 0.0, abs(edge - 0.52)) * step(f.y, 0.9);
        vec3 c = vec3(0.012, 0.007, 0.018) * (0.5 + edge) + Element * rim * (0.05 + 0.22 * breath * n.r);
        return c + skyDagger(back, back.y) * (0.10 + 0.5 * glance);
    }
    // the sky has fallen under the feet
    float thick = sea(q, ray, 0.035);
    vec3 deep = mix(vec3(0.26, 0.40, 0.72), vec3(0.95, 0.60, 0.66), smoothstep(-1.0, 0.0, ray.y) * 0.8 + 0.2 * n.g);
    return mix(deep, vec3(1.0, 0.93, 0.92), 0.85 * smoothstep(0.46, 0.70, thick));
}

void main() {
    vec3 world = textureLod(Sampler1, ecran, 0.0).rgb;
    float depth = textureLod(Sampler2, ecran, 0.0).r;
    vec3 p = place(ecran);
    vec3 ray = normalize((Retour * vec4(ecran * 2.0 - 1.0, 0.9, 1.0)).xyz * sign((Retour * vec4(ecran * 2.0 - 1.0, 0.9, 1.0)).w));
    float dist = depth >= 1.0 ? 1.0e6 : length(p);
    float b = dot(-Centre, ray), c = dot(Centre, Centre) - Rayon * Rayon, h = b * b - c;
    vec3 out_ = world;
    vec3 fire = mix(Element, vec3(1.0, 0.75, 0.95), 0.35);

    if (h > 0.0) {
        float in_ = -b - sqrt(h), end = -b + sqrt(h);
        if (c > 0.0 && in_ > 0.0 && dist > in_) {                         // seen from outside: a black sphere
            vec3 n = (ray * in_ - Centre) / Rayon;
            float rim = pow(1.0 - abs(dot(n, ray)), 2.5);
            vec2 q = vec2(atan(n.x, n.z) * 0.32, n.y * 0.45);
            vec3 swirl = grain(q + vec2(Temps * 0.006 + 0.12 * grain(q * 0.7 + Temps * 0.004).g, -Temps * 0.010));
            float vein = pow(clamp(1.0 - abs(swirl.r - 0.5) * 5.0, 0.0, 1.0), 6.0);
            vec3 shell = vec3(0.010, 0.005, 0.018) + Element * (0.10 * swirl.g + 0.75 * vein) + fire * rim * 1.1;
            out_ = mix(world, shell, 0.96);
        } else if (c <= 0.0 && dist < end) {                              // inside: the land
            vec3 from = p - Centre;
            vec2 px = 1.0 / vec2(textureSize(Sampler2, 0));
            vec3 l = p - place(ecran - vec2(px.x, 0.0)), r = place(ecran + vec2(px.x, 0.0)) - p;
            vec3 d = p - place(ecran - vec2(0.0, px.y)), u = place(ecran + vec2(0.0, px.y)) - p;
            vec3 n = normalize(cross(dot(l, l) < dot(r, r) ? l : r, dot(d, d) < dot(u, u) ? d : u) + 1e-9);
            if (dot(n, ray) > 0.0) n = -n;
            float lum = dot(world, vec3(0.30, 0.59, 0.11));
            // what stands: only two colours left, and the light of the dead sun from the side
            vec3 sun = normalize(vec3(Cap.x, 0.42, Cap.y));
            float side = max(dot(n, sun), 0.0);
            vec3 dark = vec3(0.05, 0.02, 0.07), light = vec3(0.95, 0.62, 0.78), haze = vec3(0.26, 0.06, 0.16) + Element * 0.16;
            float low = 0.75;                                             // how thick the haze may be
            if (Genre == 0) { dark = vec3(0.10, 0.09, 0.10); light = vec3(0.98, 0.93, 0.89); haze = vec3(0.74, 0.68, 0.65); low = 0.55; }
            if (Genre == 1) { dark = vec3(0.15, 0.08, 0.30); light = vec3(1.0, 0.84, 0.76); haze = vec3(0.92, 0.66, 0.66); low = 0.65; }
            if (Genre == 2) { dark = vec3(0.05, 0.015, 0.01); light = vec3(1.0, 0.55, 0.28); haze = vec3(0.50, 0.12, 0.03); low = 0.55; }
            if (Genre == 3) { dark = vec3(0.07, 0.05, 0.05); light = vec3(0.92, 0.72, 0.60); haze = vec3(0.30, 0.20, 0.17); low = 0.60; }
            if (Genre == 4) { dark = vec3(0.03, 0.03, 0.12); light = vec3(0.78, 0.76, 1.0); haze = vec3(0.14, 0.08, 0.30); low = 0.40; }
            if (Genre == 5) { dark = vec3(0.26, 0.12, 0.05); light = vec3(1.0, 0.90, 0.68); haze = vec3(1.0, 0.82, 0.54); low = 0.45; }
            if (Genre == 6) { dark = vec3(0.008, 0.004, 0.014); light = vec3(0.46, 0.34, 0.62); haze = vec3(0.015, 0.006, 0.030); low = 0.85; }
            if (Genre == 7) { dark = vec3(0.20, 0.16, 0.34); light = vec3(1.0, 0.90, 0.86); haze = vec3(1.0, 0.78, 0.72); low = 0.50; }
            vec3 land = mix(dark, light, smoothstep(0.02, 0.95, lum)) * (0.45 + 0.75 * side);
            land = mix(land, world * mix(light, vec3(1.0), 0.4), 0.42);
            // what lies flat: a black lake, still enough to hold the sky
            float flat_ = smoothstep(0.80, 0.95, n.y);
            if (flat_ > 0.0 && Genre != 8) {
                land = mix(land, ground(from.xz, ray, world) * (0.75 + 0.35 * smoothstep(0.0, 0.5, lum)), flat_);
            } else if (flat_ > 0.0) {
                vec2 q = from.xz;
                vec3 a1 = grain(q * 0.055 + Temps * vec2(0.010, 0.006)), a2 = grain(q * 0.13 - Temps * vec2(0.008, 0.012));
                vec2 wave = (a1.rg - 0.5) * 0.055 + (a2.gb - 0.5) * 0.025;
                for (int i = 0; i < 3; i++) {                             // rings where souls touch the water
                    float beat = Temps * 0.45 + float(i) * 0.37, id = floor(beat) + float(i) * 17.0;
                    vec2 at = (fract(sin(vec2(id * 12.9, id * 78.2)) * 43758.5) - 0.5) * 26.0;
                    float far = length(q - at), ring = far - 7.0 * fract(beat);
                    wave += normalize(q - at + 1e-4) * 0.16 * sin(ring * 6.0) * exp(-ring * ring * 1.6) * (1.0 - fract(beat));
                }
                vec3 m = normalize(vec3(wave.x, 1.0, wave.y));
                vec3 back = reflect(ray, m);
                back.y = abs(back.y);
                float glance = 0.22 + 0.78 * pow(1.0 - max(dot(m, -ray), 0.0), 3.0);
                // souls swim under it
                vec2 s = q * 0.05 + 0.22 * (grain(q * 0.02 + Temps * 0.004).rg - 0.5);
                float soul = pow(clamp(1.0 - abs(grain(s + vec2(Temps * 0.006, 0.0)).r - 0.52) * 6.0, 0.0, 1.0), 5.0);
                vec3 lake = vec3(0.012, 0.006, 0.022) + world * vec3(0.10, 0.07, 0.13) + Element * soul * 0.65 * (0.55 + 0.45 * sin(Temps * 0.8 + q.x * 0.3));
                land = mix(land, lake + sky(back) * glance, flat_);
            }
            float mist = (1.0 - exp(-dist * 0.045)) * exp(-max(from.y - 0.2, 0.0) * 0.55) * (0.35 + 0.75 * grain(from.xz * 0.03 + Temps * 0.006).r);
            land = mix(land, haze, clamp(mist, 0.0, low));
            float rim = Rayon - length(from);
            land += fire * (exp(-rim * 2.2) * 1.3 + 0.25 * exp(-rim * 0.45));
            out_ = land;
        } else if (c <= 0.0) {                                            // inside: the shell is the sky
            vec3 at = (ray * end - Centre) / Rayon;
            out_ = sky(normalize(mix(ray, at, 0.25)));
            if (at.y < 0.0) out_ = mix(out_, Genre == 8 ? vec3(0.02, 0.008, 0.03) : ground(at.xz * Rayon, ray, vec3(0.3)), smoothstep(0.0, -0.05, at.y));
        }
    }
    if (Nuit > 0.0 && c <= 0.0) {                                         // black ink; what stands is left as a pale shape
        vec2 q = vec2(atan(ray.x, ray.z) * 0.9, ray.y * 1.4);
        vec2 piece = cells(q * 4.0);
        float shut = smoothstep(piece.y * 0.7, piece.y * 0.7 + 0.12, Nuit);
        bool stands = dist < 9.0 && p.y - Centre.y > 0.12;
        float vein = pow(clamp(1.0 - abs(grain(q * 0.25 + Temps * 0.02).r - 0.5) * 6.0, 0.0, 1.0), 6.0);
        vec3 ink = vec3(0.006, 0.003, 0.010) + Element * vein * 0.55 + (stands ? vec3(0.85) * dot(world, vec3(0.30, 0.59, 0.11)) : vec3(0.0));
        ink += fire * smoothstep(0.05, 0.0, piece.x) * (1.0 - Nuit) * 2.0;
        out_ = mix(out_, ink, shut);
    }
    if (depth < 1.0) {                                                    // the wall burns where it meets the land
        float off = abs(length(p - Centre) - Rayon);
        out_ += fire * exp(-off * 5.0) * 1.2;
    }
    fragColor = vec4(mix(world, out_, Force), 1.0);
}
