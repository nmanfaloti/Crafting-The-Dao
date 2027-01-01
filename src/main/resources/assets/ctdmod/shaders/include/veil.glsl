// What the transitions towards the worlds of the heads of the sects share (see PetalVeil.java).
uniform sampler2D Sampler0;                              // the game, without the veil
uniform float Time;                                      // in seconds
uniform float Cover;                                     // 0 none, 1 nothing else is seen
uniform float Leaving;                                   // 0 it comes, 1 it goes
uniform float Wide;                                      // width of the screen over its height

in vec2 texCoord0;
out vec4 fragColor;

// From the middle of the screen, y upwards, in heights of the screen.
vec2 here() {
    return vec2((texCoord0.x - 0.5) * Wide, 0.5 - texCoord0.y);
}

vec3 game(vec2 p) {
    return texture(Sampler0, clamp(vec2(p.x / Wide + 0.5, p.y + 0.5), 0.001, 0.999)).rgb;
}

vec2 turned(vec2 p, float a) {
    return vec2(p.x * cos(a) - p.y * sin(a), p.x * sin(a) + p.y * cos(a));
}

vec3 hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yxz + 33.33);
    return fract((q.xxy + q.yzz) * q.zyx);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i).x, hash(i + vec2(1, 0)).x, f.x), mix(hash(i + vec2(0, 1)).x, hash(i + vec2(1, 1)).x, f.x), f.y);
}

// Between 0 and 1, 0.5 on the average.
float cloud(vec2 p) {
    float sum = 0.0, part = 0.52;
    for (int i = 0; i < 5; i++) {
        sum += part * noise(p);
        p = turned(p, 0.6) * 2.03 + 7.1;
        part *= 0.5;
    }
    return sum;
}

// Pieces of broken glass: how far the nearest edge is, and which piece.
vec3 shard(vec2 p) {
    vec2 cell = floor(p), at = vec2(0);
    float near = 9.0, next = 9.0;
    for (int k = 0; k < 9; k++) {
        vec2 c = cell + vec2(k % 3 - 1, k / 3 - 1);
        float d = length(c + 0.15 + 0.7 * hash(c).xy - p);
        if (d < near) {
            next = near;
            near = d;
            at = c;
        } else {
            next = min(next, d);
        }
    }
    return vec3(next - near, at);
}

float segment(vec2 p, vec2 a, vec2 b) {
    vec2 w = b - a;
    return length(p - a - w * clamp(dot(p - a, w) / dot(w, w), 0.0, 1.0));
}

// 1 inside, 0 outside, with an edge as thin as a pixel.
float ink(float d) {
    return smoothstep(0.0015, -0.0015, d);
}
