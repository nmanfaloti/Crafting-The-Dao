#version 150

// The sky while the White Tiger is there (see DivineSky.java), laid over the usual one: pale clouds, torn by four great claws over
// the place where the beast is. Through the gashes the night is seen by day, and gold by night.
uniform sampler2D Sampler0;
uniform float Seconds;
uniform float Shown;
uniform float Day;
uniform vec3 Toward;

in vec3 direction;
out vec4 fragColor;

float noise(vec2 p) {
    return texture(Sampler0, p).r;
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    vec3 d = normalize(direction);
    vec3 eye = normalize(Toward);
    vec3 side = normalize(cross(eye, abs(eye.y) > 0.98 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, eye);
    float far = acos(clamp(dot(d, eye), -1.0, 1.0));
    vec2 p = vec2(dot(d, side), dot(d, up)) / max(sin(far), 0.001) * far;

    // the way of the claws
    float a = 0.42;
    vec2 q = mat2(cos(a), sin(a), -sin(a), cos(a)) * p;
    float broad = noise(q * vec2(0.13, 0.05) + vec2(Seconds * 0.0012, 0.2));
    float fine = noise(q * vec2(0.50, 0.14) + vec2(broad * 0.3 - Seconds * 0.002, 0.0));

    float open = 0.0;       // inside a gash
    float rim = 0.0;        // on its edge
    float glow = 0.0;
    for (int i = 0; i < 4; i++) {
        float n = float(i) - 1.5;
        float len = 1.18 - 0.16 * abs(n + 0.3);
        float y = (q.y - 0.10 * n) / len;
        float x = q.x - 0.33 * n - 0.20 * y * y + 0.03 * sin(q.y * 5.0 + n * 2.0);
        float taper = max(0.0, 1.0 - y * y);
        float wide = 0.082 * pow(taper, 0.75) * (1.0 + 0.10 * sin(Seconds * 0.8 + n));
        float off = abs(x) + (fine - 0.5) * 0.07;
        float in_ = 1.0 - smoothstep(wide * 0.72, wide, off);
        in_ *= step(0.001, taper);
        open = max(open, in_);
        rim = max(rim, (1.0 - smoothstep(0.0, 0.028, abs(off - wide * 0.92))) * smoothstep(0.0, 0.25, taper));
        glow += exp(-max(0.0, off - wide) * 7.5) * smoothstep(0.0, 0.6, taper);
    }
    glow = min(glow, 1.6);

    float low = 1.0 - smoothstep(-0.05, 0.50, d.y);
    float cloud = smoothstep(0.36, 0.74, broad * 0.6 + fine * 0.5);

    vec3 deep = mix(vec3(0.030, 0.034, 0.060), vec3(0.50, 0.53, 0.60), Day);
    vec3 pale = mix(vec3(0.16, 0.17, 0.23), vec3(0.93, 0.90, 0.84), Day);
    vec3 warm = mix(vec3(0.20, 0.13, 0.06), vec3(0.98, 0.84, 0.58), Day);
    vec3 gold = vec3(1.00, 0.82, 0.42);
    vec3 color = mix(deep, pale, cloud);
    color = mix(color, warm, 0.65 * low + 0.18 * min(glow, 1.0));
    color += gold * glow * mix(0.30, 0.16, Day);

    // stars behind the torn sky
    vec2 cell = q * 34.0;
    vec2 id = floor(cell);
    float chance = hash(id);
    float star = step(0.80, chance) * smoothstep(0.34, 0.0, length(fract(cell) - 0.5 - 0.25 * vec2(hash(id + 3.0) - 0.5, hash(id + 7.0) - 0.5)));
    vec3 night = mix(vec3(0.035, 0.040, 0.13), vec3(0.16, 0.10, 0.34), fine) + vec3(1.0, 0.95, 0.85) * star * (0.7 + 0.3 * sin(Seconds * 2.0 + chance * 50.0));
    vec3 molten = gold * (0.75 + 0.55 * fine) + vec3(0.5, 0.4, 0.3) * star;
    color = mix(color, mix(molten, night, Day), open);
    color += mix(vec3(1.0, 0.72, 0.30), vec3(1.0, 0.92, 0.66), Day) * rim * 0.9;

    // golden leaves in the wind
    vec2 wind = p * 8.0 + vec2(-Seconds * 0.55, Seconds * 0.22 + 0.5 * sin(p.x * 2.0 + Seconds * 0.4));
    vec2 leaf = floor(wind);
    float one = hash(leaf + 11.0);
    float turn = Seconds * (1.0 + one) + one * 40.0;
    vec2 at = mat2(cos(turn), sin(turn), -sin(turn), cos(turn)) * (fract(wind) - 0.5 - 0.25 * vec2(one - 0.5, hash(leaf) - 0.5));
    float shape = 1.0 - smoothstep(0.75, 1.0, length(at / vec2(0.085, 0.034 + 0.02 * sin(turn * 1.7))));
    color = mix(color, mix(vec3(0.75, 0.42, 0.10), vec3(0.93, 0.56, 0.12), one), step(0.84, one) * shape * (1.0 - smoothstep(1.2, 1.9, far)));

    float seen = smoothstep(-0.10, 0.16, d.y) * Shown;
    float hides = clamp(0.72 + 0.18 * cloud + 0.3 * open + 0.2 * rim, 0.0, 0.97) * seen;
    fragColor = vec4(min(color, vec3(1.15)) * hides, hides);
}
