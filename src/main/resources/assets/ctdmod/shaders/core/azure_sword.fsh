#version 150

// The sword of the sky of the Namgung, from the size of an arm to that of a tower: steel, gold, silk and azure (see GreatSwords.java).
uniform float GameTime;
uniform vec4 Tint;                                       // the colour of its Qi; its alpha is how much of it is there
uniform float Heat;                                      // 0 at rest to 1: the light of its groove runs over all the blade

in vec3 eye;
in vec3 normal;
in vec2 skin;
out vec4 fragColor;

const float GUARD = 0.732;

// a cloud carved again and again: a scroll in each square
float carved(vec2 p) {
    vec2 q = fract(p) - 0.5;
    float turn = atan(q.y, q.x);
    float far = length(q);
    return smoothstep(0.10, 0.03, abs(fract(far * 3.2 - turn / 6.2832) - 0.5)) * smoothstep(0.50, 0.40, far);
}

void main() {
    vec3 v = normalize(eye);
    vec3 n = normalize(normal);
    n = dot(n, v) < 0.0 ? -n : n;
    vec3 sun = normalize(vec3(0.35, 0.80, 0.30));
    float day = 0.5 + 0.5 * dot(n, sun);
    float rim = pow(1.0 - max(dot(n, v), 0.0), 2.5);
    float gleam = pow(max(dot(reflect(-v, n), sun), 0.0), 22.0);
    vec3 r = reflect(-v, n);
    vec3 heaven = mix(vec3(0.30, 0.36, 0.46), vec3(0.72, 0.84, 1.0), smoothstep(-0.5, 0.7, r.y));
    float t = GameTime * 1200.0;
    int matter = int(skin.x * 4.0);
    float aside = (fract(skin.x * 4.0) - 0.5) / 0.45;    // -1 to 1
    float high = skin.y / GUARD;                         // of the blade
    vec3 light;
    if (matter == 0) {                                   // steel, a groove of light down its middle, clouds carved near the guard
        float off = abs(aside);
        light = heaven * (0.34 + 0.62 * day) + gleam;
        light *= 0.92 + 0.08 * sin(high * 180.0 + sin(aside * 9.0) * 2.0);
        float groove = smoothstep(0.31, 0.25, off);
        float lines = carved(vec2(aside * 1.7 + 0.5, high * 14.0)) * smoothstep(0.52, 0.62, high) * groove;
        float runs = 0.55 + 0.45 * sin(high * 9.0 + t * 1.6);
        vec3 azure = mix(Tint.rgb, vec3(0.90, 0.97, 1.0), 0.25 + 0.6 * smoothstep(0.16, 0.0, off));
        light = mix(light, light * 0.42, groove);
        light = mix(light, azure * (0.8 + 0.5 * runs), groove * smoothstep(0.20, 0.06, off) * (0.55 + 0.45 * Heat));
        light = mix(light, vec3(0.95, 0.76, 0.38) * (0.6 + 0.6 * day), clamp(lines + smoothstep(0.045, 0.02, abs(off - 0.33)) * step(0.02, high), 0.0, 1.0));
        light += vec3(0.55, 0.62, 0.72) * smoothstep(0.80, 1.0, off);
        light = mix(light, azure * 1.15, Heat * (0.28 + 0.30 * runs));
    } else if (matter == 1) {                            // gold
        light = vec3(0.88, 0.64, 0.27) * (0.32 + 0.80 * day) + vec3(1.0, 0.88, 0.58) * gleam + 0.18 * vec3(1.0, 0.8, 0.4) * heaven;
    } else if (matter == 2) {                            // blue silk, wound around it
        float wound = abs(fract(skin.y * 62.0 + atan(n.z, n.x) * 0.5) - 0.5);
        light = mix(vec3(0.05, 0.13, 0.34), vec3(0.70, 0.55, 0.26), smoothstep(0.10, 0.03, wound)) * (0.45 + 0.75 * day);
    } else {                                             // azure
        light = mix(Tint.rgb * 0.7, vec3(0.85, 0.96, 1.0), pow(max(dot(n, v), 0.0), 3.0) * 0.7) * (0.75 + 0.25 * sin(t * 2.0)) + gleam + 0.3 * Heat;
    }
    light += mix(Tint.rgb, vec3(0.92, 0.97, 1.0), 0.35) * rim * (0.30 + 0.70 * Heat);
    // the less of it there is, the more it is only light
    light = mix(mix(Tint.rgb, vec3(0.90, 0.97, 1.0), 0.35 + 0.6 * rim), light, smoothstep(0.0, 1.0, Tint.a));
    fragColor = vec4(light, 1.0) * Tint.a;
}
