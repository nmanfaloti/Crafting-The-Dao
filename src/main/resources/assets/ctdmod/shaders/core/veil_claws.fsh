#version 150

// Peng: three claws of a tiger tear the screen, and it falls in strips. Behind it, the setting sun.
#moj_import <ctdmod:veil.glsl>

vec3 sunset(vec2 p) {
    float y = p.y + 0.5;
    vec3 c = mix(vec3(1.0, 0.50, 0.12), vec3(0.62, 0.07, 0.05), smoothstep(0.15, 0.75, y));
    c = mix(c, vec3(0.20, 0.02, 0.05), smoothstep(0.65, 1.15, y));
    vec2 sun = p - vec2(0.0, -0.06);
    float r = length(sun);
    c += vec3(1.0, 0.45, 0.12) * exp(-max(r - 0.2, 0.0) * 5.0) * 0.55;
    c = mix(c, mix(vec3(1.0, 0.62, 0.22), vec3(1.0, 0.93, 0.66), smoothstep(-0.2, 0.2, sun.y)), ink(r - 0.2));
    float bands = cloud(vec2(p.x * 1.6 + Time * 0.03, p.y * 9.0));
    c = mix(c, vec3(0.42, 0.04, 0.05), smoothstep(0.52, 0.72, bands) * 0.75);
    for (int i = 0; i < 3; i++) {
        float far = float(i);
        float top = -0.20 - 0.10 * far + 0.20 * (cloud(vec2(p.x * (1.7 + 0.5 * far) + far * 9.0, far)) - 0.5);
        c = mix(c, mix(vec3(0.50, 0.08, 0.05), vec3(0.07, 0.01, 0.02), far / 2.0), smoothstep(0.003, -0.003, p.y - top));
    }
    return c;
}

// Negative where the screen is torn.
float torn(vec2 p, float q) {
    vec2 f = turned(p, -0.50);
    float rough = (noise(f * vec2(9.0, 15.0)) - 0.5) * 0.026 + (noise(f * 46.0) - 0.5) * 0.010;
    float falls = smoothstep(0.46, 1.0, q);
    float d = 9.0;
    for (int i = 0; i < 3; i++) {
        float side = float(i) - 1.0;
        float goes = smoothstep(0.0, 0.15, q - 0.14 * float(i));
        float head = 1.0 - 1.95 * goes;
        float middle = side * 0.30 + 0.09 * f.y * f.y;
        float shape = smoothstep(0.0, 0.75, f.y - head) * smoothstep(1.02, 0.35, f.y);
        float u = f.x - middle;
        float grows = falls * (u * side > 0.0 ? 1.7 : 0.24);
        float w = 0.075 * shape * step(0.001, goes) + grows;
        d = min(d, abs(u) - w + rough + 0.20 * smoothstep(0.02, 0.0, w));
    }
    return d;
}

void main() {
    vec2 p = here();
    float q = Leaving > 0.5 ? 1.0 - Cover : Cover;
    float d = torn(p, q);
    float drop = smoothstep(0.46, 1.0, q);
    vec2 strip = p + vec2(0.0, drop * drop * 0.55);                                      // what is left of it slides down
    vec3 over = Leaving > 0.5 ? sunset(strip) : game(strip);
    vec3 under = Leaving > 0.5 ? game(p) : sunset(p);
    under *= 1.0 - 0.60 * exp(d * 26.0) * step(d, 0.0) * (1.0 - drop);                   // the shadow of the strips
    over *= 1.0 - 0.35 * exp(-d * 30.0) * step(0.001, q);
    float lip = smoothstep(0.013, 0.007, d) * step(0.001, q);
    over = mix(over, vec3(1.0, 0.88, 0.72), lip);
    over += vec3(1.0, 0.36, 0.08) * exp(-max(d, 0.0) * 42.0) * 0.55 * step(0.001, q) * (1.0 - drop);
    fragColor = vec4(mix(over, under, ink(d)), 1.0);
}
