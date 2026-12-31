#version 150

// The world of the head of the Taoists (see StarSky.java): a river of stars all around, painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 a blue night, 1 a violet one where the North Star burns

in vec3 direction;
out vec4 fragColor;

const vec3 POLE = vec3(0.0, 0.707, -0.707);              // the North Star
const vec3 RIVER = vec3(0.640, 0.590, 0.492);            // the river of stars runs square to this
const vec2 DIPPER[7] = vec2[7](vec2(-1.00, 0.52), vec2(-0.62, 0.36), vec2(-0.24, 0.24), vec2(0.16, 0.10), vec2(0.26, -0.26), vec2(0.80, -0.24), vec2(0.84, 0.16));

float noise(vec2 p) {
    return textureLod(Sampler0, p, 0.0).r;
}

vec3 hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

// noise on all sides of a direction, without a seam
float cloud(vec3 d, float scale) {
    vec3 w = d * d;
    return noise(d.yz * scale + 0.13) * w.x + noise(d.xz * scale + 0.41) * w.y + noise(d.xy * scale + 0.77) * w.z;
}

vec3 stars(vec3 d, float many, float least, float t) {
    vec3 p = d * many;
    vec3 cell = floor(p);
    vec3 own = hash(cell);
    float off = length(fract(p) - 0.25 - 0.5 * hash(cell + 7.0));
    float lit = step(least, own.x) * smoothstep(0.17, 0.0, off) * (0.65 + 0.35 * sin(t * (0.6 + own.z) + own.y * 40.0));
    return lit * mix(vec3(0.66, 0.78, 1.0), vec3(1.0, 0.86, 0.62), own.z) * (0.45 + 1.1 * own.y);
}

float segment(vec2 p, vec2 a, vec2 b) {
    vec2 line = b - a;
    return length(p - a - line * clamp(dot(p - a, line) / dot(line, line), 0.0, 1.0));
}

// a star with four rays
float spark(vec2 p, float size) {
    float r = length(p);
    float rays = exp(-abs(p.x) * 26.0 / size) * exp(-abs(p.y) * 5.0 / size) + exp(-abs(p.y) * 26.0 / size) * exp(-abs(p.x) * 5.0 / size);
    return exp(-r * r * 420.0 / (size * size)) * 1.6 + rays * 0.55;
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    vec3 deep = mix(vec3(0.010, 0.018, 0.075), vec3(0.030, 0.008, 0.075), Fury);
    vec3 far = mix(vec3(0.045, 0.085, 0.260), vec3(0.150, 0.045, 0.240), Fury);
    vec3 c = mix(far, deep, smoothstep(0.0, 0.75, abs(d.y)));

    // the river: a bright bed, dark banks inside it, and its own fine stars
    float across = dot(d, RIVER);
    float bed = exp(-across * across * 14.0);
    float mist = cloud(d, 0.35) * 0.55 + cloud(d, 0.9) * 0.30 + cloud(d, 2.1) * 0.15;
    float dark = smoothstep(0.42, 0.62, cloud(d + 0.31, 0.75)) * exp(-across * across * 60.0);
    vec3 glow = mix(mix(vec3(0.20, 0.34, 0.85), vec3(0.62, 0.40, 0.95), smoothstep(0.35, 0.65, cloud(d, 0.25))), vec3(1.0, 0.62, 0.34), Fury * 0.45 + 0.25 * exp(-across * across * 90.0));
    c += glow * bed * smoothstep(0.30, 0.72, mist) * (1.0 - 0.75 * dark) * 0.85;
    c += stars(d, 46.0, 0.90, t);
    c += stars(d, 95.0, mix(0.93, 0.55, bed), t) * 0.75;
    c += stars(d, 170.0, mix(0.97, 0.50, bed * bed), t) * 0.45;

    // the Dipper turns slowly around the North Star, seven stars tied by a thread of gold
    vec3 side = normalize(cross(POLE, vec3(0.0, 1.0, 0.0)));
    vec3 over = cross(side, POLE);
    float ahead = dot(d, POLE);
    if (ahead > 0.1) {
        vec2 p = vec2(dot(d, side), dot(d, over)) / ahead;
        float gold = 0.55 + 0.45 * Fury;
        c += vec3(1.0, 0.90, 0.70) * spark(p, 1.0 + 1.4 * Fury) * (0.9 + 0.1 * sin(t * 1.7));
        c += vec3(1.0, 0.62, 0.22) * exp(-length(p) * mix(9.0, 3.6, Fury)) * (0.22 + 0.35 * Fury);
        for (int i = 1; i <= 3; i++) {                   // the paths of the stars around it
            float ring = abs(length(p) - 0.27 * float(i));
            c += vec3(1.0, 0.72, 0.36) * smoothstep(0.004, 0.0, ring) * 0.22 * gold;
        }
        float turn = t * 0.006;
        vec2 q = mat2(cos(turn), -sin(turn), sin(turn), cos(turn)) * p;
        q = (q - vec2(0.0, 0.62)) / 0.42;
        for (int i = 0; i < 7; i++) {
            c += vec3(1.0, 0.90, 0.66) * spark((q - DIPPER[i]) * 0.8, 0.9) * 0.9;
            if (i < 6) {
                c += vec3(1.0, 0.70, 0.30) * smoothstep(0.016, 0.0, segment(q, DIPPER[i], DIPPER[i + 1])) * 0.5 * gold;
            }
        }
        c += vec3(1.0, 0.70, 0.30) * smoothstep(0.016, 0.0, segment(q, DIPPER[6], DIPPER[3])) * 0.5 * gold;
    }

    // now and then, a star falls
    float now = floor(t / 7.0);
    vec3 own = hash(vec3(now, 3.0, 9.0));
    vec3 from = normalize(vec3(own.x * 2.0 - 1.0, 0.35 + 0.5 * own.y, own.z * 2.0 - 1.0));
    vec3 way = normalize(cross(from, vec3(own.y - 0.5, 0.2, own.x - 0.5)));
    vec3 off = d - from;
    float on = dot(off, way);
    float gone = fract(t / 7.0) * 9.0;
    float tail = smoothstep(gone - 0.5, gone, on) * step(on, gone) * step(gone, 1.4);
    c += vec3(0.85, 0.92, 1.0) * tail * smoothstep(0.006, 0.0, length(off - way * on)) * step(0.0, dot(d, from));

    // far below, clouds lit from under by the river
    float low = smoothstep(-0.05, -0.55, d.y);
    vec2 sea = d.xz / (max(-d.y, 0.0) + 0.25);
    float roll = noise(sea * 0.07 + vec2(t * 0.0015, 0.0)) * 0.6 + noise(sea * 0.19 - vec2(0.0, t * 0.0021)) * 0.4;
    c = mix(c, mix(far * 0.8, glow * 0.55 + 0.04, smoothstep(0.45, 0.80, roll)), low * smoothstep(0.35, 0.60, roll) * 0.8);
    fragColor = vec4(c, 1.0);
}
