#version 150

// The world of the head of Wudang (see InkSky.java): mountains painted with a wet brush, by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 ink on paper, 1 the paper is black and the ink white

in vec3 direction;
out vec4 fragColor;

const float TURN = 6.2831853;
const vec3 RING = vec3(0.0, 0.503, -0.864);              // where the great circle is
const float SIZE = 0.30;                                 // its radius, in radians

float noise(vec2 p) {
    return textureLod(Sampler0, p, 0.0).r;
}

// How dark a range of mountains is there. a: round the world, 0 to 1; high: that of the view; the ink is wet at their tops and fades to mist under them.
float range(float a, float high, float seed, float low, float tall, float dark, float mist) {
    float ridge = 0.62 * noise(vec2(a * 2.0, seed)) + 0.26 * noise(vec2(a * 6.0, seed + 0.31)) + 0.12 * noise(vec2(a * 17.0, seed + 0.67));
    float peak = low + tall * smoothstep(0.30, 0.75, ridge);
    float under = peak - high;
    // folds of the rock: dry strokes that go down from the top
    float strokes = noise(vec2(a * 31.0 + 0.6 * under, high * 1.1 + seed)) * 0.6 + noise(vec2(a * 9.0 - 1.4 * under, high * 2.3 + seed)) * 0.4;
    float body = smoothstep(-0.0015, 0.0035, under);
    float wet = exp(-under / mist) * (0.72 + 0.55 * smoothstep(0.40, 0.66, strokes));
    return body * clamp(wet, 0.0, 1.0) * dark;
}

// A circle drawn at once with a dry brush.
float ring(vec3 d) {
    vec3 side = normalize(cross(RING, vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, RING);
    float front = dot(d, RING);
    vec2 p = vec2(dot(d, side), dot(d, up)) / SIZE;
    float r = length(p);
    float turn = fract(atan(p.y, p.x) / TURN + 0.30);
    float wide = mix(0.17, 0.045, turn);
    float off = (r - 1.0 - 0.05 * (turn - 0.5)) / wide;
    float hair = noise(vec2(off * 0.23 + 0.1, turn * 0.16)) * 0.7 + noise(vec2(off * 0.6, turn * 0.5)) * 0.3;
    float dry = mix(0.20, 0.60, turn * turn);
    return step(0.0, front) * step(turn, 0.955) * smoothstep(1.0, 0.82, abs(off) + 0.35 * (hair - 0.5)) * smoothstep(dry - 0.06, dry + 0.06, hair);
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    float a = fract(atan(d.z, d.x) / TURN + 0.5);
    float high = asin(clamp(d.y, -1.0, 1.0));
    float grain = noise(d.xz * 0.9 + d.y * 0.7) - 0.5;

    float ink = 0.03 + 0.05 * grain;
    // washes of cloud
    vec2 p = d.xz / (max(d.y, 0.0) + 0.35);
    float cloud = noise(p * 0.11 + vec2(t * 0.0012, 0.0)) * 0.6 + noise(p * vec2(0.34, 0.27) - vec2(t * 0.0009, 0.0)) * 0.4;
    ink += smoothstep(0.50, 0.78, cloud) * smoothstep(0.05, 0.35, d.y) * mix(0.26, 0.62, Fury);
    ink = max(ink, 0.92 * ring(d));
    // four ranges, each nearer and darker; mist rises between them
    ink = mix(ink, 0.34, range(a, high, 0.13, 0.09, 0.30, 0.62, 0.075));
    ink = mix(ink, 0.52, range(a, high, 0.41, 0.06, 0.25, 0.80, 0.060));
    ink = mix(ink, 0.74, range(a, high, 0.67, 0.03, 0.20, 0.92, 0.048));
    ink = mix(ink, 0.95, range(a, high, 0.89, 0.00, 0.13, 1.00, 0.040));
    float mist = noise(vec2(a * 3.0 + t * 0.0006, high * 1.5)) * 0.6 + noise(vec2(a * 8.0 - t * 0.0009, high * 3.0 + 0.4)) * 0.4;
    ink *= 1.0 - 0.75 * smoothstep(0.52, 0.72, mist) * smoothstep(0.22, 0.02, abs(high - 0.06));
    // the water begins in the same mist
    ink = mix(0.06, ink, smoothstep(0.0, 0.045, high));

    float light = mix(0.945 * (1.0 - ink), 0.035 + 0.90 * ink, smoothstep(0.0, 1.0, Fury));
    fragColor = vec4(vec3(light) * mix(vec3(0.985, 0.99, 1.0), vec3(0.95, 0.97, 1.04), Fury), 1.0);
}
