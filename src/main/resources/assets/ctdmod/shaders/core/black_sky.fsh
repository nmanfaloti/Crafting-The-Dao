#version 150

// The sky while the Black Tortoise is there (see DivineSky.java), laid over the usual one: a polar night at any hour. Over the place
// where the beast is, stars joined by lines draw the plates of its shell; the lights of the north hang around it like curtains.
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

// Distance to the edge of the plate p is in (x), and its middle (yz)
vec3 plate(vec2 p) {
    const vec2 s = vec2(1.0, 1.7320508);
    vec4 c = floor(vec4(p, p - vec2(0.5, 0.8660254)) / s.xyxy) + 0.5;
    vec4 h = vec4(p - c.xy * s, p - (c.zw + 0.5) * s);
    vec4 near = dot(h.xy, h.xy) < dot(h.zw, h.zw) ? vec4(h.xy, c.xy * s) : vec4(h.zw, (c.zw + 0.5) * s);
    vec2 a = abs(near.xy);
    return vec3(0.5 - max(dot(a, s * 0.5), a.x), near.zw);
}

vec3 curtain(vec2 p, float off, float seed, vec3 foot, vec3 top) {
    float bend = noise(vec2(p.x * 0.055 + Seconds * 0.0016 + seed, seed)) - 0.5;
    float fold = noise(vec2(p.x * 0.23 - Seconds * 0.0030, seed + 0.4)) - 0.5;
    float y = p.y - off - 0.9 * bend - 0.16 * fold;
    float rays = 0.45 + 0.85 * noise(vec2(p.x * 0.9 + fold * 0.6 + Seconds * 0.004, seed + 0.7));
    float up = smoothstep(-0.025, 0.02, y) * exp(-max(y, 0.0) * 3.4);
    float where = smoothstep(0.30, 0.62, noise(vec2(p.x * 0.045 - Seconds * 0.0011, seed + 0.2)));
    return mix(foot, top, smoothstep(0.0, 0.42, y)) * up * rays * where;
}

void main() {
    vec3 d = normalize(direction);
    vec3 eye = normalize(Toward);
    vec3 side = normalize(cross(eye, abs(eye.y) > 0.98 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, eye);
    float far = acos(clamp(dot(d, eye), -1.0, 1.0));
    vec2 p = vec2(dot(d, side), dot(d, up)) / max(sin(far), 0.001) * far;

    float low = 1.0 - smoothstep(-0.05, 0.55, d.y);
    vec3 deep = mix(vec3(0.010, 0.016, 0.050), vec3(0.030, 0.060, 0.150), Day);
    vec3 cold = mix(vec3(0.020, 0.090, 0.150), vec3(0.150, 0.330, 0.480), Day);
    float mist = noise(p * 0.11 + vec2(Seconds * 0.0009, 0.0));
    vec3 color = mix(deep, cold, 0.80 * low + 0.22 * mist);

    // small stars everywhere
    vec2 cell = d.xz / (0.35 + abs(d.y)) * 26.0;
    vec2 id = floor(cell);
    float one = hash(id);
    float star = step(0.82, one) * smoothstep(0.22, 0.0, length(fract(cell) - 0.5 - 0.5 * vec2(hash(id + 3.0) - 0.5, hash(id + 7.0) - 0.5)));
    color += vec3(0.80, 0.92, 1.0) * star * (0.5 + 0.5 * sin(Seconds * (1.0 + 2.0 * one) + one * 60.0)) * (1.0 - low);

    // the lights of the north
    vec3 lights = curtain(p, -0.42, 0.13, vec3(0.20, 1.00, 0.62), vec3(0.10, 0.45, 0.95));
    lights += curtain(p * vec2(-1.0, 1.0), 0.10, 0.41, vec3(0.16, 0.95, 0.85), vec3(0.45, 0.25, 0.95)) * 0.9;
    lights += curtain(p + vec2(0.7, 0.0), 0.62, 0.77, vec3(0.25, 0.90, 1.00), vec3(0.70, 0.25, 0.90)) * 0.7;

    // the shell: plates that grow towards its rim, drawn by stars
    float dome = far / 0.82;
    vec2 q = p * (2.3 - 0.35 * min(dome, 1.0) * min(dome, 1.0)) / 0.82 * 0.80;
    float a = Seconds * 0.006;
    q = mat2(cos(a), sin(a), -sin(a), cos(a)) * q;
    vec3 hex = plate(q);
    float inside = 1.0 - smoothstep(0.93, 1.0, dome);
    float beat = 0.6 + 0.4 * sin(Seconds * 0.7 - length(hex.yz) * 2.2);
    float line = exp(-hex.x * 60.0) + 0.22 * exp(-hex.x * 11.0);
    float inner = exp(-abs(hex.x - 0.17) * 70.0) * 0.35;
    float rim = exp(-abs(dome - 0.97) * 44.0) + 0.25 * exp(-abs(dome - 0.97) * 9.0);
    vec2 r = q - hex.yz;
    // its corners, at 30 degrees from its sides
    float corner = mod(atan(r.y, r.x), 1.0471976) - 0.5235988;
    float knot = exp(-length(vec2(length(r) * cos(corner) - 0.57735, length(r) * sin(corner))) * 24.0);
    vec3 shell = vec3(0.35, 0.85, 1.0) * (line + inner) * inside * beat;
    shell += vec3(0.95, 1.0, 1.0) * knot * 1.5 * inside;
    shell += vec3(0.45, 0.95, 1.0) * rim * (0.7 + 0.3 * sin(atan(p.y, p.x) * 24.0));
    color = mix(color, color * 0.55, inside * 0.6);
    color += lights * mix(0.95, 0.80, Day) * (1.0 - 0.55 * inside) + shell * 0.85;

    float seen = smoothstep(-0.12, 0.14, d.y) * Shown;
    float hides = clamp(mix(0.88, 0.93, Day) + 0.1 * inside, 0.0, 0.97) * seen;
    fragColor = vec4(min(color, vec3(1.1)) * hides, hides);
}
