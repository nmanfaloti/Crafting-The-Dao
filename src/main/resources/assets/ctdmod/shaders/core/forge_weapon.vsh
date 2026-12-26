#version 150
in vec3 Position; in vec2 UV0; in vec4 Color; in vec3 Normal;
uniform mat4 ModelViewMat; uniform mat4 ProjMat;
uniform vec2 Lame;                                                   // hauteur du pied de la lame, et combien de fois elle est plus longue
uniform mat4 Modele;                                                 // du modèle vers la caméra
out vec3 vue; out vec3 normale; out vec2 uv; out vec4 matiere; out float haut;
void main() {
    float y = Position.y + max(0.0, Position.y - Lame.x) * (Lame.y - 1.0);
    vec4 p = Modele * vec4(Position.x, y, Position.z, 1.0);
    gl_Position = ProjMat * ModelViewMat * p;
    vue = p.xyz; normale = mat3(Modele) * Normal; uv = UV0; matiere = Color; haut = Position.y;
}
