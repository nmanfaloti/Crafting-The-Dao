#version 150

// Yang: the red banner of a house of war sweeps the screen, and the wind takes it away.
#moj_import <ctdmod:veil.glsl>

float fold(vec2 c) {
    float w = 0.8 * sin(c.y * 1.7 + Time * 0.9) + 1.3 * noise(c * 1.1 + 3.0);
    return 0.55 * sin(c.x * 4.6 + c.y * 1.3 - Time * 4.2 + w) + 0.27 * sin(c.x * 9.7 - c.y * 2.6 - Time * 6.1 + w * 1.7) + 0.10 * sin(c.x * 19.0 + c.y * 6.0 - Time * 8.0 + w * 2.0);
}

// The gold sewn on it: a ring, and a spear with its tassel. Negative inside.
float gold(vec2 c) {
    float r = length(c);
    float d = min(abs(r - 0.335) - 0.012, abs(r - 0.300) - 0.004);
    float y = c.y;
    float blade = abs(c.x) - 0.058 * smoothstep(0.27, 0.06, y) * smoothstep(-0.005, 0.055, y);
    d = min(d, y > 0.0 && y < 0.27 ? max(blade, 0.0035 - abs(c.x)) : 9.0);
    d = min(d, segment(c, vec2(0.0, -0.27), vec2(0.0, 0.01)) - 0.009);
    d = min(d, segment(c, vec2(-0.050, -0.004), vec2(0.050, -0.004)) - 0.010);
    for (int i = 0; i < 5; i++) {
        float side = float(i) - 2.0;
        d = min(d, segment(c, vec2(side * 0.010, -0.02), vec2(side * 0.030, -0.125 + 0.012 * abs(side))) - 0.0042);
    }
    for (int i = 0; i < 2; i++) {                                                        // two flames beside it
        vec2 f = vec2(abs(c.x) - 0.165, y + 0.02 + 0.10 * float(i));
        d = min(d, max(length(f) - 0.072, 0.066 - length(f - vec2(0.030, 0.030))));
    }
    float edge = abs(abs(y) - 0.440);
    d = min(d, min(edge - 0.006, abs(abs(y) - 0.475) - 0.003));
    vec2 key = vec2(fract(c.x * 11.0) - 0.5, (abs(y) - 0.4585) * 11.0);
    return min(d, max(abs(abs(key.x) - 0.25) - 0.06, abs(key.y) - 0.15) / 11.0);
}

vec3 cloth(vec2 c) {
    float e = 0.004;
    float h = fold(c);
    vec2 slope = vec2(fold(c + vec2(e, 0)) - h, fold(c + vec2(0, e)) - h) / e;
    vec3 n = normalize(vec3(-slope * 0.16, 1.0));
    float light = max(dot(n, normalize(vec3(-0.55, 0.45, 0.70))), 0.0);
    float shine = pow(max(dot(n, normalize(vec3(-0.30, 0.25, 0.92))), 0.0), 22.0);
    vec2 s = c + slope * 0.0035;                                                         // what is sewn follows the folds
    float weave = 0.96 + 0.04 * sin(c.x * 900.0) * sin(c.y * 900.0);
    vec3 red = mix(vec3(0.20, 0.004, 0.012), vec3(0.86, 0.055, 0.045), light) * weave * (0.86 + 0.28 * cloud(s * 5.0));
    red += vec3(1.0, 0.30, 0.20) * shine * 0.28;
    vec3 thread = mix(vec3(0.34, 0.16, 0.03), vec3(1.0, 0.76, 0.30), light) * (0.88 + 0.12 * sin((s.x + s.y) * 420.0)) + vec3(1.0, 0.9, 0.6) * shine * 0.6;
    return mix(red, thread, ink(gold(s)));
}

// How far inside the torn edge: the wind frays it.
float frayed(float x, float y) {
    float wave = 0.085 * sin(y * 6.0 + Time * 6.0) + 0.035 * sin(y * 13.0 - Time * 9.0);
    float teeth = 0.17 * pow(noise(vec2(y * 7.0, 2.0)), 2.0) + 0.06 * noise(vec2(y * 31.0, 5.0)) + 0.015 * noise(vec2(y * 120.0, 8.0));
    return x - wave - teeth;
}

void main() {
    vec2 p = here();
    float reach = Wide + 0.80;
    bool goes = Leaving > 0.5;
    float q = goes ? 1.0 - Cover : Cover;
    q = goes ? q * q * (1.4 - 0.4 * q) : q * (1.3 - 0.3 * q);
    float moved = goes ? q * reach : (q - 1.0) * reach;
    vec2 c = vec2(p.x - moved, p.y);
    float in_ = goes ? frayed(c.x + Wide * 0.5 + 0.40, p.y) : frayed(Wide * 0.5 + 0.40 - c.x, p.y);
    float hole = smoothstep(0.34, 0.0, in_) * 0.72 - 1.0 + cloud(vec2(c.x * 7.0, p.y * 13.0)) * 0.72;
    vec3 under = game(p) * (1.0 - 0.40 * smoothstep(-0.16, 0.0, in_));
    in_ = min(in_, -hole * 0.5);
    vec3 over = cloth(c) * (0.45 + 0.55 * smoothstep(0.0, 0.05, in_));
    fragColor = vec4(mix(under, over, ink(-in_)), 1);
}
