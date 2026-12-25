// Modèles d'essence des armes forgées : un motif par élément, un fini par qualité, la flamme sur le contour.
// Pour un nouvel élément : une fonction qui rend de 0 à 1 au point p, et une ligne dans motif().
// p : x en travers de la lame (-1 à 1), y en blocs de la poignée vers la pointe. Tout se lit dans le bruit de Sampler0.
uniform float Qualite;                                   // 0 pas forgée, 1 grossière, 2 commune, 3 fine, 4 supérieure, 5 parfaite
uniform float Nature;                                    // 0 aucune, 1 bois, 2 feu, 3 terre, 4 métal, 5 eau
uniform vec3 Teinte;                                     // couleur de l'élément
uniform vec3 Flamme;                                     // couleur de la flamme qui l'a chauffée, noire sans elle

float filet(float d, float e) { return smoothstep(e, e * 0.25, abs(d)); }

// Une liane monte le long de la lame, avec ses nervures.
float bois(vec2 p) {
    float tige = p.x - 0.45 * sin(p.y * 8.0);
    float feuille = filet(fract(p.y * 10.0 - abs(tige) * 1.5) - 0.5, 0.16) * smoothstep(0.65, 0.10, abs(tige));
    return (filet(tige, 0.16) + 0.7 * feuille) * (0.40 + 0.60 * smoothstep(0.2, 1.0, sin(p.y * 5.0 - Temps * 1.8)));
}

// Des langues de feu grimpent.
float feu(vec2 p) {
    float n = texture(Sampler0, vec2(p.x * 0.13, p.y * 0.55 - Temps * 0.20)).r * 0.6 + texture(Sampler0, vec2(p.x * 0.27 + 0.4, p.y * 1.2 - Temps * 0.42)).b * 0.4;
    return smoothstep(0.50, 0.78, n + 0.10 * abs(p.x));
}

// La roche se fend, la lumière respire dans les fissures.
float terre(vec2 p) {
    float n = texture(Sampler0, p * vec2(0.12, 0.42) + 0.3).r, m = texture(Sampler0, p * vec2(0.25, 0.9) + 0.7).b;
    return max(filet(n - 0.5, 0.055), 0.8 * filet(m - 0.5, 0.050)) * (0.70 + 0.30 * sin(Temps * 1.5 + n * 25.0));
}

// Des runes droites, qu'un éclat parcourt.
float metal(vec2 p) {
    vec2 c = vec2(abs(p.x) * 2.0, p.y * 9.0), f = fract(c) - 0.5;
    float h = fract(sin(dot(floor(c), vec2(12.9, 78.2))) * 43758.5);
    float rune = h > 0.6 ? filet(f.x, 0.14) : h > 0.3 ? filet(f.y, 0.14) : 0.0;
    float eclat = filet(fract(p.y * 0.7 + p.x * 0.10 - Temps * 0.30) - 0.5, 0.10);
    return rune * (0.25 + 0.75 * eclat) + 0.55 * eclat;
}

// Les reflets d'une eau qui descend.
float eau(vec2 p) {
    float n = texture(Sampler0, vec2(p.x * 0.10, p.y * 0.40 + Temps * 0.06)).r, m = texture(Sampler0, vec2(p.x * 0.14 + 0.5, p.y * 0.55 + Temps * 0.10)).g;
    return filet(n - m, 0.055) + 0.25 * smoothstep(0.45, 0.65, n);
}

float motif(vec2 p) {
    if (Nature < 0.5) return 0.0;
    if (Nature < 1.5) return bois(p);
    if (Nature < 2.5) return feu(p);
    if (Nature < 3.5) return terre(p);
    if (Nature < 4.5) return metal(p);
    return eau(p);
}

vec3 essence(vec3 c, vec2 p, float face) {
    if (Qualite < 0.5) return c;
    if (Qualite < 1.5) {                                 // grossière : terne et piquée
        float n = texture(Sampler0, p * vec2(0.22, 1.1)).b;
        return mix(c, vec3(dot(c, vec3(0.3, 0.5, 0.2))) * vec3(0.78, 0.70, 0.62), 0.65) * mix(0.45, 0.95, smoothstep(0.38, 0.52, n));
    }
    float contour = pow(1.0 - face, 2.5);
    vec3 feuDuContour = dot(Flamme, Flamme) > 0.0 ? Flamme : Teinte;
    if (Qualite < 2.5) return c + feuDuContour * contour * 0.20;
    float force = (Qualite - 2.0) / 3.0;
    float m = clamp(motif(p), 0.0, 1.0) * mix(0.35, 0.95, force);
    c = mix(c, Teinte * (0.55 + 0.60 * m) + vec3(1.0, 0.93, 0.78) * pow(m, 4.0) * 0.40, min(1.0, m * 1.2) * 0.85);
    c += feuDuContour * contour * (0.35 + 0.65 * force) * (0.85 + 0.15 * sin(Temps * 3.0));
    if (Qualite > 4.5) {                                 // parfaite : une onde de lumière part de la garde, des points d'or s'allument
        float onde = filet(fract(p.y * 0.45 - Temps * 0.22) - 0.5, 0.05);
        vec2 q = vec2(p.x * 3.0, p.y * 16.0), f = fract(q) - 0.5;
        float h = fract(sin(dot(floor(q), vec2(127.1, 311.7))) * 43758.5);
        float etoile = smoothstep(0.22, 0.0, length(f)) * smoothstep(0.90, 1.0, sin(Temps * 1.7 + h * 40.0));
        c += mix(feuDuContour, vec3(1.0, 0.92, 0.70), 0.6) * onde * 0.55 + vec3(1.0, 0.88, 0.55) * etoile;
    }
    return c;
}
