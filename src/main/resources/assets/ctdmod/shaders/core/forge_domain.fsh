#version 150
// The domain of the demon sword, painted over the finished picture of the world: from the depth of each pixel comes its place,
// and what lies in the sphere takes its look.
uniform sampler2D Sampler0;                              // noise: masses, buds, detail
uniform sampler2D Sampler1;                              // the world, its colours
uniform sampler2D Sampler2;                              // its depth
uniform mat4 Retour;                                     // from the screen to the world, seen from the camera
uniform vec3 Centre;                                     // of the sphere, seen from the camera
uniform float Rayon;
uniform float Nuit;                                      // 1 while the barrier closes: all is black inside, then the domain breaks through
uniform float Temps;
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

// Round the way its owner looked: x the distance, y the angle in turns, z how much it is ahead.
vec3 round_(vec3 d, float height) {
    vec3 sun = normalize(vec3(Cap.x, height, Cap.y));
    vec3 right = normalize(cross(sun, vec3(0.0, 1.0, 0.0))), top = cross(right, sun);
    vec2 q = vec2(dot(d, right), dot(d, top)) / max(dot(d, sun), 0.05);
    return vec3(length(q), atan(q.y, q.x) / 6.2832, smoothstep(0.0, 0.25, dot(d, sun)));
}

// Giant blades stuck in the horizon.
float graves(float a, float y, float many, float seed) {
    float cell = a * many + seed, id = hash(vec2(floor(cell), seed));
    float x = fract(cell) - 0.5 + (id - 0.5) * y * 1.6, tall = 0.10 + 0.34 * id * id;
    float blade = step(y, tall) * step(abs(x), 0.11 * min(1.0, (tall - y) * 14.0));
    float guard_ = step(abs(y - tall * 0.30), 0.006) * step(abs(x), 0.26);
    return max(blade, guard_) * step(0.35, id);
}

vec3 sky(vec3 d) {
    float up = max(d.y, 0.0);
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

// The look of what lies flat, ash and ink; q from the centre of the domain.
vec3 ground(vec2 q) {
    vec3 n = grain(q * 0.06), fine = grain(q * 0.31);
    vec3 ash = mix(vec3(0.38, 0.35, 0.35), vec3(0.72, 0.67, 0.64), n.r) * (0.78 + 0.35 * fine.b);
    vec2 c = cells(q * 0.42 + 0.3 * n.rg);
    ash *= 1.0 - 0.75 * smoothstep(0.07, 0.0, c.x);
    return ash + vec3(0.75, 0.05, 0.03) * smoothstep(0.035, 0.0, c.x) * smoothstep(0.45, 0.7, n.g) * (0.7 + 0.3 * sin(Temps * 1.5 + q.x));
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
            vec3 dark = vec3(0.10, 0.09, 0.10), light = vec3(0.98, 0.93, 0.89), haze = vec3(0.74, 0.68, 0.65);
            vec3 land = mix(dark, light, smoothstep(0.02, 0.95, lum)) * (0.45 + 0.75 * side);
            land = mix(land, world * mix(light, vec3(1.0), 0.4), 0.42);
            float flat_ = smoothstep(0.80, 0.95, n.y);
            land = mix(land, ground(from.xz) * (0.75 + 0.35 * smoothstep(0.0, 0.5, lum)), flat_);
            float mist = (1.0 - exp(-dist * 0.045)) * exp(-max(from.y - 0.2, 0.0) * 0.55) * (0.35 + 0.75 * grain(from.xz * 0.03 + Temps * 0.006).r);
            land = mix(land, haze, clamp(mist, 0.0, 0.55));
            float rim = Rayon - length(from);
            land += fire * (exp(-rim * 2.2) * 1.3 + 0.25 * exp(-rim * 0.45));
            out_ = land;
        } else if (c <= 0.0) {                                            // inside: the shell is the sky
            vec3 at = (ray * end - Centre) / Rayon;
            out_ = sky(normalize(mix(ray, at, 0.25)));
            if (at.y < 0.0) out_ = mix(out_, ground(at.xz * Rayon), smoothstep(0.0, -0.05, at.y));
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
