#version 150

// The world of the Heavenly Demon (see EclipseSky.java): the sun is black, and its crown is all the light there is. Painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;                                      // 0 the sun is only hidden, 1 it opens

in vec3 direction;
out vec4 fragColor;

float noise(vec2 p) {
    return textureLod(Sampler0, p, 0.0).r;
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    vec3 c = mix(vec3(0.16, 0.022, 0.030), vec3(0.030, 0.006, 0.014), smoothstep(-0.15, 0.6, d.y));

    vec3 heart = normalize(vec3(0.0, mix(0.62, 0.52, Fury), -1.0));
    vec3 side = normalize(cross(heart, vec3(0.0, 1.0, 0.0)));
    vec3 over = cross(side, heart);
    float before = step(0.0, dot(d, heart));
    vec2 p = vec2(dot(d, side), dot(d, over)) / max(dot(d, heart), 0.05);
    float size = mix(0.23, 0.34, Fury);
    float far = length(p) / size;
    vec2 way = p / max(length(p), 0.0001);

    // clouds as torn cloth, red where the crown lights them; read in three directions so that no seam shows
    vec3 q = d * 0.42;
    float cloud = noise(q.xy + vec2(t * 0.0010, 0.13)) * 0.4 + noise(q.yz * 1.7 + vec2(0.31, t * 0.0013)) * 0.35 + noise(q.zx * 3.1 - vec2(t * 0.0017, 0.0)) * 0.25;
    float torn = smoothstep(0.44, 0.66, cloud);
    float near = exp(-0.55 * max(far - 1.0, 0.0)) * before;
    c = mix(c, vec3(0.018, 0.006, 0.010), torn * 0.75);
    c += vec3(0.70, 0.07, 0.06) * torn * (1.0 - torn) * 2.2 * (near + 0.08);

    // the crown: long tongues, by the direction from the heart
    float tongues = noise(way * 0.16 + vec2(t * 0.0022, -t * 0.0016)) * 0.6 + noise(way * 0.42 - vec2(t * 0.0030, 0.0)) * 0.4;
    float reach = mix(0.75, 1.7, Fury) * smoothstep(0.30, 0.75, tongues) + 0.10;
    float crown = exp(-max(far - 1.0, 0.0) / max(reach, 0.05) * 2.4) * step(1.0, far) * before;
    c += mix(vec3(0.95, 0.05, 0.05), vec3(1.0, 0.52, 0.30), pow(crown, 2.4)) * crown * 1.15;
    c += vec3(0.60, 0.05, 0.05) * near * 0.35;
    // a hair of white where the light is about to come back
    c += vec3(1.0, 0.75, 0.60) * smoothstep(0.045, 0.0, abs(far - 1.012)) * before * (0.75 + 0.25 * sin(t * 0.8));
    // the black sun itself; at the end veins of fire run on it
    vec3 disc = vec3(0.004, 0.001, 0.003);
    float vein = 1.0 - smoothstep(0.0, 0.035, abs(noise(p * 0.55 + vec2(t * 0.0008, 0.0)) - 0.5));
    disc += vec3(0.85, 0.06, 0.04) * vein * Fury * smoothstep(1.05, 0.3, far);
    c = mix(c, disc, smoothstep(1.008, 0.992, far) * before);

    // the void under all of it glows, far below
    float under = smoothstep(-0.05, -0.9, d.y);
    float lava = noise(d.xz / max(-d.y, 0.12) * 0.09 + vec2(t * 0.0006, 0.0));
    c = mix(c, vec3(0.05, 0.008, 0.012) + vec3(0.80, 0.12, 0.05) * smoothstep(0.55, 0.72, lava) * 0.7, under);
    fragColor = vec4(c, 1.0);
}
