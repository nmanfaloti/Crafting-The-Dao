#version 150

// The sky while the Vermilion Bird is there (see DivineSky.java), laid over the usual one: it burns, and its clouds open like two
// wings of fire over the place where the beast flies. The noise is the one of the Tribulation clouds.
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

// Feathers that hang from a line drawn from the eye; x: how much there is, y: from the root to the tip
vec2 feathers(vec2 p, float reach, float hang, float count) {
    float x = abs(p.x);
    float t = x / reach;
    float beat = 0.10 * sin(Seconds * 0.55) * t;
    float line = 0.10 + reach * (0.34 * sin(min(t, 1.0) * 2.5) + beat);
    float down = line - p.y;
    // they open like a hand towards the tip
    float lean = x + down * (0.10 + 0.75 * t);
    float long_ = hang * (0.45 + 0.75 * sin(3.14 * clamp(t * 0.85 + 0.08, 0.0, 1.0)));
    float which = lean * count;
    float each = abs(fract(which) - 0.5) * 2.0;
    long_ *= 0.82 + 0.18 * cos((fract(which) - 0.5) * 3.14) + 0.10 * sin(floor(which) * 2.4);
    float along = clamp(down / long_, 0.0, 1.0);
    float in_ = smoothstep(0.0, 0.03 + 0.45 * t * t * t, down) * (1.0 - smoothstep(0.80, 1.0, down / long_)) * (1.0 - smoothstep(0.92, 1.12, t));
    return vec2(in_ * (1.0 - 0.75 * smoothstep(0.55, 1.0, each) * (0.3 + 0.7 * along)), along);
}

void main() {
    vec3 d = normalize(direction);
    vec3 eye = normalize(Toward);
    vec3 side = normalize(cross(eye, abs(eye.y) > 0.98 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, eye);
    float far = acos(clamp(dot(d, eye), -1.0, 1.0));
    vec2 p = vec2(dot(d, side), dot(d, up)) / max(sin(far), 0.001) * far;

    float broad = noise(p * 0.10 + vec2(0.31, Seconds * 0.0016));
    float fine = noise(p * 0.33 + vec2(broad * 0.3, -Seconds * 0.004));
    vec2 q = p + (vec2(broad, fine) - 0.5) * 0.16;

    vec2 great = feathers(q, 1.75, 0.85, 7.0);
    vec2 small = feathers(q * vec2(1.0, 1.15), 1.45, 0.42, 9.0);
    float tail = exp(-pow(abs(q.x) * (5.0 - 2.0 * clamp(-q.y, 0.0, 1.5)), 2.0)) * smoothstep(-1.7, -0.3, q.y) * (1.0 - smoothstep(0.05, 0.30, q.y));
    float wing = max(max(great.x, small.x), tail * 0.8);
    float tip = max(great.y * great.x, small.y * small.x * 0.6);
    wing *= 1.0 - smoothstep(1.2, 2.0, far);
    float haze = smoothstep(0.42, 0.80, broad * 0.6 + fine * 0.5);

    float halo = exp(-far * 2.0);
    float low = 1.0 - smoothstep(-0.05, 0.55, d.y);

    vec3 deep = mix(vec3(0.085, 0.012, 0.030), vec3(0.62, 0.20, 0.13), Day);
    vec3 gold = mix(vec3(0.30, 0.09, 0.03), vec3(0.98, 0.62, 0.30), Day);
    vec3 fire = mix(vec3(0.62, 0.13, 0.03), vec3(1.00, 0.50, 0.18), Day);
    vec3 rim = mix(vec3(1.00, 0.55, 0.16), vec3(1.00, 0.88, 0.52), Day);
    vec3 color = mix(deep, gold, 0.75 * low + 0.30 * haze);
    color = mix(color, fire, wing * (0.65 + 0.35 * fine));
    color += rim * wing * (0.10 + 0.55 * tip * tip) * (0.6 + 0.8 * fine);
    color += rim * (0.45 * halo * halo + mix(0.8, 0.5, Day) * exp(-far * far * 26.0)) * (1.0 + 0.2 * sin(Seconds * 1.1));

    // embers that drift up
    vec2 cell = p * 9.0 + vec2(0.4 * sin(Seconds * 0.3 + p.y * 3.0), -Seconds * 0.35);
    vec2 id = floor(cell);
    float chance = fract(sin(dot(id, vec2(12.9898, 78.233))) * 43758.5453);
    vec2 off = fract(cell) - 0.5 - 0.3 * vec2(sin(chance * 40.0), cos(chance * 57.0));
    color += rim * step(0.80, chance) * smoothstep(0.10, 0.0, length(off)) * (0.5 + 0.5 * sin(Seconds * 3.0 + chance * 60.0)) * (1.0 - smoothstep(1.2, 2.0, far));

    float seen = smoothstep(-0.10, 0.16, d.y) * Shown;
    float hides = clamp(0.66 + 0.28 * wing + 0.10 * haze + 0.2 * halo, 0.0, 0.95) * seen;
    fragColor = vec4(min(color, vec3(1.15)) * hides, hides);
}
