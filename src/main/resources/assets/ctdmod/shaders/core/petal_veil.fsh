#version 150

// Petals that fly before the eyes until nothing else is seen (see PetalVeil.java).
uniform float Time;                                      // in seconds
uniform float Cover;                                     // 0 none, 1 nothing else is seen
uniform float Leaf;                                      // 0 petals, 1 long leaves, 2 blots of ink, 3 none: a night of black fire closes, and an eclipse is left
uniform vec3 Low;                                        // what is behind them, at the bottom and at the top
uniform vec3 High;
uniform vec3 Deep;                                       // their own colours
uniform vec3 Bright;
uniform float Wide;                                      // width of the screen over its height

in vec2 texCoord0;
out vec4 fragColor;

const int LAYERS = 6;

vec3 hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yxz + 33.33);
    return fract((q.xxy + q.yzz) * q.zyx);
}

// One petal: round on one side, notched on the other. Negative inside.
float petal(vec2 p, float size) {
    p /= size;
    float narrow = 0.70 + 0.16 * p.y;
    float body = length(vec2(p.x / narrow, p.y)) - 1.0;
    float notch = 0.30 - length(p - vec2(0.0, 1.05));
    return max(body, notch) * size;
}

// A long leaf, pointed at both ends.
float blade(vec2 p, float size) {
    p /= size;
    return (abs(p.x) - 0.24 * max(0.0, 1.0 - p.y * p.y)) * size + max(0.0, abs(p.y) - 1.0) * size;
}

// A blot, with what it threw around as it fell.
float blot(vec2 p, float size, float own) {
    float a = atan(p.y, p.x);
    float rays = 0.5 + 0.5 * sin(a * 5.0 + own * 40.0) * sin(a * 3.0 + own * 17.0);
    return length(p) - size * (0.72 + 0.75 * rays * rays);
}

float smoothNoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i).x, hash(i + vec2(1, 0)).x, f.x), mix(hash(i + vec2(0, 1)).x, hash(i + vec2(1, 1)).x, f.x), f.y);
}

// From the edges to the middle, the night burns what is seen. Then only the crown of a black sun.
vec4 eclipse() {
    vec2 p = vec2((texCoord0.x - 0.5) * Wide, 0.5 - texCoord0.y);
    float r = length(p);
    vec2 way = p / max(r, 1e-4);
    float licks = smoothNoise(way * 5.0 + r * 5.0 + Time * 0.9) * 0.6 + smoothNoise(way * 13.0 + r * 9.0 + Time * 1.7) * 0.4 - 0.5;
    float open = mix(0.62 * length(vec2(Wide, 1.0)) + 0.12, -0.16, smoothstep(0.0, 0.80, Cover));
    float d = r - open + licks * 0.24;
    float night = smoothstep(0.0, 0.05, d);
    vec3 c = Low * (0.6 + 0.4 * licks);
    c += mix(Deep, Bright, exp(-abs(d - 0.02) * 60.0)) * exp(-abs(d - 0.02) * 22.0);
    float comes = smoothstep(0.66, 1.0, Cover);
    float sun = 0.17 + 0.02 * comes;
    float rays = smoothNoise(way * 4.0 + Time * 0.25) * 0.6 + smoothNoise(way * 11.0 - Time * 0.4) * 0.4;
    float crown = exp(-max(r - sun, 0.0) * (9.0 - 5.0 * rays)) * smoothstep(-0.006, 0.006, r - sun);
    c += comes * (Deep * crown * (0.35 + 0.75 * rays) + Bright * exp(-abs(r - sun) * 110.0) * (0.7 + 0.3 * sin(Time * 3.0)));
    return vec4(c, max(night, smoothstep(0.80, 1.0, Cover)));
}

void main() {
    if (Leaf > 2.5) {
        fragColor = eclipse();
        return;
    }
    vec2 screen = vec2(texCoord0.x * Wide, 1.0 - texCoord0.y);
    vec3 c = mix(Low, High, screen.y);
    float alpha = smoothstep(0.72, 1.0, Cover);
    for (int i = 0; i < LAYERS; i++) {
        float layer = float(i);
        float near = 1.0 + 0.55 * layer;
        float cells = 9.0 / near;
        vec2 wind = vec2(-0.55 - 0.12 * layer, 0.24 + 0.05 * layer) * near * 0.55;
        vec2 p = screen * cells + wind * Time * cells * 0.4 + layer * 17.3;
        p.y += 0.25 * sin(Time * 1.7 + p.x * 0.8 + layer);
        vec2 cell = floor(p);
        for (int k = 0; k < 9; k++) {
            vec2 at = cell + vec2(k % 3 - 1, k / 3 - 1);
            vec3 own = hash(at + layer * 31.7);
            float comes = smoothstep(own.z * 0.75, own.z * 0.75 + 0.25, Cover);
            if (comes <= 0.0) {
                continue;
            }
            vec2 off = p - at - 0.5 - 0.35 * (own.xy - 0.5);
            float turn = own.x * 6.2832 + Time * (1.5 + 2.5 * own.y) * (own.z > 0.5 ? 1.0 : -1.0);
            off = mat2(cos(turn), -sin(turn), sin(turn), cos(turn)) * off;
            off.x /= 0.45 + 0.55 * abs(cos(Time * 2.0 + own.y * 9.0));                   // it turns over as it flies
            float size = (0.34 + 0.34 * own.y) * (0.35 + 0.65 * comes) * (1.0 + 0.6 * Cover);
            float edge = Leaf > 1.5 ? blot(off, size * 0.95, own.x) : Leaf > 0.5 ? blade(off, size * 1.35) : petal(off, size);
            float soft = 0.02 + 0.012 * layer;
            float shown = smoothstep(soft, -soft, edge);
            vec3 tone = mix(Deep, Bright, 0.35 + 0.5 * own.x + 0.25 * off.y);
            tone += 0.035 * smoothstep(0.10, 0.0, abs(off.x)) - 0.10 * (1.0 - layer / float(LAYERS));
            c = mix(c, tone, shown);
            alpha = max(alpha, shown);
        }
    }
    fragColor = vec4(c, alpha);
}
