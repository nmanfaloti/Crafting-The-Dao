#version 150

// Matières des armes de la forge et de leurs pouvoirs. uv : x en travers (-1 à 1), y le long, en blocs depuis la garde.
// matiere : genre (12 arme mortelle, 14 pouvoir, 15 épée démoniaque), longueur de la pièce (x 2 blocs), matière (x 8), 255 - motifs.
uniform sampler2D Sampler0;                              // bruit : masses, bourgeons, détail
uniform float Temps;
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

// ---- pouvoirs : 25 énergie, 26 roche, 28 ombre passée (Pouvoirs.java)
vec3 pouvoir(int m, vec3 n, float face, vec3 soleil) {
    if (m == 25) return mix(Element, vec3(1.0), 0.18 + 0.55 * pow(face, 3.0)) * (0.88 + 0.16 * sin(Temps * 9.0 + uv.y * 5.0));
    if (m == 28) return Element * (0.30 + 0.70 * pow(1.0 - face, 2.0));
    float b1 = grain(uv * vec2(0.24, 0.21) + 0.1).r, b2 = grain(uv * vec2(0.55, 0.48)).b;
    return mix(vec3(0.13, 0.115, 0.10), vec3(0.44, 0.40, 0.35), b1 * 0.5 + b2 * 0.5) * (0.40 + 0.75 * max(dot(n, soleil), 0.0)) * mix(0.35, 1.0, Clarte) + Element * veines(b1, 9.0) * 0.8;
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

// ---- plain weapons of the lowest rank: 0 steel, 1 sharpened steel, 2 darker steel, 3 brass, 4 leather, 5 varnished wood, 6 cord, 7 horsehair, 8 lacquer
// of any colour: 9 varnish, 10 wound silk, 11 loose threads, 12 metal, 13 jade, 14 light, 15 cloth, 16 clear stone, 17 wood, 18 clear stone where Qi moves; the colour is in matiere.ga, on 16 bits
// uv : across and along, in blocks; along a cord, in turns. matiere.g : tone of leather and hair
vec3 dyed(int m, vec3 n, vec3 v, vec3 soleil) {
    int told = int(matiere.g * 255.0 + 0.5) * 256 + 255 - int(matiere.a * 255.0 + 0.5);
    vec3 dye = vec3(float(told / 2048) / 31.0, float((told / 32) % 64) / 63.0, float(told % 32) / 31.0);
    float jour = mix(0.35, 1.0, Clarte), near = smoothstep(0.020, 0.004, max(length(dFdx(uv)), length(dFdy(uv))));
    vec3 g = grain(uv * vec2(1.7, 0.9) + 0.13) - 0.5;
    float side = pow(1.0 - clamp(-dot(n, v), 0.0, 1.0), 3.0);
    if (m == 14) return dye * (1.0 + 0.22 * sin(Temps * 2.2 + uv.y * 7.0 + g.r * 9.0)) + dye * dye * 0.35;
    float lum = 0.40 + 0.60 * max(dot(n, soleil), 0.0);
    if (m == 12) {
        float brushed = (grain(vec2(uv.x * 11.0, uv.y * 0.7)).b - 0.5) * near;
        n = normalize(n + g * 0.06 + brushed * 0.05);
        vec3 r = reflect(v, n), tint = dye * 1.12;
        return (reflet(r, 1.2) * 0.52 + vec3(0.50) * lum * jour) * tint * (1.0 + 0.20 * brushed + 0.14 * g.r) + mix(vec3(1.0), tint, 0.5) * pow(max(dot(r, soleil), 0.0), 40.0) * 0.35 * Clarte;
    }
    vec3 r = reflect(v, n);
    float shine = max(dot(r, soleil), 0.0);
    if (m == 9) return dye * (1.0 + 0.22 * g.r) * lum * jour * 1.12 + reflet(r, 0.7) * (0.03 + 0.16 * side) + vec3(1.0, 0.97, 0.94) * pow(shine, 60.0) * 0.22 * Clarte;
    if (m == 10) {
        float turn = abs(sin(3.1416 * uv.y)), strand = 0.5 + 0.5 * sin(uv.x * 900.0 + uv.y * 7.0);
        return dye * mix(0.72, mix(0.34, 1.12, turn), near) * mix(1.0, 0.84 + 0.26 * strand, near * 0.8) * lum * jour * 1.2 + mix(dye, vec3(1.0), 0.4) * pow(shine, 14.0) * 0.14 * turn * Clarte;
    }
    if (m == 11) return dye * (0.72 + 0.55 * grain(vec2(uv.x * 9.0 + g.g, uv.y * 0.6)).b) * lum * jour * 1.2 + mix(dye, vec3(1.0), 0.3) * pow(shine, 14.0) * 0.16 * Clarte;
    if (m == 16 || m == 18) {
        vec3 cut = normalize(floor(n * 2.6 + 0.5) + n * 0.35);
        vec3 back = reflect(v, cut);
        float through = 0.5 - 0.5 * dot(cut, soleil);
        vec3 inside = dye * (0.22 + 1.25 * through * through + 0.45 * pow(max(-dot(cut, v), 0.0), 6.0));
        if (m == 18) {
            vec2 deep = uv * 2.6 + v.xy * 0.05;                                       // seen through the stone, it slides behind its face
            float smoke = grain(deep + vec2(Temps * 0.008, -Temps * 0.013)).r * 0.6 + grain(deep * 1.4 - vec2(Temps * 0.011, Temps * 0.006)).r * 0.4;
            float beat = 0.72 + 0.28 * sin(Temps * 1.6 - uv.y * 22.0);                // a slow breath, that runs along the long ones
            vec3 light = mix(dye, vec3(1.0), 0.16);
            inside = inside * 0.62 + light * smoothstep(0.42, 0.70, smoke) * 0.95 * beat + dye * 0.12 * beat;
            float sweep = fract(Temps * 0.19) * 5.0 - 1.0;                            // now and then a gleam crosses it
            inside += vec3(1.0, 0.97, 0.94) * exp(-pow((dot(cut, normalize(vec3(0.7, 0.6, 0.35))) - sweep) * 5.0, 2.0)) * 0.45;
            return inside * mix(0.85, 1.0, Clarte) + reflet(back, 0.35) * (0.12 + 0.35 * side) + vec3(1.0) * pow(max(dot(back, soleil), 0.0), 24.0) * 0.9 * Clarte;
        }
        return inside * mix(0.55, 1.0, Clarte) + reflet(back, 0.35) * (0.12 + 0.35 * side) + vec3(1.0) * pow(max(dot(back, soleil), 0.0), 24.0) * 0.9 * Clarte;
    }
    if (m == 17) {
        float fibre = grain(vec2(uv.x * 7.0 + g.r * 0.15, uv.y * 0.35)).b, pore = grain(vec2(uv.x * 26.0, uv.y * 1.1)).g;
        return dye * (0.68 + 0.52 * fibre) * (1.0 - 0.30 * smoothstep(0.58, 0.75, pore) * near) * lum * jour * 1.2 + reflet(r, 0.8) * (0.02 + 0.10 * side) + vec3(1.0, 0.95, 0.88) * pow(shine, 26.0) * 0.14 * Clarte;
    }
    if (m == 13) return dye * (0.62 + 0.45 * lum + 0.35 * g.r) * jour + mix(dye, vec3(1.0), 0.6) * side * 0.30 * jour + vec3(1.0) * pow(shine, 90.0) * 0.55 * Clarte;
    return dye * (1.0 + 0.05 * sin(uv.x * 1900.0) * near + 0.05 * sin(uv.y * 1900.0) * near + 0.16 * g.r) * lum * jour * 1.12;
}

vec3 plainWeapon(int m, vec3 n, vec3 v, vec3 soleil) {
    float jour = mix(0.35, 1.0, Clarte), near = smoothstep(0.020, 0.004, max(length(dFdx(uv)), length(dFdy(uv))));
    vec3 g = grain(uv * vec2(1.7, 0.9) + 0.13) - 0.5, fine = (grain(uv * vec2(7.0, 5.0) + 0.37) - 0.5) * near;
    float lum = 0.40 + 0.60 * max(dot(n, soleil), 0.0), tone = matiere.g * 2.0;
    if (m >= 9) return dyed(m, n, v, soleil);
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
    if (m == 8) {                                                          // lacquer: almost black, a little red in the light, and deep reflections
        n = normalize(n + g * 0.02);
        r = reflect(v, n);
        return vec3(0.060, 0.010, 0.014) * (0.8 + 0.5 * g.r) * lum * jour * 1.6 + reflet(r, 0.6) * (0.04 + 0.22 * side) + vec3(1.0, 0.95, 0.92) * pow(max(dot(r, soleil), 0.0), 160.0) * 0.30 * Clarte;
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
    fragColor = vec4(genre == 12 ? plainWeapon(m, n, v, soleil) : genre == 15 ? demonSword(m, motifs, matiere.g, n, v, soleil) : pouvoir(m, n, face, soleil), 1.0);
    if (Fonte > 0.0) {                                                     // métal chauffé par la forge, rouge puis blanc
        float t = clamp(Fonte * (0.75 + 0.5 * texture(Sampler0, uv * vec2(0.3, 0.5) + Temps * 0.02).r), 0.0, 1.0);
        vec3 braise = mix(vec3(0.45, 0.03, 0.01), vec3(1.0, 0.36, 0.05), smoothstep(0.0, 0.55, t));
        braise = mix(braise, vec3(1.0, 0.88, 0.55), smoothstep(0.5, 1.0, t));
        fragColor.rgb = mix(fragColor.rgb, braise * (0.62 + 0.5 * dot(fragColor.rgb, vec3(0.3, 0.5, 0.2)) + 0.25 * (1.0 - face)), min(1.0, Fonte * 1.6));
    }
    fragColor.rgb += (Element + 0.4) * smoothstep(0.09, 0.0, Naissance - haut);
}
