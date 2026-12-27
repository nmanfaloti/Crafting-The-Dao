#version 150

// The world of the head of the Peng (see BambooSky.java): a night of full moon, painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a silver moon, 1 an amber one

in vec3 direction;
out vec4 fragColor;

const vec3 MOON = vec3(0.262, 0.642, -0.720);
const float SIZE = 0.165;                                // of the moon, in radians

float noise(vec2 p) {
    return texture(Sampler0, p).r;
}

float smoothNoise(vec2 p) {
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
    vec3 p = d * 70.0;
    vec3 cell = floor(p);
    vec3 own = hash(cell);
    float off = length(fract(p) - 0.2 - 0.6 * hash(cell + 7.0));
    return step(0.86, own.x) * smoothstep(0.15, 0.0, off) * (0.55 + 0.45 * sin(t * 1.3 + own.y * 40.0)) * (0.4 + own.z);
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    float high = clamp(d.y, 0.0, 1.0);
    float off = acos(clamp(dot(d, MOON), -1.0, 1.0));
    vec3 light = mood(vec3(0.80, 0.90, 1.00), vec3(1.00, 0.62, 0.22));
    vec3 c = mix(mood(vec3(0.085, 0.150, 0.230), vec3(0.200, 0.090, 0.040)), mood(vec3(0.018, 0.035, 0.090), vec3(0.050, 0.018, 0.020)), smoothstep(0.0, 0.6, high));
    c += light * stars(d, t) * smoothstep(0.05, 0.35, high) * smoothstep(SIZE, SIZE * 3.0, off);
    c += light * (0.34 * exp(-off * 4.5) + 0.10 * exp(-off * 1.7));

    // the moon, with its seas; its pupil opens as the anger comes
    vec3 side = normalize(cross(MOON, vec3(0.0, 1.0, 0.0)));
    vec2 on = vec2(dot(d, side), dot(d, cross(side, MOON))) / SIZE;
    float disc = smoothstep(1.0, 0.975, off / SIZE);
    float seas = smoothNoise(on * 0.10 + 0.31) * 0.6 + smoothNoise(on * 0.27 + 0.63) * 0.4;
    vec3 face = light * (1.10 - 0.42 * smoothstep(0.42, 0.66, seas) - 0.14 * dot(on, on));
    float pupil = smoothstep(0.03, -0.03, abs(on.x) - 0.17 * Fury * sqrt(max(0.0, 1.0 - on.y * on.y * 1.25)));
    face = mix(face, vec3(0.05, 0.01, 0.01), pupil * smoothstep(0.25, 0.8, Fury));
    c = mix(c, face, disc);

    // thin clouds that pass over it
    vec2 p = d.xz / (max(d.y, 0.0) + 0.22);
    float cloud = noise(vec2(p.x * 0.10 + t * 0.0020, p.y * 0.26)) * 0.6 + noise(vec2(p.x * 0.29 - t * 0.0012, p.y * 0.55 + 0.4)) * 0.4;
    float veil = smoothstep(0.50, 0.80, cloud) * smoothstep(0.02, 0.22, d.y) * 0.62;
    c = mix(c, mood(vec3(0.10, 0.15, 0.24), vec3(0.17, 0.08, 0.06)) + light * 0.42 * exp(-off * 4.5), veil);
    fragColor = vec4(mix(mood(vec3(0.050, 0.090, 0.130), vec3(0.120, 0.050, 0.030)), c, smoothstep(-0.05, 0.04, d.y)), 1.0);
}
