#version 150

// Vortex d'orage : une tranche horizontale du volume. R = masses, G = bourgeons, B = détail (texture raccordable).
uniform sampler2D Sampler0;
uniform float Temps;
uniform vec4 Forme;                      // rayon, trou central, densité, éclair
uniform float Dore;

in vec2 plan;
in float hauteur;
in float couche;
out vec4 fragColor;

float masses(vec2 q, float z) {
    vec2 d = vec2(0.61, 0.35) * z;
    float a = texture(Sampler0, (q + d) / 36.0).r;
    float b = texture(Sampler0, (q.yx * 1.03 - d.yx * 1.7) / 41.0 + 0.37).r;
    return mix(a, b, 0.42) * 0.86 + texture(Sampler0, (q - d) / 19.0).b * 0.14;
}

void main() {
    float r = length(plan);
    float rayon = Forme.x, trou = Forme.y;
    float bord = clamp((rayon - r) / 9.0, 0.0, 1.0) * clamp((r - trou) / 4.0, 0.0, 1.0);
    if (bord <= 0.0) discard;

    float w = atan(plan.y, plan.x) + 7.5 / (r * 0.16 + 1.0) + Temps * 0.22;
    vec2 q = r * vec2(cos(w), sin(w));
    float z = hauteur * 1.5 - Temps * 0.35;
    float n = masses(q, z);
    float n2 = masses(q + vec2(-1.1, 0.7), z - 1.7);
    float bi = texture(Sampler0, (q + n * 2.0 + vec2(0.4, -0.3) * z) / 28.0).g;
    float loin = clamp(1.0 - length(dFdx(plan) + dFdy(plan)) * 6.0, 0.0, 1.0);   // pas de grain au loin
    float fin = mix(0.5, texture(Sampler0, q / 16.0 + z * 0.03).b, loin);

    float bras = cos(w * 3.0 + r * 0.10) * 0.5 + 0.5;
    float haut = clamp(1.0 - abs((hauteur - 0.8) / (bras * 3.2 + 2.6)), 0.0, 1.0);
    float forme = n * 1.5 + bi * 0.40 + bras * 0.24 + haut * 0.55 + (fin - 0.5) * 0.12 - 1.34;
    float d = smoothstep(0.0, 0.34, forme) * bord * clamp(haut * 5.0, 0.0, 1.0);
    float alpha = (1.0 - exp(-d * Forme.z * 0.62)) * couche;
    if (alpha < 0.004) discard;

    float relief = clamp((n - n2) * 3.2 + (bi - 0.5) * 0.7 + (fin - 0.5) * 0.18 + 0.40, 0.0, 1.0);
    vec3 col = mix(vec3(0.060, 0.036, 0.13), vec3(0.34, 0.24, 0.55), pow(relief, 1.5));
    col *= mix(0.80, 1.15, clamp(0.5 - hauteur * 0.12, 0.0, 1.0));     // dessous éclairé par l'œil

    float zone = texture(Sampler0, plan / 95.0 + 0.21).r;
    vec3 teinte = mix(vec3(0.56, 0.26, 1.0), vec3(1.0, 0.66, 0.30), smoothstep(0.44, 0.58, zone));
    float foyer = clamp((texture(Sampler0, (plan + Temps * vec2(1.5, -0.8)) / 62.0).r - 0.52) * 5.0, 0.0, 1.0);
    float centre = pow(clamp(1.0 - (r - trou) / 7.0, 0.0, 1.0), 2.0);
    col += teinte * (foyer * sqrt(foyer) * Forme.w * 0.30 * (relief * 0.8 + 0.2) + centre * 0.34 * relief);
    col = mix(col, vec3(1.0, 0.78, 0.46) * (0.55 + relief * 0.5), Dore * 0.7);
    fragColor = vec4(col, alpha);
}
