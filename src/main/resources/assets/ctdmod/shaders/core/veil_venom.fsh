#version 150

// Tang: a mist of poison rises, and the eyes of the one who breathes it go wrong.
#moj_import <ctdmod:veil.glsl>

void main() {
    vec2 p = here();
    float sick = smoothstep(0.0, 0.55, Cover);
    float beat = 0.75 + 0.25 * sin(Time * 5.0);
    vec2 bend = vec2(sin(p.y * 9.0 + Time * 2.3) + 0.5 * sin(p.y * 21.0 - Time * 3.1), cos(p.x * 7.0 - Time * 1.9) + 0.5 * sin(p.x * 17.0 + Time * 2.7));
    float swirl = sick * 0.45 * exp(-dot(p, p) * 3.0) * sin(Time * 1.1);
    vec2 at = turned(p, swirl) + bend * 0.026 * sick;
    vec2 twice = vec2(0.030, 0.010) * sick * beat;                                       // it is seen twice
    vec3 a = game(at + twice), b = game(at - twice), m = game(at);
    vec3 seen = mix(m, vec3(a.r, 0.5 * (a.g + b.g), b.b), sick);
    seen = mix(seen, dot(seen, vec3(0.3, 0.6, 0.1)) * vec3(0.95, 0.80, 1.35), 0.55 * sick);
    seen *= 1.0 - sick * 0.75 * smoothstep(0.25, 1.05, length(p));

    vec2 w = p * 1.7 + vec2(0.0, -Time * 0.16);
    vec2 warp = vec2(cloud(w + vec2(Time * 0.10, 0)), cloud(w + vec2(5.2, -Time * 0.12)));
    float n = cloud(w * 1.15 + warp * 2.3);
    float curl = cloud(w * 2.1 - warp * 3.1 + 8.0);
    float rise = Cover * 1.95 - 0.42 - (Leaving > 0.5 ? 0.30 : 0.62 * (p.y + 0.5)) + (n - 0.5) * (Leaving > 0.5 ? 1.5 : 0.85);
    float thick = max(smoothstep(0.0, 0.42, rise), smoothstep(0.86, 0.98, Cover));
    vec3 mist = mix(vec3(0.17, 0.065, 0.25), vec3(0.47, 0.20, 0.62), smoothstep(0.30, 0.75, n));
    mist += vec3(0.62, 0.34, 0.85) * pow(smoothstep(0.45, 0.85, n), 2.0) * 0.35;
    float acid = smoothstep(0.44, 0.74, curl) * smoothstep(0.66, 0.38, n);
    mist += vec3(0.10, 0.62, 0.14) * acid * (0.55 + 0.20 * beat);
    mist *= 1.0 - 0.45 * smoothstep(0.3, 1.1, length(p));
    vec3 c = mix(seen, mist, thick);
    c += vec3(0.30, 0.95, 0.38) * smoothstep(0.0, 0.12, rise) * smoothstep(0.30, 0.10, rise) * 0.20 * (1.0 - smoothstep(0.8, 1.0, Cover));
    fragColor = vec4(mix(game(p), c, smoothstep(0.0, 0.08, Cover)), 1);
}
