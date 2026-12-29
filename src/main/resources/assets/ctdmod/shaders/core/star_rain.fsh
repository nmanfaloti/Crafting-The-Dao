#version 150

// The sky when stars rain (see StarSky.java), added over the night: a river of stars, then streaks that all run away
// from the same place, as those of a real shower do. The noise is the one of the Tribulation clouds.
uniform sampler2D Sampler0;
uniform float Seconds;
uniform float Shown;

in vec3 direction;
out vec4 fragColor;

const int STREAKS = 44;
const vec3 SOURCE = normalize(vec3(0.35, 0.80, -0.45));
const vec3 RIVER = normalize(vec3(0.62, 0.42, 0.66));

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

// Stars in the cells of a grid laid on the sphere.
vec3 stars(vec3 d, float cells, float share) {
    vec3 p = d * cells;
    vec3 cell = floor(p);
    float n = hash(cell);
    if (n > share) {
        return vec3(0.0);
    }
    vec3 at = cell + 0.25 + 0.5 * vec3(hash(cell + 7.1), hash(cell + 3.7), hash(cell + 9.3));
    float bright = hash(cell + 1.9);
    float twinkle = 0.65 + 0.35 * sin(Seconds * (1.5 + 3.0 * bright) + bright * 40.0);
    vec3 color = mix(vec3(0.62, 0.76, 1.0), vec3(1.0, 0.86, 0.72), hash(cell + 5.5));
    return color * smoothstep(0.30, 0.0, distance(p, at)) * (0.3 + bright * bright) * twinkle;
}

float noise(vec3 d, float scale) {
    vec3 w = pow(abs(d), vec3(3.0));
    w /= w.x + w.y + w.z;
    return texture(Sampler0, d.yz * scale).r * w.x + texture(Sampler0, d.xz * scale + 0.37).r * w.y + texture(Sampler0, d.xy * scale + 0.71).r * w.z;
}

void main() {
    vec3 d = normalize(direction);
    vec3 light = stars(d, 62.0, 0.10) + 0.6 * stars(d, 110.0, 0.12);

    // the river
    float across = dot(d, RIVER);
    float dust = noise(d, 0.42);
    float river = exp(-across * across * 16.0) * (0.35 + 1.1 * dust);
    float dark = smoothstep(0.50, 0.68, noise(d.zxy, 0.75)) * exp(-across * across * 60.0);
    river *= 1.0 - 0.75 * dark;
    vec3 milk = mix(vec3(0.16, 0.20, 0.44), vec3(0.42, 0.24, 0.50), smoothstep(0.35, 0.65, noise(d, 0.21)));
    light += milk * river * 0.95;
    light += stars(d, 150.0, 0.30) * river * 0.9;
    light += vec3(0.03, 0.04, 0.10);

    // the streaks
    vec3 side = normalize(cross(SOURCE, vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, SOURCE);
    float far = acos(clamp(dot(d, SOURCE), -1.0, 1.0));
    float round = atan(dot(d, up), dot(d, side));
    for (int i = 0; i < STREAKS; i++) {
        float id = float(i);
        float lasts = 1.9 + 2.2 * hash(vec3(id, 1.0, 4.0));
        float clock = Seconds / lasts + hash(vec3(id, 2.0, 8.0));
        float turn = floor(clock);
        float t = fract(clock) * lasts / 0.9;                       // it runs for 0.9 s, then the place waits
        if (t > 1.6) {
            continue;
        }
        vec3 draw = vec3(id, turn, 3.0);
        float way = 6.28318 * hash(draw) - 3.14159;
        float from = 0.10 + 1.15 * hash(draw + 11.0);
        float runs = 0.45 + 0.5 * hash(draw + 23.0);
        float head = from + runs * min(t, 1.0);
        float tail = runs * 0.75;
        float off = atan(sin(round - way), cos(round - way)) * sin(far);
        float along = (head - far) / tail;                          // 0 at the head, 1 at the end of the tail
        if (along < -0.05 || along > 1.0) {
            continue;
        }
        float left = smoothstep(0.0, 0.08, t) * (1.0 - smoothstep(0.85, 1.6, t));
        float body = pow(clamp(1.0 - along, 0.0, 1.0), 2.2) * smoothstep(-0.02, 0.0, along);
        float wide = 0.0036 * (1.0 - 0.7 * clamp(along, 0.0, 1.0));
        float core = exp(-off * off / (wide * wide));
        float halo = exp(-off * off / (wide * wide * 26.0)) * 0.28;
        float spark = exp(-(off * off + (head - far) * (head - far)) / 0.00007);
        vec3 color = mix(vec3(0.95, 0.98, 1.0), mix(vec3(0.35, 0.60, 1.0), vec3(0.70, 0.45, 1.0), hash(draw + 31.0)), clamp(along * 1.6, 0.0, 1.0));
        light += (color * (core + halo) * body + vec3(1.0) * spark * step(t, 1.0)) * left * (0.6 + 0.8 * hash(draw + 41.0));
    }

    light *= smoothstep(-0.06, 0.22, d.y) * Shown;
    fragColor = vec4(light, 1.0);
}
