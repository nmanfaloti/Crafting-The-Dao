#version 150

// What the Tang fight with: dark steel veined with poison, needles, wood, paper lanterns, petals of the night, jade, and poison that flows.
uniform float GameTime;

in vec3 eye;
in vec3 normal;
in vec4 tint;                                            // its alpha is how much of it is there
in vec2 skin;                                            // the matter times two, plus once around; along, in blocks
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float soft(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    float t = GameTime * 1200.0;
    int matter = int(floor(skin.x * 0.5 + 0.001));
    float around = skin.x - 2.0 * float(matter);
    float along = skin.y;
    vec3 v = normalize(eye);
    vec3 n = normalize(normal);
    if (dot(n, v) < 0.0) n = -n;
    vec3 moon = normalize(vec3(0.35, 0.85, 0.25));
    float day = 0.5 + 0.5 * dot(n, moon);
    float rim = 1.0 - max(dot(n, v), 0.0);
    vec3 back = reflect(-v, n);
    float gleam = pow(max(dot(back, moon), 0.0), 18.0);
    // the sky a polished face sees: pale above, dark at the horizon
    float sky = smoothstep(-0.2, 0.9, back.y);
    vec3 light;
    if (matter == 0) {                                   // IRON
        float worn = soft(vec2(around * 9.0, along * 6.0)) * 0.6 + soft(vec2(around * 40.0, along * 14.0)) * 0.4;
        light = mix(vec3(0.09, 0.10, 0.13), vec3(0.52, 0.56, 0.62), day * 0.45 + sky * 0.40) * (0.75 + 0.35 * worn);
        float band = smoothstep(0.10, 0.07, abs(fract(along * 0.75) - 0.5));
        light = mix(light, vec3(0.72, 0.50, 0.24) * (0.4 + 0.8 * day), band * 0.85);
        float vein = smoothstep(0.10, 0.02, abs(fract(around * 3.0 + 0.18 * sin(along * 5.0)) - 0.5)) * (1.0 - band);
        float beat = 0.45 + 0.55 * soft(vec2(along * 1.6 - t * 1.4, floor(around * 3.0) * 7.0));
        light += tint.rgb * vein * beat * 1.1;
        light += vec3(0.95) * gleam + mix(tint.rgb, vec3(0.7, 0.6, 1.0), 0.4) * pow(rim, 3.0) * 0.55;
    } else if (matter == 1) {                            // NEEDLE
        light = mix(vec3(0.34, 0.37, 0.44), vec3(0.96, 0.98, 1.0), day * 0.35 + sky * 0.65);
        light += vec3(1.0) * gleam + tint.rgb * (0.25 + 0.65 * pow(rim, 1.5));
    } else if (matter == 2) {                            // WOOD
        float grain = soft(vec2(around * 26.0, along * 1.3)) * 0.65 + soft(vec2(around * 70.0, along * 3.0)) * 0.35;
        light = mix(vec3(0.10, 0.055, 0.035), vec3(0.50, 0.31, 0.18), grain * 0.65 + 0.25 * day) * (0.45 + 0.75 * day);
        light *= 1.0 - 0.55 * smoothstep(0.045, 0.02, abs(fract(around * 8.0) - 0.5) * 0.5);
        light += tint.rgb * pow(rim, 3.0) * 0.30;
    } else if (matter == 3) {                            // PAPER: lit from inside
        float rib = smoothstep(0.16, 0.06, abs(fract(along * 7.0) - 0.5));
        float flame = 0.85 + 0.15 * soft(vec2(t * 9.0, 3.0));
        light = tint.rgb * (1.15 - 0.45 * rim) * flame + vec3(1.0, 0.85, 0.55) * pow(1.0 - rim, 3.0) * 0.55 * max(tint.r, max(tint.g, tint.b));
        light *= 1.0 - 0.45 * rib;
    } else if (matter == 4) {                            // PETAL: across, then from its root to its tip
        float across = abs(around - 0.5) * 2.0;
        float vein = smoothstep(0.10, 0.02, across) + 0.5 * smoothstep(0.16, 0.05, abs(fract(across * 3.0 - along * 1.2) - 0.5));
        light = mix(tint.rgb * 0.16, tint.rgb * 0.95, 0.35 * day + 0.65 * smoothstep(0.1, 1.0, along));
        light = mix(light, vec3(0.45, 1.0, 0.55), 0.55 * (1.0 - smoothstep(0.0, 0.35, along)));
        light += tint.rgb * (0.45 * vein + 0.7 * smoothstep(0.75, 1.0, across)) + vec3(0.8) * gleam * 0.5;
    } else if (matter == 5) {                            // JADE: light goes into it, and clouds hang there
        float cloud = soft(vec2(cos(around * 6.2832), sin(around * 6.2832)) * 1.7 + vec2(along * 1.3, 4.0));
        light = mix(tint.rgb * 0.22, tint.rgb * 0.85 + vec3(0.10), cloud * 0.6 + 0.4 * day);
        light += tint.rgb * (0.35 + 0.25 * sin(t * 3.0 + along)) * (1.0 - rim) + vec3(0.9) * gleam + vec3(0.7, 1.0, 0.85) * pow(rim, 3.0) * 0.5;
    } else {                                             // VENOM: around goes once along the wave, along from its foot over its crest and down its back
        vec2 turn = vec2(cos(around * 6.2832), sin(around * 6.2832));
        float flow = soft(turn * 0.55 + vec2(0.0, along * 6.0 - t * 1.6)) * 0.6 + soft(turn * 1.2 + vec2(3.0, along * 13.0 - t * 2.6)) * 0.4;
        float crest = smoothstep(0.24, 0.0, abs(along - 0.46));
        light = mix(vec3(0.10, 0.02, 0.20), vec3(0.46, 0.17, 0.78), flow) * (0.55 + 0.6 * day);
        light = mix(light, tint.rgb, smoothstep(0.52, 0.72, flow) * 0.75);
        light = mix(light, mix(tint.rgb, vec3(0.92, 1.0, 0.94), 0.55), smoothstep(0.45, 0.95, crest * (0.55 + 0.75 * flow)));
        light += vec3(0.75, 0.6, 1.0) * gleam * 0.7 + tint.rgb * pow(rim, 3.0) * 0.35;
    }
    fragColor = vec4(light, 1.0) * tint.a;
}
