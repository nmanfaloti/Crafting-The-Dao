#version 150

// The world of the lord of the tide (see MoonSky.java): one moon, far too large, in a deep night. Painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a quiet night, 1 the moon is upon the sea

in vec3 direction;
out vec4 fragColor;

float noise(vec2 p) {
    return textureLod(Sampler0, p, 0.0).r;
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    float high = clamp(d.y, 0.0, 1.0);
    vec3 low = mix(vec3(0.10, 0.17, 0.36), vec3(0.16, 0.26, 0.52), Fury);
    vec3 c = mix(low, vec3(0.012, 0.020, 0.065), smoothstep(0.0, 0.55, high));

    // small stars
    vec2 q = vec2(atan(d.x, -d.z) * 26.0, d.y * 30.0);
    vec2 cell = floor(q);
    vec2 in_cell = fract(q) - 0.5 - 0.3 * (vec2(hash(cell), hash(cell + 7.0)) - 0.5);
    float lit = step(0.80, hash(cell + 3.0)) * smoothstep(0.07, 0.0, length(in_cell)) * (0.6 + 0.4 * sin(t * 2.0 + hash(cell) * 40.0));
    c += vec3(0.70, 0.80, 1.0) * lit * smoothstep(0.05, 0.35, high) * 0.8;

    // the moon: seas, one edge brighter, a wide halo
    float up = mix(0.42, 0.27, Fury);
    float size = mix(0.27, 0.43, Fury);
    vec3 heart = normalize(vec3(0.0, up, -1.0));
    vec3 side = normalize(cross(heart, vec3(0.0, 1.0, 0.0)));
    vec3 over = cross(side, heart);
    vec2 p = vec2(dot(d, side), dot(d, over)) / max(dot(d, heart), 0.05);
    float far = length(p) / size;
    float before = step(0.0, dot(d, heart));
    c += vec3(0.38, 0.55, 1.0) * (exp(-2.2 * max(far - 1.0, 0.0)) * 0.42 + exp(-0.8 * max(far - 1.0, 0.0)) * 0.12) * before;
    vec2 m = p / size;
    float bulge = sqrt(max(1.0 - far * far, 0.0));
    vec2 s = m / (0.65 + 0.35 * bulge);
    float seas = noise(s * 0.085 + 0.21) * 0.6 + noise(s * 0.19 + 0.47) * 0.4;
    float pits = noise(s * 0.55 + 0.13);
    vec3 face = mix(vec3(0.97, 0.98, 1.0), vec3(0.62, 0.72, 0.92), smoothstep(0.44, 0.58, seas));
    face *= 0.90 + 0.16 * smoothstep(0.35, 0.65, pits);
    face *= 0.80 + 0.28 * bulge;
    c = mix(c, face, smoothstep(1.006, 0.994, far) * before);

    // long clouds, thin as brush strokes, some before the moon
    // as a sheet high over the sea, longer one way: they come together near the horizon, and nothing is torn overhead
    vec2 sheet = d.xz / (max(d.y, 0.0) + 0.16);
    float band = noise(vec2(sheet.x * 0.030 + t * 0.0006, sheet.y * 0.085 + 0.3)) * 0.65 + noise(vec2(sheet.x * 0.075 - t * 0.0005, sheet.y * 0.17)) * 0.35;
    float cloud = smoothstep(0.54, 0.72, band) * smoothstep(0.02, 0.22, d.y) * (0.75 - 0.35 * Fury);
    c = mix(c, mix(vec3(0.10, 0.15, 0.31), vec3(0.42, 0.54, 0.86), exp(-1.1 * max(far - 0.6, 0.0)) * before), cloud * 0.85);

    // under the horizon only the mist of the sea is ever seen
    c = mix(c, low * 0.9, smoothstep(0.035, -0.01, d.y));
    fragColor = vec4(c, 1.0);
}
