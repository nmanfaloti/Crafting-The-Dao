#version 150
// What tools/models3d/forge_sculpt.py sculpts: bone, cloth, scales, burning rock, each lit in its own way. Opaque; it is born and
// dies by burning away.
uniform sampler2D Sampler0;                              // noise: masses, buds, detail
uniform float Temps;
uniform float Force;                                     // 0 nothing left, 1 whole
uniform float Ardeur;                                    // how hot its surface is, 0 to 1
uniform vec3 Element;
uniform vec3 Second;

in vec3 vue; in vec3 normale; in vec3 lieu; in vec2 relief; flat in int genre;
out vec4 fragColor;

vec3 grain(vec3 p, vec3 w) {
    return texture(Sampler0, p.yz).rgb * w.x + texture(Sampler0, p.xz + 0.31).rgb * w.y + texture(Sampler0, p.xy + 0.67).rgb * w.z;
}

vec3 lava(float h) {
    return mix(vec3(0.55, 0.05, 0.01), vec3(1.0, 0.42, 0.06), smoothstep(0.1, 0.5, h)) + vec3(0.6, 0.7, 0.5) * smoothstep(0.55, 1.0, h);
}

void main() {
    float far = length(vue);
    if (far < 1.6) discard;                              // never a wall right before the eye
    vec3 v = vue / far, n = normalize(normale);
    if (dot(n, v) > 0.0) n = -n;
    vec3 w = abs(normalize(cross(dFdx(lieu), dFdy(lieu)) + 1e-9));
    w /= w.x + w.y + w.z;
    vec3 g = grain(lieu * 0.35, w), fine = grain(lieu * 1.7, w);
    float worn = g.r * 0.7 + fine.g * 0.3;

    float left = worn - mix(0.12, 0.92, Force);
    if (Force < 0.995 && left > 0.0) discard;
    if (genre == 6 && lieu.y < -2.0 && lieu.y + 3.3 < 2.2 * worn + 0.35 * sin(Temps * 1.7 + lieu.x * 3.0)) discard;   // the cloak ends in smoke

    n = normalize(n + (fine - 0.5) * (genre == 7 || genre == 6 ? 0.55 : 0.22));
    float face = max(dot(n, -v), 0.0), rim = pow(1.0 - face, 3.0);
    float key = max(dot(n, normalize(vec3(0.35, 0.85, 0.30))), 0.0), fill = 0.35 * face;
    float hollow = relief.x * relief.x, lit = (0.16 + 0.85 * key + fill) * mix(0.12, 1.0, hollow);
    float shine = pow(max(dot(reflect(v, n), normalize(vec3(0.35, 0.85, 0.30))), 0.0), 24.0);
    vec3 c, glow = Element * rim * 0.9 * (0.3 + 0.7 * relief.x);

    if (genre == 0) {                                    // old bone
        c = mix(vec3(0.34, 0.25, 0.16), vec3(0.92, 0.85, 0.70), smoothstep(0.25, 0.65, worn + 0.35 * relief.x - 0.15)) * lit;
        c = mix(c, Element * 0.35, 0.35 * (1.0 - hollow)) + vec3(0.25) * shine * hollow;
    } else if (genre == 1) {                             // the dark inside, where a soul burns
        float flame = grain(vec3(lieu.x * 0.9, lieu.y * 0.6 - Temps * 0.22, lieu.z * 0.9), w).r;
        c = vec3(0.01);
        glow = Element * (smoothstep(0.40, 0.75, flame) * 0.9 + 0.10);
    } else if (genre == 2) {
        c = vec3(0.95, 0.88, 0.70) * (0.35 + 0.65 * lit) + vec3(0.6) * shine;
    } else if (genre == 3) {                             // an eye, or the fire in the cracks of a rock
        float beat = grain(lieu * 0.8 + vec3(0.0, Temps * 0.03, Temps * 0.02), w).r;
        c = vec3(0.0);
        glow = mix(Second * 1.5 + 0.25 * face, lava(0.15 + 1.1 * beat + 0.4 * Ardeur) * 1.4, step(0.001, Ardeur));
    } else if (genre == 4) {                             // horn and talons
        c = mix(vec3(0.20, 0.12, 0.05), vec3(0.92, 0.72, 0.38), smoothstep(0.2, 0.7, worn + 0.25 * relief.y)) * lit + vec3(0.7, 0.6, 0.4) * shine;
    } else if (genre == 5) {                             // mane: streaming light
        float strand = texture(Sampler0, vec2(atan(lieu.x, lieu.y) * 0.9, lieu.z * 0.10 + Temps * 0.10)).b;
        c = mix(Element * 0.35, Second, smoothstep(0.25, 0.75, strand * 0.7 + relief.y * 0.4)) * (0.10 + 0.50 * lit);
        glow = Second * (0.05 + 0.45 * pow(smoothstep(0.35, 0.85, strand), 2.0) * relief.x) + Element * rim * 0.45;
    } else if (genre == 6) {                             // cloth of night
        c = (vec3(0.050, 0.042, 0.070) + Element * 0.10) * (0.45 + 1.5 * lit) * (0.7 + 0.6 * worn);
        glow = Element * (rim * 1.0 + 0.45 * smoothstep(-1.2, -3.2, lieu.y) * worn) * relief.x;
    } else if (genre == 7) {                             // rock
        c = mix(vec3(0.05, 0.04, 0.04), vec3(0.36, 0.30, 0.26), smoothstep(0.3, 0.7, worn)) * lit;
        glow = lava(0.55) * Ardeur * (0.16 * (1.0 - relief.x) + 0.10 * smoothstep(0.5, 0.75, worn)) * 2.2 + mix(Element, lava(0.6), Ardeur) * rim * 0.8;
    } else if (genre == 8) {                             // scales: lacquer with metal edges
        float tone = smoothstep(0.35, 0.85, relief.x * 0.6 + 0.4 * worn);
        c = mix(Element * 0.04 + 0.006, Element * 0.50 + 0.05, tone * tone) * (0.25 + 1.0 * lit) + mix(Element, vec3(1.0), 0.55) * shine * 0.9;
        float run = texture(Sampler0, vec2(lieu.z * 0.07 + Temps * 0.16, 0.4 + 0.05 * lieu.x)).g;
        glow += Element * smoothstep(0.55, 0.80, run) * (1.0 - relief.x) * 1.6;            // light runs between them
    } else if (genre == 9) {
        c = mix(vec3(0.95, 0.78, 0.46), Element, 0.25) * (0.25 + 0.60 * lit) + vec3(0.4) * shine;
    } else {
        c = vec3(0.55, 0.06, 0.08) * (0.3 + lit) + vec3(0.6) * shine;
    }
    c += glow;
    if (Force < 0.995) c += mix(Element, vec3(1.0), 0.35) * smoothstep(-0.10, 0.0, left) * 1.8;
    fragColor = vec4(c, 1.0);
}
