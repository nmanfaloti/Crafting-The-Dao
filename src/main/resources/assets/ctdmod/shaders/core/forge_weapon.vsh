#version 150
in vec3 Position; in vec2 UV0; in vec4 Color; in vec3 Normal;
uniform mat4 ModelViewMat; uniform mat4 ProjMat;
uniform mat4 Modele;                                                 // du modèle vers la caméra
out vec3 vue; out vec3 normale; out vec2 uv; out vec4 matiere; out float haut;
void main() {
    vec4 p = Modele * vec4(Position, 1.0);
    gl_Position = ProjMat * ModelViewMat * p;
    vue = p.xyz; normale = mat3(Modele) * Normal; uv = UV0; matiere = Color; haut = Position.y;
}
