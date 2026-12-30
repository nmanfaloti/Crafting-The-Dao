#version 150

// The world of the head of Shaolin (see TempleSky.java): a golden sun over a sea of clouds, painted by the direction of
// the view. The sea is drawn again as a flat sheet once the temple is there, by the same rule: both are the same picture.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a golden morning, 1 a wheel of fire
uniform float Above;                                     // height of the eyes over the clouds, in blocks
uniform vec2 Drift;                                      // where the eyes are, in blocks
uniform float Gloom;                                     // how far everything is darkened, towards Dark
uniform vec3 Dark;
uniform float Veil;                                      // 0 the whole picture, 1 only the crests of a thin layer

in vec3 direction;
out vec4 fragColor;

const vec3 SUN = vec3(0.0, 0.30, -0.954);

float noise(vec2 p) {
    return texture(Sampler0, p).r;
}

// Round the horizon: the turn must hold a whole number of times in the picture, or it would show where it closes.
float ring(float x, float y) {
    return textureLod(Sampler0, vec2(x, y), 0.0).r;
}

float billows(vec2 p, float t) {
    vec2 wind = vec2(t * 0.0016, t * 0.0007);
    float n = noise(p * 0.0011 + wind) * 0.50 + noise(p * 0.0031 - wind * 0.7 + 0.3) * 0.30 + noise(p * 0.0085 + wind * 1.6 + 0.7) * 0.20;
    return smoothstep(0.28, 0.72, n);
}

vec3 mood(vec3 calm, vec3 angry) {
    return mix(calm, angry, Fury);
}

// The wheel of the law round the sun: a rim, eight spokes and their ends. It turns.
float wheel(vec3 d, float t) {
    vec3 side = normalize(cross(vec3(0.0, 1.0, 0.0), SUN));
    vec2 p = vec2(dot(d, side), dot(d, cross(SUN, side))) / max(dot(d, SUN), 0.05);
    if (dot(d, SUN) < 0.1) {
        return 0.0;
    }
    float far = length(p);
    float turn = atan(p.y, p.x) + t * 0.012;
    float spoke = abs(sin(turn * 4.0)) / 4.0 * far;
    float rim = smoothstep(0.014, 0.004, abs(far - 0.40)) + smoothstep(0.008, 0.002, abs(far - 0.355)) + smoothstep(0.008, 0.002, abs(far - 0.13));
    float spokes = smoothstep(0.010, 0.003, spoke) * step(0.13, far) * step(far, 0.47);
    float beads = smoothstep(0.024, 0.012, length(vec2(far - 0.47, spoke)));
    float glow = 0.25 * exp(-abs(far - 0.40) * 14.0);
    return clamp(rim + spokes + beads, 0.0, 1.0) * (0.75 + 0.25 * sin(turn * 8.0 + t * 0.2)) + glow;
}

vec3 heaven(vec3 d) {
    float high = clamp(d.y, 0.0, 1.0);
    float sun = max(dot(d, SUN), 0.0);
    vec3 c = mix(mood(vec3(1.00, 0.80, 0.46), vec3(0.98, 0.34, 0.08)), mood(vec3(0.95, 0.72, 0.45), vec3(0.52, 0.07, 0.04)), smoothstep(0.0, 0.28, high));
    c = mix(c, mood(vec3(0.36, 0.55, 0.72), vec3(0.13, 0.015, 0.03)), smoothstep(0.18, 0.95, high));
    // rays, still, all round it
    vec3 side = normalize(cross(vec3(0.0, 1.0, 0.0), SUN));
    float turn = atan(dot(d, cross(SUN, side)), dot(d, side)) / 6.2831853;
    float rays = ring(turn * 6.0, 0.21) * 0.6 + ring(turn * 17.0, 0.77) * 0.4;
    c += mood(vec3(0.40, 0.26, 0.06), vec3(0.55, 0.16, 0.02)) * pow(sun, 5.0) * (0.45 + 1.1 * smoothstep(0.35, 0.70, rays));
    c = mix(c, mood(vec3(1.0, 0.97, 0.82), vec3(1.0, 0.72, 0.34)), smoothstep(0.9930, 0.9950, sun) + 0.6 * pow(sun, 130.0));
    return c;
}

// Long torn clouds, high above.
vec3 streaks(vec3 c, vec3 d, float t) {
    if (d.y < 0.03) {
        return c;
    }
    vec2 p = d.xz / (d.y + 0.18);
    float n = noise(vec2(p.x * 0.09 + t * 0.0012, p.y * 0.34)) * 0.6 + noise(vec2(p.x * 0.23 + 0.4, p.y * 0.71 - t * 0.001)) * 0.4;
    float shown = smoothstep(0.50, 0.78, n) * smoothstep(0.03, 0.25, d.y) * 0.75;
    return mix(c, mood(vec3(1.0, 0.93, 0.74), vec3(0.86, 0.22, 0.06)), shown);
}

// Other temples far away, whose towers come out of the clouds: each a pile of roofs, one smaller than the other.
vec3 towers(vec3 c, vec3 d) {
    float around = atan(d.z, d.x) / 6.2831853;
    for (int i = 0; i < 2; i++) {
        float far = 1.0 - float(i);
        float many = 13.0 + 8.0 * far;
        float cell = floor(around * many + 0.5 * far);
        float chance = fract(sin((mod(cell, many) + 41.0 * far) * 91.7) * 4375.5);
        if (chance < 0.35) {
            continue;
        }
        float top = (0.10 + 0.13 * fract(chance * 7.3)) * (1.0 - 0.45 * far);
        float x = abs(fract(around * many + 0.5 * far) - 0.5) / many * 6.2831853;
        float high = d.y / top;
        float tiers = 3.0 + floor(fract(chance * 13.7) * 3.0);
        float in_ = fract(high * tiers);
        // under each roof the wall, then the eaves that come out and go up at their ends
        float wide = top * 0.30 * (1.0 - 0.62 * floor(high * tiers) / tiers) * (in_ < 0.55 ? 0.62 : mix(1.15, 0.62, sqrt((in_ - 0.55) / 0.45)));
        float inside = high < 1.0 ? smoothstep(0.0012, -0.0012, x - wide) : smoothstep(0.0012, -0.0004, x - 0.004 * top / 0.15) * step(high, 1.22);
        vec3 stone = mix(mood(vec3(0.98, 0.80, 0.52), vec3(0.80, 0.24, 0.08)), mood(vec3(0.62, 0.40, 0.26), vec3(0.26, 0.04, 0.04)), 0.75 - 0.35 * far);
        stone += in_ > 0.55 && high < 1.0 ? mood(vec3(0.16, 0.11, 0.02), vec3(0.14, 0.05, 0.0)) : vec3(0.0);
        c = mix(c, mix(mood(vec3(1.0, 0.86, 0.60), vec3(0.80, 0.26, 0.09)), stone, smoothstep(0.0, 0.07, d.y)), inside);
    }
    return c;
}

vec4 sea(vec3 d, float t) {
    float far = Above / max(-d.y, 0.0012);
    vec2 p = d.xz * far + Drift;
    float n = billows(p, t);
    float lit = clamp(0.5 + 2.6 * (n - billows(p + SUN.xz * 26.0, t)), 0.0, 1.0);        // towards the sun, or in the shade of another
    vec3 shade = mood(vec3(0.80, 0.62, 0.50), vec3(0.28, 0.05, 0.04));
    vec3 light = mood(vec3(1.00, 0.93, 0.76), vec3(0.96, 0.36, 0.12));
    vec3 c = mix(shade, light, 0.25 + 0.45 * n + 0.45 * (lit - 0.3));
    c = mix(c, heaven(vec3(d.x, 0.015, d.z)) * 1.02, 1.0 - exp(-far / 900.0));
    float edge = length(d.xz) * far;
    float alpha = Veil < 0.5 ? 1.0 : smoothstep(0.42, 0.95, n) * 0.75 * (1.0 - smoothstep(90.0, 210.0, edge));
    return vec4(c, alpha);
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    if (d.y < 0.0) {
        fragColor = sea(d, t);
        fragColor.rgb = mix(fragColor.rgb, Dark, Gloom);
        return;
    }
    vec3 c = streaks(heaven(d), d, t);
    c += vec3(1.0, 0.62, 0.20) * wheel(d, t) * Fury;
    c = towers(c, d);
    // the clouds rise over the horizon here and there
    float bank = 0.022 * ring(atan(d.z, d.x) / 6.2831853 * 7.0, 0.35 + t * 0.0004);
    c = mix(sea(vec3(d.x, -0.004, d.z), t).rgb, c, smoothstep(bank * 0.4, bank + 0.012, d.y));
    fragColor = vec4(c, 1.0);
}
