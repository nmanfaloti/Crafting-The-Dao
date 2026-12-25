#version 150

// Matières des armes de la forge et de leurs pouvoirs. uv : x en travers (-1 à 1), y le long, en blocs depuis la garde.
// matiere : genre (13 plaque biseautée, 14 pièce), longueur de la pièce (x 2 blocs), matière (x 8), volutes gravées.
uniform sampler2D Sampler0;                              // bruit : masses, bourgeons, détail
uniform float Temps;
uniform float Chaleur;                                   // 0 froide ; le feu monte de la garde à la pointe jusqu'à 1
uniform float Rang;                                      // 0 mortel, 1 terrestre, 2 céleste, 3 divin
uniform float Clarte;
uniform float Proche;                                                 // rien ne se trace plus près de l'œil                                    // lumière du jour
uniform vec3 Element;                                   // couleur de l'élément

in vec3 vue; in vec3 normale; in vec2 uv; in vec4 matiere;
out vec4 fragColor;

vec3 grain(vec2 p) { return texture(Sampler0, p).rgb; }

// Atelier reflété par le métal : ciel, horizon sombre, sol, et deux bandes de lumière.
vec3 reflet(vec3 r, float poli) {
    float n = grain(r.xz * 0.35 + r.y * 0.2).r - 0.5;
    float h = r.y + n * 0.18;
    vec3 c = mix(vec3(0.16, 0.17, 0.15), vec3(0.055, 0.06, 0.08), smoothstep(-0.7, -0.02, h));
    c = mix(c, vec3(0.62, 0.76, 0.98), smoothstep(-0.02, 0.55, h));
    c += vec3(1.15, 1.10, 1.0) * smoothstep(0.30 * poli, 0.0, abs(r.x * 0.75 + r.z * 0.35 - 0.42 + n * 0.10)) * smoothstep(-0.2, 0.35, h);
    c += vec3(0.55, 0.65, 0.85) * smoothstep(0.16 * poli, 0.0, abs(r.x * 0.6 - r.z * 0.6 + 0.50)) * smoothstep(-0.4, 0.2, h);
    return c * mix(0.30, 1.0, Clarte);
}

float veines(float n, float net) { return pow(clamp(1.0 - abs(n - 0.5) * 4.0, 0.0, 1.0), net); }

// ---- matières des reliques
float bosses(vec2 p) { return grain(p * 0.9).r * 0.65 + grain(p * 2.3 + 0.37).b * 0.35; }

// Volute de nuage : distance au trait d'une spirale, 1 sur le trait
float volute(vec2 p, float sens) {
    float r = length(p), a = atan(p.y, p.x * sens) / 6.2832;
    float t = abs(fract(a + r * 3.4) - 0.5) * 2.0;
    return smoothstep(0.42, 0.16, t) * smoothstep(0.50, 0.44, r) * smoothstep(0.03, 0.08, r);
}

vec3 relique(int m, bool lame, float motifs, float longueur, inout vec3 n, vec3 v, float face, vec3 soleil) {
    if (m >= 25 && m != 30) {                                              // pouvoirs : 25 énergie, 26 roche, 27 néant, 28 ombre passée, 29 fumée, 31 esprit
        float l = max(dot(n, soleil), 0.0), jr = mix(0.35, 1.0, Clarte), b1 = grain(uv * vec2(0.24, 0.21) + 0.1).r, b2 = grain(uv * vec2(0.55, 0.48)).b;
        if (m == 25) return mix(Element, vec3(1.0), 0.18 + 0.55 * pow(face, 3.0)) * (0.88 + 0.16 * sin(Temps * 9.0 + uv.y * 5.0));
        if (m == 26) return mix(vec3(0.13, 0.115, 0.10), vec3(0.44, 0.40, 0.35), b1 * 0.5 + b2 * 0.5) * (0.40 + 0.75 * l) * jr + Element * veines(b1, 9.0) * 0.8;
        if (m == 27) return Element * pow(1.0 - face, 4.0) * 0.35;
        if (m == 28) return Element * (0.30 + 0.70 * pow(1.0 - face, 2.0));
        if (m == 29) return mix(vec3(0.10, 0.11, 0.14), mix(vec3(0.55), Element, 0.35), 0.25 + 0.5 * l + 0.4 * (b1 - 0.5)) * jr + Element * pow(1.0 - face, 3.0) * 0.25;
        return mix(Element * 0.55, vec3(1.0), 0.15 + 0.35 * b1) * (0.45 + 0.55 * l) + Element * (pow(1.0 - face, 2.5) * 0.8 + veines(b1, 8.0) * 0.6);
    }
    float x = abs(uv.x);
    float fil = lame ? smoothstep(0.71, 0.74, x) : 0.0;                   // biseau
    float trait = lame ? mix(0.42, 1.0, smoothstep(0.0, 0.035, abs(x - 0.725))) : 1.0;
    float vif = lame ? smoothstep(0.93, 1.0, x) : 0.0;
    vec2 q = vec2(uv.x * 0.10 + matiere.g, uv.y * 0.62);
    float g = grain(q).r, g2 = grain(q * 2.7 + 0.21).b, g3 = grain(q * vec2(0.6, 0.45) + 0.6).g;
    float grave = 0.0;
    if (motifs > 0.5 && fil < 0.5) {
        float cc = uv.y / longueur * motifs;
        if (cc > 0.0 && cc < motifs) grave = volute(vec2(uv.x * 0.72, fract(cc) - 0.5), mod(floor(cc), 2.0) * 2.0 - 1.0);
    }
    if (motifs > 98.5) {                                                   // écailles
        vec2 e = vec2(uv.x * 2.6, uv.y * 24.0);
        e.x += 0.5 * mod(floor(e.y), 2.0);
        vec2 f = fract(e) - vec2(0.5, 0.0);
        grave = smoothstep(0.40, 0.52, length(f * vec2(1.0, 0.9))) * 0.9;
    }
    float lum = 0.42 + 0.58 * max(dot(n, soleil), 0.0);
    float jour = mix(0.45, 1.10, Clarte);
    vec3 c;
    if (m <= 2 || m == 15) {                                               // fer, fer rouillé, acier, métal d'étoile
        n = normalize(n + (vec3(g, g2, g3) - 0.5) * (m == 2 ? 0.10 : 0.42) * (1.0 - 0.6 * fil));
        vec3 r = reflect(v, n);
        vec3 teinte = m == 2 ? vec3(0.92, 0.95, 0.98) : m == 15 ? vec3(0.42, 0.46, 0.72) : m == 0 ? vec3(0.80, 0.78, 0.76) : vec3(0.46, 0.46, 0.49);
        teinte = mix(teinte, m == 15 ? vec3(0.75, 0.85, 1.1) : vec3(0.92, 0.93, 0.96), fil);
        c = (reflet(r, 0.8) * 0.75 + vec3(0.22) * lum * jour) * teinte * mix(0.62, 1.08, smoothstep(0.30, 0.62, g * 0.6 + g2 * 0.4));
        float raie = smoothstep(0.030, 0.0, abs(fract(uv.y * 5.0 + uv.x * 0.9 + g3 * 2.0) - 0.5)) * step(0.55, g2);
        c += vec3(0.30) * raie * jour * teinte;
        if (m == 0) c = c * 0.85 + vec3(0.20, 0.19, 0.18) * lum * jour * (0.6 + 0.8 * g2);
        if (m <= 1) {
            float ro = (m == 0 ? 0.55 : 1.0) * smoothstep(m == 0 ? 0.55 : 0.50, m == 0 ? 0.68 : 0.60, grain(q * 1.3 + 0.77).r * 0.7 + g2 * 0.3);
            c = mix(c, vec3(0.30, 0.075, 0.035) * (0.5 + g2) * lum * jour * 1.5, ro * 0.85);
        }
        if (m == 2 && Rang > 3.5) c = c * 0.75 + vec3(0.50, 0.55, 0.74) * (0.45 + 0.55 * lum) * jour * (0.88 + 0.24 * g2) + vec3(0.45, 0.50, 0.95) * pow(1.0 - face, 2.0) * 0.4;   // argent de lune
        if (m == 15) c += vec3(0.10, 0.22, 0.60) * (0.25 + pow(1.0 - face, 2.0)) + vec3(0.45, 0.75, 1.0) * grave * 1.1;
        c += vec3(1.0) * pow(max(dot(r, soleil), 0.0), 34.0) * (0.35 + 0.6 * fil) * Clarte;
    } else if (m == 3 || m == 24) {                                        // jade : fil d'acier, ou fil de jade clair
        n = normalize(n + (vec3(g, g2, g3) - 0.5) * 0.20);
        vec3 r = reflect(v, n);
        c = mix(vec3(0.010, 0.095, 0.050), vec3(0.075, 0.43, 0.20), smoothstep(0.28, 0.68, g * 0.65 + g2 * 0.35)) * lum * jour * 1.25;
        c += reflet(r, 0.9) * vec3(0.10, 0.17, 0.12) + vec3(0.10, 0.75, 0.32) * pow(1.0 - face, 2.6) * 0.5;
        c += vec3(0.75, 1.0, 0.85) * pow(max(dot(r, soleil), 0.0), 40.0) * 0.8 * Clarte;
        c = mix(c, vec3(0.30, 1.0, 0.46) * (0.80 + 0.25 * sin(Temps * 2.0 + uv.y * 9.0)), grave * 0.85);
        c += vec3(0.05, 0.55, 0.20) * veines(g3, 7.0) * 0.5;
        vec3 bord = m == 3 ? (reflet(r, 0.7) * 0.8 + 0.22 * jour) * vec3(0.80, 0.93, 0.88) : mix(vec3(0.16, 0.85, 0.42), vec3(0.75, 1.0, 0.82), vif) * (0.55 + 0.5 * lum) * mix(0.8, 1.05, Clarte);
        c = mix(c, bord, fil);
    } else if (m == 4 || m == 5 || m == 16) {                              // cristal d'azur, cristal d'ombre, plume d'azur
        vec3 bas = m == 5 ? vec3(0.030, 0.008, 0.085) : vec3(0.045, 0.13, 0.44);
        vec3 haut = m == 5 ? vec3(0.30, 0.10, 0.62) : vec3(0.26, 0.58, 1.0);
        vec3 eclat = m == 5 ? vec3(0.80, 0.66, 1.0) : vec3(0.78, 0.95, 1.0);
        float pan = floor((grain(vec2(uv.x * 0.055, uv.y * 0.16) + 0.13).r * 1.1 + uv.x * 0.10 + 0.06 * sin(uv.y * 14.0)) * 9.0);
        float ton = fract(sin(pan * 91.7) * 437.5);
        n = normalize(n + (vec3(ton, fract(ton * 7.3), fract(ton * 3.1)) - 0.5) * 0.55);
        vec3 r = reflect(v, n);
        c = mix(bas, haut, ton * 0.65 + 0.25 * g) * mix(0.75, 1.0, Clarte) + reflet(r, 1.0) * (m == 5 ? 0.12 : 0.22);
        float cours = veines(grain(vec2(uv.x * 0.11, uv.y * 0.42 - Temps * 0.07) + 0.4).g, 10.0);
        c += eclat * cours * 0.85 + eclat * pow(1.0 - face, 3.0) * 0.5 + vec3(1.0) * pow(max(dot(r, soleil), 0.0), 40.0) * 0.8;
        if (lame) c = mix(c, mix(haut * 1.05, eclat, 0.35 + 0.65 * vif), fil * 0.80);
        c = mix(c, eclat, grave * 0.9);
        if (m == 16) c = mix(c, mix(vec3(0.20, 0.52, 1.0), vec3(0.72, 0.93, 1.0), x), 0.45) * mix(0.66, 1.0, smoothstep(0.0, 0.10, abs(uv.x))) * mix(0.72, 1.05, step(0.30, fract(uv.y * 34.0 - x * 1.6)));
    } else if (m == 6 || m == 11 || m == 17) {                             // or ciselé, bronze, plume d'or
        n = normalize(n + (vec3(g, g2, g3) - 0.5) * (m == 11 ? 0.24 : 0.08));
        vec3 r = reflect(v, n);
        vec3 t = m == 11 ? vec3(0.74, 0.50, 0.24) : vec3(1.18, 0.80, 0.27);
        c = reflet(r, 1.2) * t * 0.80 + t * vec3(0.36, 0.30, 0.20) * lum * jour;
        c *= mix(1.0, 0.45, grave) * mix(m == 11 ? 0.75 : 0.90, 1.05, smoothstep(0.25, 0.6, g2));
        c += vec3(1.0, 0.86, 0.5) * pow(max(dot(r, soleil), 0.0), 26.0) * (m == 11 ? 0.3 : 0.8) * Clarte;
        if (m == 6) {
            c += vec3(1.0, 0.55, 0.12) * grave * (0.25 + 0.55 * Chaleur);
            c = mix(c, mix(vec3(1.0, 0.70, 0.24), vec3(1.0, 0.95, 0.74), vif) * (0.72 + 0.30 * lum), fil * 0.85);
        }
        if (m == 17) c = mix(c, mix(vec3(0.95, 0.52, 0.12), vec3(1.0, 0.88, 0.50), x), 0.50) * mix(0.62, 1.0, smoothstep(0.0, 0.10, x)) * mix(0.72, 1.05, step(0.30, fract(uv.y * 34.0 - x * 1.6)));
    } else if (m == 7) {                                                   // acier solaire
        float f = grain(vec2(uv.x * 0.12, uv.y * 0.45 - Temps * 0.16)).r;
        float k = smoothstep(-1.0, 1.0, uv.x) * 0.7 + f * 0.55 - 0.12;
        c = mix(vec3(0.62, 0.13, 0.015), vec3(1.0, 0.45, 0.07), smoothstep(0.1, 0.55, k));
        c = mix(c, vec3(1.0, 0.86, 0.45), smoothstep(0.55, 1.05, k));
        c = c * (0.75 + 0.35 * lum) + vec3(1.0, 0.75, 0.35) * veines(f, 6.0) * 0.4;
        c = mix(c, vec3(1.0, 0.95, 0.74), max(fil * 0.55, vif));
        c = mix(c, vec3(1.0, 0.90, 0.55), grave * 0.7);
    } else if (m == 8) {                                                   // bois
        float f = grain(vec2(uv.x * 0.22, uv.y * 0.35) + 0.1).b;
        c = mix(vec3(0.085, 0.038, 0.018), vec3(0.36, 0.19, 0.095), f) * lum * jour * 1.15;
    } else if (m == 9 || m == 14) {                                        // lanière de cuir, cordelette : tours serrés
        float t = fract(uv.y * (m == 9 ? 26.0 : 44.0) + atan(n.z, n.x) / 6.2832);
        float b = sin(3.1416 * t);
        vec3 t0 = m == 9 ? vec3(0.27, 0.105, 0.060) : vec3(0.58, 0.46, 0.29);
        c = t0 * (0.22 + 0.95 * b * b) * (0.75 + 0.5 * g2) * lum * jour * 1.25;
    } else if (m == 10 && Rang > 3.5 && Rang < 4.5) {                      // nacre de lune
        n = normalize(n + (vec3(g, g2, g3) - 0.5) * 0.18);
        vec3 r = reflect(v, n);
        vec3 iris = 0.5 + 0.5 * cos(6.2832 * (vec3(0.0, 0.33, 0.67) + face * 0.9 + g * 0.8));
        c = mix(vec3(0.62, 0.66, 0.86), vec3(0.97, 0.97, 1.0), smoothstep(0.25, 0.65, g * 0.6 + g2 * 0.4)) * (0.35 + 0.65 * lum) * jour * 0.9;
        c = mix(c, c * (0.75 + 0.5 * iris), 0.55) + reflet(r, 0.9) * 0.22 + vec3(0.55, 0.60, 1.0) * pow(1.0 - face, 2.5) * 0.45;
    } else if (m == 10) {                                                  // os
        c = mix(vec3(0.42, 0.34, 0.22), vec3(0.88, 0.81, 0.64), smoothstep(0.25, 0.6, g * 0.6 + g2 * 0.4)) * lum * jour;
    } else if (m == 12 || m == 13) {                                       // étoffes
        float d = 0.55 + 0.45 * abs(dot(n, soleil));
        c = (m == 12 ? vec3(0.55, 0.045, 0.035) : Rang > 3.5 && Rang < 4.5 ? vec3(0.34, 0.36, 0.72) : vec3(0.115, 0.115, 0.135)) * d * (0.65 + 0.7 * g2) * jour * 1.2;
    } else if (m == 18) {                                                  // gemme habitée
        float i1 = grain(n.xy * 0.22 + Temps * 0.015).r;
        c = mix(Element * 0.35, Element, smoothstep(0.30, 0.65, i1)) + vec3(1.0) * (pow(face, 5.0) * 0.45 + pow(max(dot(reflect(v, n), soleil), 0.0), 50.0) * 0.8);
    } else if (m == 20) {                                                  // éclair : saute d'une image à l'autre
        float s = fract(sin(floor(Temps * 11.0) * 12.9 + floor(longueur * 40.0) * 4.7) * 43758.5);
        if (s < 0.30) discard;
        c = mix(vec3(0.45, 0.80, 1.0), vec3(1.0), 0.35 + 0.65 * s);
    } else {                                                               // flammes : 19 feu, 21 venin, 22 ombre, 23 or
        float k = uv.y / longueur;
        float f = grain(vec2(uv.x * 0.10 + matiere.g * 3.0, uv.y * 0.9 - Temps * 0.50)).r * 0.7 + grain(vec2(uv.x * 0.2, uv.y * 1.7 - Temps * 0.85)).b * 0.3;
        float corps = 1.0 - k * 0.75 - abs(uv.x) * 0.45 + (f - 0.5) * 1.5;
        if (corps < 0.18) discard;
        vec3 a0 = m == 30 ? Element * 0.75 : m == 19 ? vec3(0.90, 0.16, 0.02) : m == 21 ? vec3(0.03, 0.30, 0.13) : m == 22 ? vec3(0.10, 0.02, 0.26) : vec3(0.95, 0.42, 0.04);
        vec3 a1 = m == 30 ? mix(Element, vec3(1.0), 0.18) : m == 19 ? vec3(1.0, 0.52, 0.06) : m == 21 ? vec3(0.18, 0.72, 0.34) : m == 22 ? vec3(0.42, 0.16, 0.85) : vec3(1.0, 0.74, 0.20);
        vec3 a2 = m == 30 ? mix(Element, vec3(1.0), 0.75) : m == 21 ? vec3(0.62, 1.0, 0.72) : m == 22 ? vec3(0.78, 0.60, 1.0) : vec3(1.0, 0.93, 0.60);
        c = mix(mix(a0, a1, smoothstep(0.22, 0.42, corps)), a2, smoothstep(0.62, 0.90, corps));
    }
    return c * trait;
}

// ---- Heavenly Demon Sword: dark steel, panel of pale steel, and what tools/models3d/demon_sword_ink.py draws on them
uniform sampler2D Sampler1;                              // r ink, g hollows, b carved face
uniform mat4 Modele;

vec4 ink(vec2 p) { return texture(Sampler1, vec2((p.x + 0.2) / 0.4, (2.05 - p.y) / 2.8)); }

// m : 0 dark steel, 1 pale steel, 2 lacquer, 3 iron, 4 energy. uv : place on the sword, in blocks; for energy, across and along
vec3 demonSword(int m, float back, float seed, vec3 n, vec3 v, vec3 soleil) {
    vec3 red = vec3(0.70, 0.02, 0.05);
    if (m == 4) {
        float when = fract(Temps * 0.33 + seed * 5.7), torn = grain(vec2(uv.x * 0.10 + seed * 3.0, uv.y * 0.55 - Temps * 0.12)).r - 0.5;
        float lives = 1.0 - abs(uv.y - (when * 1.9 - 0.45)) / 0.42 - abs(uv.x) * 0.30 + torn * 1.1;
        if (lives < 0.10) discard;
        float heart = smoothstep(0.30, 0.62, lives - abs(uv.x) * 0.25);
        vec3 rim = mix(vec3(0.20, 0.05, 0.30), vec3(0.025, 0.0, 0.03), smoothstep(0.10, 0.24, lives));
        return mix(rim, mix(vec3(0.30, 0.0, 0.03), red, heart), heart);
    }
    float jour = mix(0.35, 1.0, Clarte), pixel = max(length(dFdx(uv)), length(dFdy(uv)));
    float near = smoothstep(0.016, 0.005, pixel);                          // too small to be read, the drawing fades instead of flickering
    vec4 d = ink(uv);
    float step1 = 0.0022;
    vec2 slope = vec2(dot(ink(uv + vec2(step1, 0.0)).rb - ink(uv - vec2(step1, 0.0)).rb, vec2(1.0)), dot(ink(uv + vec2(0.0, step1)).rb - ink(uv - vec2(0.0, step1)).rb, vec2(1.0)));
    if (back > 0.5) slope.x = -slope.x;
    n = normalize(n + normalize(mat3(Modele) * vec3(slope, 0.0001)) * length(slope) * 0.45 * near);
    float g = grain(uv * vec2(1.6, 0.5)).r, g2 = grain(uv * vec2(3.5, 1.2) + 0.3).b, brushed = grain(vec2(uv.x * 9.0, uv.y * 0.55)).b;
    float lum = 0.45 + 0.55 * max(dot(n, soleil), 0.0), face = clamp(-dot(n, v), 0.0, 1.0);
    vec3 r = reflect(v, n), c;
    if (m == 1) {
        c = vec3(0.60, 0.585, 0.60) * lum * jour * (0.84 + 0.32 * brushed) + reflet(r, 1.1) * 0.24;
        c *= mix(0.80, 1.05, smoothstep(0.30, 0.60, g));
    } else if (m == 2) {
        c = vec3(0.105, 0.095, 0.098) * lum * jour * (0.80 + 0.4 * brushed) + vec3(dot(reflet(r, 0.8), vec3(0.33))) * 0.10;
    } else {
        c = (m == 3 ? vec3(0.27, 0.262, 0.272) : vec3(0.215, 0.208, 0.218)) * lum * jour * (0.94 + 0.10 * brushed) + vec3(dot(reflet(r, 0.8), vec3(0.33))) * vec3(0.17, 0.165, 0.175);
        c *= mix(0.94, 1.03, smoothstep(0.30, 0.62, g2));
    }
    c += vec3(0.9) * pow(max(dot(r, soleil), 0.0), 38.0) * 0.45 * Clarte;
    c = mix(c, vec3(0.035, 0.028, 0.035), max(d.r, max(d.g, d.b) * 0.88) * mix(0.45, 0.94, near));
    return c + red * pow(1.0 - face, 3.0) * 0.22;                          // a trace of red all around it
}

// ---- plain weapons of the lowest rank: 0 steel, 1 sharpened steel, 2 darker steel, 3 brass, 4 leather, 5 varnished wood, 6 cord, 7 horsehair
// uv : across and along, in blocks; along a cord, in turns. matiere.g : tone of leather and hair
vec3 plainWeapon(int m, vec3 n, vec3 v, vec3 soleil) {
    float jour = mix(0.35, 1.0, Clarte), near = smoothstep(0.020, 0.004, max(length(dFdx(uv)), length(dFdy(uv))));
    vec3 g = grain(uv * vec2(1.7, 0.9) + 0.13) - 0.5, fine = (grain(uv * vec2(7.0, 5.0) + 0.37) - 0.5) * near;
    float lum = 0.40 + 0.60 * max(dot(n, soleil), 0.0), tone = matiere.g * 2.0;
    if (m <= 3) {
        float brushed = (grain(vec2(uv.x * 11.0, uv.y * 0.7)).b - 0.5) * near;
        n = normalize(n + g * (m == 1 ? 0.03 : 0.07) + brushed * 0.05);
        vec3 r = reflect(v, n);
        vec3 tint = m == 0 ? vec3(0.86, 0.89, 0.93) : m == 1 ? vec3(1.02, 1.04, 1.07) : m == 2 ? vec3(0.56, 0.58, 0.62) : vec3(0.92, 0.66, 0.31);
        vec3 c = (reflet(r, 1.2) * 0.52 + vec3(0.50, 0.50, 0.51) * lum * jour) * tint * (1.0 + 0.22 * brushed + 0.16 * g.r);
        return c + mix(vec3(1.0), tint, 0.4) * pow(max(dot(r, soleil), 0.0), 40.0) * 0.45 * Clarte;
    }
    vec3 r = reflect(v, n);
    float shine = pow(max(dot(r, soleil), 0.0), 14.0) * Clarte, side = pow(1.0 - clamp(-dot(n, v), 0.0, 1.0), 3.0);
    if (m == 4) {
        n = normalize(n + fine * 0.35);
        lum = 0.40 + 0.60 * max(dot(n, soleil), 0.0);
        return (0.40 + 0.60 * tone) * mix(vec3(0.125, 0.078, 0.052), vec3(0.225, 0.146, 0.098), clamp(0.5 + 1.1 * g.r + 0.8 * fine.g, 0.0, 1.0)) * lum * jour * 1.35 + vec3(0.30, 0.24, 0.20) * (shine * 0.35 + side * 0.12 * jour);
    }
    if (m == 5) {
        float rings = grain(vec2(uv.x * 2.6, uv.y * 0.22) + 0.41).b * 0.65 + grain(vec2(uv.x * 6.0, uv.y * 0.5)).r * 0.35;
        return mix(vec3(0.110, 0.034, 0.018), vec3(0.300, 0.115, 0.055), smoothstep(0.30, 0.68, rings)) * lum * jour * 1.35 + reflet(r, 0.9) * (0.07 + 0.16 * side) + vec3(1.0, 0.92, 0.85) * shine * 0.28;
    }
    if (m == 6) {
        float turn = abs(sin(3.1416 * uv.y)), strand = 0.5 + 0.5 * sin(uv.x * 900.0 + uv.y * 7.0);
        return vec3(0.270, 0.150, 0.090) * mix(0.62, mix(0.25, 1.15, turn), near) * mix(1.0, 0.78 + 0.34 * strand, near * 0.8) * lum * jour * 1.5 + vec3(0.30, 0.24, 0.20) * shine * 0.20 * turn;
    }
    float strand = grain(vec2(uv.x * 9.0 + g.g, uv.y * 0.6)).b;
    return vec3(0.400, 0.026, 0.026) * (0.55 + 0.45 * tone) * (0.60 + 0.7 * strand) * lum * jour * 1.25 + vec3(0.75, 0.25, 0.20) * shine * 0.18;
}


uniform float Fonte;
uniform float Naissance;
in float haut;

void main() {
    if (haut > Naissance) discard;                                         // la lame n'est pas encore née plus haut
    if (dot(vue, vue) < Proche * Proche) discard;
    vec3 v = normalize(vue), n = normalize(normale);
    if (dot(n, v) > 0.0) n = -n;
    float face = clamp(-dot(n, v), 0.0, 1.0);
    int genre = int(matiere.r * 255.0 / 16.0 + 0.5);
    vec3 soleil = normalize(vec3(-0.45, 0.80, 0.40));
    int m = int(matiere.b * 255.0 / 8.0 + 0.5);
    float motifs = 255.0 - floor(matiere.a * 255.0 + 0.5);
    fragColor = vec4(genre == 12 ? plainWeapon(m, n, v, soleil) : genre == 15 ? demonSword(m, motifs, matiere.g, n, v, soleil) : relique(m, genre == 13, motifs, matiere.g * 2.0, n, v, face, soleil), 1.0);
    if (Fonte > 0.0) {                                                     // métal chauffé par la forge, rouge puis blanc
        float t = clamp(Fonte * (0.75 + 0.5 * texture(Sampler0, uv * vec2(0.3, 0.5) + Temps * 0.02).r), 0.0, 1.0);
        vec3 braise = mix(vec3(0.45, 0.03, 0.01), vec3(1.0, 0.36, 0.05), smoothstep(0.0, 0.55, t));
        braise = mix(braise, vec3(1.0, 0.88, 0.55), smoothstep(0.5, 1.0, t));
        fragColor.rgb = mix(fragColor.rgb, braise * (0.62 + 0.5 * dot(fragColor.rgb, vec3(0.3, 0.5, 0.2)) + 0.25 * (1.0 - face)), min(1.0, Fonte * 1.6));
    }
    fragColor.rgb += (Element + 0.4) * smoothstep(0.09, 0.0, Naissance - haut);
}
