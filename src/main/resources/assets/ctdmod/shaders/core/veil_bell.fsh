#version 150

// Shaolin: a great bell of bronze falls, and it is night. It rings, cracks, and breaks into light.
#moj_import <ctdmod:veil.glsl>

const float SIZE = 0.405;

float girth(float y) {
    float r = 0.57 - 0.05 * y + 0.17 * pow(clamp(-y, 0.0, 1.0), 4.0);
    return y > 0.45 ? 0.5475 * sqrt(max(0.0, 1.0 - pow((y - 0.45) / 0.42, 2.0))) : r;
}

float ridge(float y, float at, float w) {
    return smoothstep(w, 0.0, abs(y - at));
}

// What stands out on the bronze, for a turn round it and a height.
float relief(float a, float y) {
    float h = ridge(y, -0.90, 0.05) + ridge(y, -0.72, 0.025) + ridge(y, -0.10, 0.025) + ridge(y, 0.02, 0.025) + ridge(y, 0.47, 0.03);
    vec2 stud = vec2(a * 4.6, (y - 0.24) * 7.0);                                         // the rows of studs of a bell of a temple
    if (abs(stud.y) < 1.5) {
        h += 1.3 * smoothstep(0.34, 0.05, length(fract(stud + vec2(0.5, 0.5)) - 0.5));
    }
    vec2 lotus = vec2(a * 0.62, y + 0.42);                                               // where it is struck
    float turn = atan(lotus.y, lotus.x), r = length(lotus);
    float petals = 0.15 + 0.045 * abs(cos(turn * 4.0));
    h += 1.2 * ridge(r, petals, 0.022) + smoothstep(0.075, 0.055, r);
    h += 0.7 * ridge(abs(fract(a / 1.5708 + 0.5) - 0.5), 0.5, 0.03) * step(y, -0.12) * step(-0.70, y);
    return h;
}

vec4 bell(vec2 b, float warm) {
    float r = girth(b.y);
    float body = max(abs(b.x) - r, max(-1.0 - b.y, b.y - 0.868));
    float mouth = length(vec2(b.x / 0.74, (b.y + 1.0) / 0.10)) - 1.0;
    float ring = abs(length((b - vec2(0.0, 0.97)) * vec2(1.0, 0.85)) - 0.12) - 0.040;
    vec4 c = vec4(0);
    if (ring < 0.0) {
        c = vec4(mix(vec3(0.20, 0.10, 0.03), vec3(0.95, 0.62, 0.22), 0.5 + 0.5 * sin(b.x * 9.0 + b.y * 12.0 - 1.0)), 1);
    }
    if (mouth < 0.0) {
        c = vec4(vec3(0.05, 0.025, 0.01) + vec3(0.9, 0.45, 0.10) * warm * (1.0 + mouth) * 0.8, 1);
    }
    if (body < 0.0) {
        float across = clamp(b.x / r, -0.999, 0.999);
        float a = asin(across);
        float e = 0.012;
        float h = relief(a, b.y);
        vec2 slope = vec2(relief(a + e, b.y) - h, relief(a, b.y + e) - h) / e * 0.022;
        float lean = (girth(b.y + 0.02) - girth(b.y - 0.02)) / 0.04;
        vec3 n = normalize(vec3(across - slope.x, -lean * 0.8 - slope.y, sqrt(1.0 - across * across) + 0.05));
        float key = max(dot(n, normalize(vec3(-0.55, 0.60, 0.60))), 0.0);
        float rim = max(dot(n, normalize(vec3(0.95, 0.10, 0.12))), 0.0);
        float shine = pow(max(dot(n, normalize(vec3(-0.30, 0.34, 0.90))), 0.0), 28.0);
        vec3 bronze = mix(vec3(0.46, 0.25, 0.08), vec3(0.24, 0.30, 0.20), 0.45 * smoothstep(0.55, 0.75, cloud(vec2(a * 2.0, b.y * 3.0) + 4.0)));
        c = vec4(bronze * (0.16 + 1.25 * key) + vec3(1.0, 0.72, 0.30) * (shine * 0.9 + rim * rim * 0.55), 1);
        c.rgb += vec3(1.0, 0.55, 0.14) * warm * smoothstep(0.2, 1.2, h) * 0.35;
    }
    return c;
}

vec3 night(vec2 p, float rings) {
    float r = length(p);
    vec3 c = mix(vec3(0.17, 0.075, 0.02), vec3(0.018, 0.010, 0.012), smoothstep(0.1, 0.95, r));
    float wave = fract(r * 2.2 - Time * 0.75);
    c += vec3(1.0, 0.62, 0.20) * rings * (pow(wave, 9.0) + 0.5 * pow(fract(wave + 0.16), 14.0)) * exp(-r * 1.8) * 0.75;
    return c;
}

vec3 scene(vec2 p, float rings) {
    float shakes = sin(Time * 46.0) * 0.0022 * rings;
    vec4 b = bell((p - vec2(shakes, 0.0)) / SIZE, rings);
    return mix(night(p, rings), b.rgb, b.a);
}

void main() {
    vec2 p = here();
    if (Leaving < 0.5) {
        float falls = clamp(Cover / 0.58, 0.0, 1.0);
        float after = clamp((Cover - 0.58) / 0.42, 0.0, 1.0);
        float y = mix(1.02, 0.0, falls * falls) + 0.05 * sin(after * 9.4) * (1.0 - after) * step(0.58, Cover);
        float r = length(p);
        float front = after * 1.9;
        float hit = exp(-pow((r - front) * 9.0, 2.0)) * (1.0 - after) * step(0.001, after);
        vec3 c = game(p - p / max(r, 0.01) * hit * 0.08);
        float dark = smoothstep(0.0, 1.0, Cover * 1.15 + 0.25 * (p.y + 0.5) * Cover);    // it darkens from above, as it comes
        c = mix(c, night(p, smoothstep(0.55, 1.0, Cover)), max(dark * 0.86, smoothstep(0.55, 0.92, Cover)));
        c += vec3(1.0, 0.70, 0.28) * hit * 0.9;
        vec4 b = bell((p - vec2(sin(Time * 46.0) * 0.0022 * smoothstep(0.58, 0.6, Cover), y)) / SIZE, smoothstep(0.55, 1.0, Cover));
        fragColor = vec4(mix(c, b.rgb, b.a), 1);
        return;
    }
    float q = 1.0 - Cover;
    float flies = smoothstep(0.30, 1.0, q);
    vec2 back = p / (1.0 + 0.9 * flies);                                                 // the pieces fly towards the eyes
    vec3 s = shard(back * 5.5);
    vec3 own = hash(s.yz + 3.7);
    float far = length((s.yz + 0.5) / 5.5);
    float cracks = smoothstep(far - 0.15, far + 0.1, q * 4.2);
    float gone = clamp((flies * 1.9 - far * 0.55 - own.x * 0.35) * 1.5, 0.0, 1.0);
    float gap = 0.012 * cracks + gone * 0.95;
    vec3 c = scene(back + (own.xy - 0.5) * 0.05 * flies, 1.0 - flies) * (1.0 + (own.z - 0.35) * 1.1 * flies);
    float glow = exp(-max(s.x - gap, 0.0) * mix(26.0, 9.0, flies)) * cracks;
    c += vec3(1.0, 0.68, 0.24) * glow * (1.0 - 0.55 * gone) * 1.25;
    vec3 light = mix(vec3(1.0, 0.90, 0.58), game(p), smoothstep(0.34, 0.72, q));
    light += vec3(1.0, 0.72, 0.30) * exp(-length(p) * 2.5) * (1.0 - smoothstep(0.4, 1.0, q)) * 0.6;
    fragColor = vec4(mix(c, light, max(cracks * smoothstep(gap + 0.01, gap - 0.01, s.x), smoothstep(0.86, 1.0, q))), 1);
}
