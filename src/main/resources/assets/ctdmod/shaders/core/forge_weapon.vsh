#version 150
in vec3 Position; in vec2 UV0; in vec4 Color; in vec3 Normal;
uniform mat4 ModelViewMat; uniform mat4 ProjMat;
uniform vec2 Lame;                                                   // hauteur du pied de la lame, et combien de fois elle est plus longue
uniform mat4 Forme;                                                  // à la forge : largeur de la pièce en neuf points, de la poignée à la pointe
uniform float Voile;                                                 // à la forge : lame tordue par les coups
uniform vec2 Bornes;                                                 // bas et haut du modèle
uniform mat4 Modele;                                                 // du modèle vers la caméra
out vec3 vue; out vec3 normale; out vec2 uv; out vec4 matiere; out float haut;
void main() {
    float y = Position.y + max(0.0, Position.y - Lame.x) * (Lame.y - 1.0);
    float k = clamp((Position.y - Bornes.x) / (Bornes.y - Bornes.x), 0.0, 1.0) * 8.0;
    int i = min(int(k), 7);
    float large = mix(Forme[i / 4][i % 4], Forme[(i + 1) / 4][(i + 1) % 4], smoothstep(0.0, 1.0, k - float(i)));
    vec4 p = Modele * vec4(Position.x * large, y, Position.z * mix(1.0, large, 0.5) + Voile * (1.0 - pow(k / 4.0 - 1.0, 2.0)) * (Bornes.y - Bornes.x), 1.0);
    gl_Position = ProjMat * ModelViewMat * p;
    vue = p.xyz; normale = mat3(Modele) * Normal; uv = UV0; matiere = Color; haut = Position.y;
}
