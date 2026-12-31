#version 150

// The world of the head of the Tang (see GardenSky.java): a night over a sea of poisoned mist, painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a violet night, 1 a green one with a web between its stars

in vec3 direction;
out vec4 fragColor;

const vec3 MOON = vec3(-0.402, 0.549, -0.733);
const float SIZE = 0.150;                                // of the moon, in radians
const vec3 WEAVER = vec3(0.267, 0.773, -0.576);          // the middle of the web

float noise(vec2 p) {
    return textureLod(Sampler0, p, 0.0).r;
}

vec3 hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

vec3 mood(vec3 calm, vec3 angry) {
    return mix(calm, angry, Fury);
}

float stars(vec3 d, float t) {
    vec3 p = d * 64.0;
    vec3 cell = floor(p);
    vec3 own = hash(cell);
    float off = length(fract(p) - 0.2 - 0.6 * hash(cell + 7.0));
    return step(0.84, own.x) * smoothstep(0.16, 0.0, off) * (0.6 + 0.4 * sin(t * 1.1 + own.y * 40.0)) * (0.4 + own.z);
}

// threads from the middle, and between them others that sag towards it
float web(vec3 d, float t) {
    vec3 side = normalize(cross(WEAVER, vec3(0.0, 1.0, 0.0)));
    vec3 over = cross(side, WEAVER);
    float off = acos(clamp(dot(d, WEAVER), -1.0, 1.0));
    float angle = atan(dot(d, over), dot(d, side));
    const float RAYS = 13.0;
    float turn = angle / 6.2831853 * RAYS + 0.35 * sin(floor(off * 3.0) * 0.0 + 1.0);
    float near = abs(fract(turn) - 0.5);                 // 0.5 on a ray, 0 between two
    float spun = smoothstep(1.35, 0.0, off - 1.35 * Fury);
    float ray = smoothstep(0.010, 0.002, (0.5 - near) / RAYS * 6.2831853 * sin(off));
    float sag = off * (1.0 + 0.16 * (0.25 - near * near) * 4.0);
    float ring = sag * 9.0 + 0.5 * hash(vec3(floor(turn), 3.0, 1.0)).x * 0.35;
    float circle = smoothstep(0.075, 0.02, abs(fract(ring) - 0.5)) * step(0.5, ring);
    float shines = 0.55 + 0.45 * sin(off * 14.0 - t * 2.0);
    return (ray + circle * 0.8) * shines * spun * smoothstep(0.0, 0.25, Fury) * smoothstep(1.5, 1.0, off);
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    float high = clamp(d.y, 0.0, 1.0);
    float off = acos(clamp(dot(d, MOON), -1.0, 1.0));
    vec3 light = mood(vec3(0.88, 0.80, 1.00), vec3(0.66, 1.00, 0.74));
    vec3 far = mood(vec3(0.210, 0.120, 0.330), vec3(0.055, 0.215, 0.135));
    vec3 c = mix(far, mood(vec3(0.030, 0.020, 0.085), vec3(0.012, 0.030, 0.045)), smoothstep(0.0, 0.62, high));
    c += light * stars(d, t) * smoothstep(0.05, 0.35, high) * smoothstep(SIZE, SIZE * 2.4, off);
    c += light * (0.26 * exp(-off * 4.5) + 0.08 * exp(-off * 1.6));

    // a thin moon, the rest of it barely seen
    vec3 side = normalize(cross(MOON, vec3(0.0, 1.0, 0.0)));
    vec2 on = vec2(dot(d, side), dot(d, cross(side, MOON))) / SIZE;
    float disc = smoothstep(1.0, 0.97, off / SIZE);
    float shade = smoothstep(0.88, 1.02, length(on - vec2(0.42, 0.26)));
    float seas = noise(on * 0.10 + 0.31) * 0.6 + noise(on * 0.27 + 0.63) * 0.4;
    vec3 face = mix(far * 0.55, light * (1.25 - 0.35 * smoothstep(0.42, 0.66, seas)), shade);
    c = mix(c, face, disc);
    c += light * web(d, t) * 0.75 * (1.0 - 0.6 * disc);

    // long veils of violet and green, high over the garden
    vec2 p = d.xz / (max(d.y, 0.0) + 0.24);
    float veil = noise(vec2(p.x * 0.11 + t * 0.0016, p.y * 0.23)) * 0.6 + noise(vec2(p.x * 0.27 - t * 0.0012, p.y * 0.51 + 0.4)) * 0.4;
    vec3 poison = mix(vec3(0.42, 0.20, 0.62), vec3(0.12, 0.52, 0.30), smoothstep(0.35, 0.65, noise(p * 0.05 + 0.2) * (1.0 - Fury) + Fury * 0.7));
    c = mix(c, poison * 0.62, smoothstep(0.48, 0.82, veil) * smoothstep(0.02, 0.25, d.y) * 0.55);

    // under it, the mist: the same colours, thicker
    vec2 q = d.xz / (max(-d.y, 0.0) + 0.16);
    float roll = noise(q * 0.09 + vec2(t * 0.0022, 0.0)) * 0.6 + noise(q * 0.21 - vec2(0.0, t * 0.0030)) * 0.4;
    vec3 sea = mix(far * 0.75, poison * 0.75 + 0.05, smoothstep(0.35, 0.75, roll));
    c = mix(mix(sea, far, exp(d.y * 14.0)), c, smoothstep(-0.03, 0.05, d.y));
    fragColor = vec4(c, 1.0);
}
