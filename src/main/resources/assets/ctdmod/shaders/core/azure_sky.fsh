#version 150

// The world of the head of the Namgung (see AzureSky.java): the whole sky is azure, over a sea of clouds. Painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a clear morning, 1 a sky so deep that it weighs, and a crown of light

in vec3 direction;
out vec4 fragColor;

const vec3 SUN = vec3(0.0, 0.529, -0.848);

float noise(vec2 p) {
    return textureLod(Sampler0, p, 0.0).r;
}

float clouds(vec2 p, float t) {
    return noise(p * 0.030 + vec2(t * 0.0008, 0.0)) * 0.50 + noise(p * 0.083 - vec2(t * 0.0011, 0.0003 * t)) * 0.30 + noise(p * 0.210 + vec2(0.0, t * 0.0016)) * 0.20;
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    float high = clamp(d.y, 0.0, 1.0);
    float sun = max(dot(d, SUN), 0.0);
    vec3 low = mix(vec3(0.80, 0.90, 0.98), vec3(0.30, 0.50, 0.86), Fury);
    vec3 mid = mix(vec3(0.36, 0.64, 0.95), vec3(0.07, 0.20, 0.62), Fury);
    vec3 top = mix(vec3(0.09, 0.31, 0.78), vec3(0.012, 0.035, 0.24), Fury);
    vec3 c = mix(mix(low, mid, smoothstep(0.0, 0.32, high)), top, smoothstep(0.22, 0.95, high));

    // the sun, and rays as straight as swords around it
    vec3 gold = mix(vec3(1.0, 0.95, 0.80), vec3(0.72, 0.86, 1.0), Fury);
    vec3 side = normalize(cross(SUN, vec3(0.0, 1.0, 0.0)));
    vec3 over = cross(side, SUN);
    vec2 p = vec2(dot(d, side), dot(d, over)) / max(dot(d, SUN), 0.05);
    float far = length(p);
    c += gold * (pow(sun, 700.0) * 2.2 + pow(sun, 60.0) * 0.35 + pow(sun, 8.0) * 0.16);
    if (dot(d, SUN) > 0.1) {
        for (int i = 0; i < 12; i++) {
            float turn = float(i) * 0.5235988 + t * 0.004;
            vec2 way = vec2(cos(turn), sin(turn));
            float on = dot(p, way);
            float off = abs(p.x * way.y - p.y * way.x);
            float reach = (i % 3 == 0 ? 1.25 : 0.70) * (0.55 + 0.75 * Fury);
            float blade = smoothstep(0.012 * (1.0 - on / reach) + 0.001, 0.0, off) * step(0.09, on) * step(on, reach);
            c += gold * blade * (0.10 + 0.50 * Fury);
        }
        c += gold * smoothstep(0.006, 0.0, abs(far - 0.115)) * (0.25 + 0.6 * Fury);
    }

    // thin clouds up there, combed by the wind
    if (d.y > 0.02) {
        vec2 q = d.xz / (d.y + 0.16);
        float thin = noise(vec2(q.x * 0.050 + t * 0.0010, q.y * 0.21)) * 0.6 + noise(vec2(q.x * 0.13 - t * 0.0007, q.y * 0.47)) * 0.4;
        float shown = smoothstep(0.50, 0.78, thin) * smoothstep(0.02, 0.22, d.y) * (0.75 - 0.35 * Fury);
        c = mix(c, mix(vec3(1.0), vec3(0.55, 0.70, 1.0), Fury), shown);
    }

    // the sea of clouds: heaps lit from the side of the sun, blue in their hollows
    if (d.y < 0.03) {
        vec2 q = d.xz / (max(-d.y, 0.0) + 0.045) * 3.2;
        float n = clouds(q, t);
        float before = clouds(q + vec2(0.0, -1.5), t);
        float lit = clamp(0.55 + 5.5 * (n - before), 0.0, 1.0);
        vec3 heap = mix(mix(vec3(0.60, 0.76, 0.96), vec3(0.10, 0.22, 0.58), Fury), mix(vec3(1.0, 0.99, 0.97), vec3(0.50, 0.68, 1.0), Fury), lit);
        heap = mix(mix(mid, top, 0.25), heap, smoothstep(0.30, 0.52, n));
        float haze = exp(d.y * 9.0);
        c = mix(c, mix(heap, low, haze * 0.65), smoothstep(0.03, -0.03, d.y));
    }
    fragColor = vec4(c, 1.0);
}
