#version 150

// The world of the head of Mount Hua (see PlumSky.java): a sky of morning over a sea of clouds, painted by the direction of
// the view. The sea is drawn again as a flat sheet once the mountain is there, by the same rule: both are the same picture.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a morning of spring, 1 a red sky
uniform float Above;                                     // height of the eyes over the clouds, in blocks
uniform vec2 Drift;                                      // where the eyes are, in blocks
uniform float Gloom;                                     // how far everything is darkened, towards Dark
uniform vec3 Dark;
uniform float Veil;                                      // 0 the whole picture, 1 only the crests of a thin layer

in vec3 direction;
out vec4 fragColor;

const vec3 SUN = vec3(0.309, 0.216, -0.926);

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

vec3 heaven(vec3 d) {
    float high = clamp(d.y, 0.0, 1.0);
    float sun = max(dot(d, SUN), 0.0);
    vec3 c = mix(mood(vec3(1.00, 0.76, 0.81), vec3(0.93, 0.20, 0.16)), mood(vec3(0.66, 0.74, 0.96), vec3(0.42, 0.04, 0.10)), smoothstep(0.0, 0.30, high));
    c = mix(c, mood(vec3(0.27, 0.49, 0.86), vec3(0.10, 0.01, 0.05)), smoothstep(0.22, 0.95, high));
    c += mood(vec3(0.42, 0.26, 0.12), vec3(0.55, 0.10, 0.02)) * pow(sun, 6.0) * 0.8;
    c = mix(c, mood(vec3(1.0, 0.97, 0.88), vec3(1.0, 0.55, 0.30)), smoothstep(0.9975, 0.9988, sun) + 0.55 * pow(sun, 220.0));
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
    return mix(c, mood(vec3(1.0, 0.90, 0.93), vec3(0.72, 0.10, 0.12)), shown);
}

// The other peaks, that come out of the clouds far away.
vec3 peaks(vec3 c, vec3 d) {
    float around = atan(d.z, d.x) / 6.2831853;
    for (int i = 0; i < 3; i++) {
        float far = float(i);
        float many = 3.0 - far;
        float crest = ring(around * max(1.0, many - 1.0) + far * 0.37, 0.13 + far * 0.21);
        float teeth = ring(around * (many * 4.0), 0.6 + far * 0.13) * 0.30 + ring(around * (many * 12.0), 0.9) * 0.10;
        float top = (smoothstep(0.42, 0.75, crest) * 0.30 + 0.05) * (0.55 + teeth) * (0.6 + 0.35 * (2.0 - far) * 0.6) - 0.015;
        float inside = smoothstep(top + 0.002, top - 0.002, d.y);
        vec3 stone = mix(mood(vec3(0.98, 0.79, 0.86), vec3(0.72, 0.13, 0.13)), mood(vec3(0.42, 0.45, 0.68), vec3(0.20, 0.02, 0.06)), 0.28 + 0.24 * (2.0 - far) * 0.5);
        stone += 0.10 * (ring(around * (many * 7.0), d.y * 3.0) - 0.4);
        vec3 foot = mood(vec3(1.0, 0.86, 0.89), vec3(0.60, 0.10, 0.12));
        c = mix(c, mix(foot, stone, smoothstep(0.0, 0.085, d.y)), inside);
    }
    return c;
}

vec4 sea(vec3 d, float t) {
    float far = Above / max(-d.y, 0.0012);
    vec2 p = d.xz * far + Drift;
    float n = billows(p, t);
    float lit = clamp(0.5 + 2.6 * (n - billows(p + SUN.xz * 26.0, t)), 0.0, 1.0);        // towards the sun, or in the shade of another
    vec3 shade = mood(vec3(0.72, 0.70, 0.90), vec3(0.24, 0.03, 0.08));
    vec3 light = mood(vec3(1.00, 0.93, 0.94), vec3(0.86, 0.22, 0.18));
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
    vec3 c = peaks(streaks(heaven(d), d, t), d);
    // the clouds rise over the horizon here and there
    float bank = 0.022 * ring(atan(d.z, d.x) / 6.2831853 * 7.0, 0.35 + t * 0.0004);
    c = mix(sea(vec3(d.x, -0.004, d.z), t).rgb, c, smoothstep(bank * 0.4, bank + 0.012, d.y));
    fragColor = vec4(c, 1.0);
}
