#version 150

// The world of the head of the Yang (see SunsetSky.java): a sun as wide as a hill goes down behind an army without a man that stands on
// the horizon. All of it is painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a golden evening, 1 a sky that bleeds

in vec3 direction;
out vec4 fragColor;

const vec3 SUN = vec3(0.0, 0.115, -0.9934);
const float WIDE = 0.185;                                // of the sun, as an angle

float noise(vec2 p) {
    return texture(Sampler0, p).r;
}

// Round the horizon: the turn must hold a whole number of times in the picture, or it would show where it closes.
float ring(float x, float y) {
    return textureLod(Sampler0, vec2(x, y), 0.0).r;
}

float chance(float cell, float seed) {
    return fract(sin(cell * 91.7 + seed * 47.3) * 4375.5);
}

vec3 mood(vec3 calm, vec3 angry) {
    return mix(calm, angry, Fury);
}

vec3 heaven(vec3 d) {
    float high = clamp(d.y, 0.0, 1.0);
    float sun = max(dot(d, SUN), 0.0);
    vec3 c = mix(mood(vec3(1.00, 0.56, 0.22), vec3(0.92, 0.17, 0.06)), mood(vec3(0.88, 0.30, 0.20), vec3(0.46, 0.035, 0.05)), smoothstep(0.0, 0.26, high));
    c = mix(c, mood(vec3(0.36, 0.16, 0.30), vec3(0.13, 0.008, 0.03)), smoothstep(0.16, 0.62, high));
    c = mix(c, mood(vec3(0.10, 0.08, 0.20), vec3(0.03, 0.0, 0.012)), smoothstep(0.50, 1.0, high));
    // away from the sun the evening is already there
    c *= mix(vec3(0.62, 0.60, 0.78), vec3(1.0), smoothstep(-0.9, 0.6, dot(normalize(d.xz + 1e-5), vec2(0.0, -1.0))));
    c += mood(vec3(0.42, 0.20, 0.03), vec3(0.50, 0.05, 0.01)) * pow(sun, 6.0);
    c += mood(vec3(0.55, 0.32, 0.08), vec3(0.65, 0.10, 0.02)) * pow(sun, 40.0);
    // long rays, that turn slowly when it is angry
    vec3 side = normalize(cross(vec3(0.0, 1.0, 0.0), SUN));
    float turn = atan(dot(d, cross(SUN, side)), dot(d, side)) / 6.2831853;
    float t = GameTime * 1200.0;
    float rays = ring(turn * 5.0 + t * 0.0006 * Fury, 0.31) * 0.6 + ring(turn * 13.0 - t * 0.0009 * Fury, 0.67) * 0.4;
    c += mood(vec3(0.34, 0.15, 0.03), vec3(0.60, 0.07, 0.02)) * pow(sun, 3.0) * smoothstep(0.45, 0.72, rays) * 0.8;
    return c;
}

vec3 disc(vec3 c, vec3 d, float t) {
    float far = acos(clamp(dot(d, SUN), -1.0, 1.0));
    float in_ = smoothstep(WIDE + 0.0025, WIDE - 0.0025, far);
    float low = clamp((d.y - SUN.y) / WIDE * 0.5 + 0.5, 0.0, 1.0);
    vec3 fire = mix(mood(vec3(1.0, 0.36, 0.12), vec3(0.72, 0.02, 0.02)), mood(vec3(1.0, 0.86, 0.48), vec3(1.0, 0.22, 0.08)), low);
    // thin clouds that cross it
    float bar = noise(vec2(d.x * 0.22 + t * 0.0006, d.y * 3.1)) * smoothstep(1.0, 0.1, low);
    fire = mix(fire, mood(vec3(0.86, 0.24, 0.12), vec3(0.32, 0.01, 0.02)), smoothstep(0.46, 0.60, bar) * 0.8);
    c += mood(vec3(1.0, 0.50, 0.16), vec3(0.95, 0.08, 0.03)) * 0.55 * exp(-max(far - WIDE, 0.0) * 14.0) * (1.0 - in_);
    return mix(c, fire, in_);
}

// Long torn clouds: dark, with their belly on fire on the side of the sun.
vec3 clouds(vec3 c, vec3 d, float t) {
    if (d.y < 0.02) {
        return c;
    }
    vec2 p = d.xz / (d.y + 0.14);
    vec2 wind = vec2(t * 0.0011, 0.0);
    vec2 a = vec2(p.x * 0.075, p.y * 0.25) + wind;
    float n = noise(a) * 0.62 + noise(a * 2.7 + 0.31) * 0.38;
    float before = noise(a + vec2(0.0, -0.014)) * 0.62 + noise((a + vec2(0.0, -0.014)) * 2.7 + 0.31) * 0.38;
    float shown = smoothstep(0.47, 0.70, n) * smoothstep(0.02, 0.20, d.y);
    float lit = clamp(0.35 + 7.0 * (n - before), 0.0, 1.0) * smoothstep(-0.7, 0.8, dot(normalize(d.xz), vec2(0.0, -1.0)));
    vec3 body = mood(vec3(0.38, 0.13, 0.20), vec3(0.12, 0.005, 0.02));
    vec3 fire = mood(vec3(1.0, 0.55, 0.25), vec3(0.95, 0.12, 0.04));
    return mix(c, mix(body, fire, lit), shown * 0.88);
}

// What stands on the hills: ranks of spears, and a banner over them here and there.
float army(float around, float high, float many, float tall, float seed) {
    float cell = floor(around * many);
    float x = (fract(around * many) - 0.5) / many * 6.2831853;
    float some = chance(mod(cell, many), seed);
    float here = step(0.35, ring(around * 9.0, seed * 0.13));                // they stand in companies
    float top = tall * (0.72 + 0.28 * some);
    float thin = 0.00055;
    float shaft = smoothstep(thin * 1.6, thin * 0.6, abs(x + (some - 0.5) * 0.22 * high)) * step(high, top) * here;
    float leaf = smoothstep(0.0, 0.0006, 0.0013 * (1.0 - abs(high - top * 0.95) / (tall * 0.09)) - abs(x + (some - 0.5) * 0.22 * high)) * here;
    return max(shaft, leaf);
}

float standards(float around, float high, float t) {
    float many = 41.0;
    float cell = floor(around * many);
    float some = chance(mod(cell, many), 3.0);
    if (some < 0.35) {
        return 0.0;
    }
    float x = (fract(around * many) - 0.25) / many * 6.2831853;
    float top = 0.034 + 0.030 * some;
    float pole = smoothstep(0.0013, 0.0005, abs(x)) * step(high, top + 0.006);
    float long_ = 0.018 + 0.020 * some;
    float wave = 0.0022 * sin(x * 260.0 - t * 0.35 + some * 9.0) * clamp(x / 0.02, 0.0, 1.0);
    float cloth = step(0.0, x) * step(x, long_ * (1.0 - 0.35 * (1.0 - abs(2.0 * (top - high + wave) / 0.016 - 1.0)))) * smoothstep(0.0, 0.0008, top - high + wave) * smoothstep(0.0, 0.0008, high - top + 0.016 - wave);
    return max(pole, cloth);
}

vec3 hills(vec3 c, vec3 d, float t) {
    float around = atan(d.z, d.x) / 6.2831853 + 0.5;
    for (int i = 0; i < 3; i++) {
        float far = 1.0 - float(i) * 0.5;                                     // 1 the farthest
        float line = (0.020 + 0.035 * far) * (0.35 + 0.9 * ring(around * (3.0 + 2.0 * float(i)), 0.17 + 0.29 * float(i))) + 0.012 * far;
        float high = d.y - line;
        float solid = smoothstep(0.0012, -0.0006, high);
        if (i == 1) {
            solid = max(solid, army(around, high, 620.0, 0.021, 1.0));
        } else if (i == 2) {
            solid = max(solid, max(army(around, high, 380.0, 0.032, 2.0), standards(around, high, t)));
        }
        vec3 shade = mix(mood(vec3(0.20, 0.065, 0.085), vec3(0.07, 0.004, 0.012)), mood(vec3(0.74, 0.30, 0.20), vec3(0.46, 0.045, 0.035)), 0.12 + 0.68 * far);
        // the evening lies in the hollows
        shade = mix(mood(vec3(0.92, 0.46, 0.24), vec3(0.62, 0.09, 0.04)), shade, smoothstep(-0.010, 0.030, d.y) * 0.5 + 0.5);
        c = mix(c, shade, solid);
    }
    return c;
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    vec3 c = hills(clouds(disc(heaven(d), d, t), d, t), d, t);
    // under the horizon the plain goes on, as red as the evening
    vec3 plain = mix(mood(vec3(0.62, 0.32, 0.15), vec3(0.30, 0.04, 0.03)), mood(vec3(0.24, 0.13, 0.08), vec3(0.09, 0.012, 0.012)), smoothstep(0.0, 0.35, -d.y));
    c = mix(c, plain, smoothstep(0.004, -0.004, d.y));
    fragColor = vec4(c, 1.0);
}
