#version 150

// Petals that fly before the eyes until nothing else is seen (see PetalVeil.java).
uniform float Time;                                      // in seconds
uniform float Cover;                                     // 0 none, 1 nothing else is seen
uniform float Leaf;                                      // 0 petals, 1 long leaves, 2 blots of ink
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

void main() {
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
