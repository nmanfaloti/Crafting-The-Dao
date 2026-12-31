#version 150

// The spears of an army that is not there: lacquer, gold, steel, red horsehair and the cloth of the banners. They come and go whole, as light.
uniform float GameTime;
uniform vec4 Tint;                                       // the colour of their Qi; its alpha is how much of them is there
uniform float Heat;                                      // 0 cold to 1: the blade burns with that Qi

in vec3 eye;
in vec3 normal;
in vec2 skin;
out vec4 fragColor;

void main() {
    vec3 v = normalize(eye);
    vec3 n = normalize(normal);
    n = dot(n, v) < 0.0 ? -n : n;                        // a cloth has two sides
    vec3 sun = normalize(vec3(0.35, 0.80, 0.30));
    float day = 0.5 + 0.5 * dot(n, sun);
    float rim = pow(1.0 - max(dot(n, v), 0.0), 2.5);
    float gleam = pow(max(dot(reflect(-v, n), sun), 0.0), 18.0);
    int matter = int(skin.x * 5.0);
    vec3 light;
    float glow = 0.0;
    if (matter == 0) {                                   // wood under red lacquer
        light = vec3(0.34, 0.055, 0.05) * (0.45 + 0.95 * day) + 0.25 * gleam;
        glow = 0.25;
    } else if (matter == 1) {                            // gold
        light = vec3(0.86, 0.60, 0.24) * (0.35 + 0.85 * day) + vec3(1.0, 0.85, 0.5) * gleam;
        glow = 0.35;
    } else if (matter == 2) {                            // steel, brighter to its point
        float point = smoothstep(0.76, 1.0, skin.y);
        light = vec3(0.70, 0.74, 0.80) * (0.35 + 0.75 * day) + vec3(1.0) * gleam;
        light = mix(light, mix(Tint.rgb, vec3(1.0, 0.93, 0.86), 0.45 + 0.55 * point), Heat * (0.45 + 0.55 * point));
        glow = 1.0;
    } else if (matter == 3) {                            // horsehair
        float hair = 0.75 + 0.25 * sin(atan(n.z, n.x) * 22.0);
        light = vec3(0.80, 0.09, 0.08) * (0.45 + 0.75 * day) * hair;
        glow = 0.5;
    } else {                                             // cloth: a pale border, and one broad sign of the family in its middle
        float across = (skin.x - 0.9) / 0.08 * 2.0;      // -1 to 1
        float border = smoothstep(0.80, 0.86, abs(across)) + smoothstep(0.055, 0.030, abs(skin.y - 0.03));
        vec2 p = vec2((skin.y - 0.48) * 2.1, across);
        float ring = smoothstep(0.075, 0.045, abs(length(p) - 0.52));
        float spear = smoothstep(0.075, 0.045, abs(p.x)) * step(abs(p.y), 0.60);
        float leaf = smoothstep(0.04, 0.0, abs(p.x) - 0.16 * smoothstep(0.62, 0.36, p.y) * step(0.22, p.y));
        float sign_ = clamp(ring + spear + leaf * step(0.22, p.y) * step(p.y, 0.62), 0.0, 1.0);
        light = mix(vec3(0.62, 0.07, 0.07), vec3(0.93, 0.74, 0.42), clamp(border + sign_, 0.0, 1.0)) * (0.40 + 0.80 * day);
        glow = 0.3;
    }
    light += mix(Tint.rgb, vec3(1.0, 0.92, 0.85), 0.35) * rim * glow * (0.35 + 0.65 * Heat);
    // the less of it there is, the more it is only light
    light = mix(mix(Tint.rgb, vec3(1.0, 0.9, 0.82), 0.4 + 0.6 * rim), light, smoothstep(0.0, 1.0, Tint.a));
    fragColor = vec4(light, 1.0) * Tint.a;
}
