#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 plan;
out float hauteur;
out float couche;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    plan = UV0;                          // coordonnées dans le plan du nuage, en blocs
    hauteur = Color.r * 11.0 - 4.0;      // altitude de la couche dans le nuage
    couche = Color.a;
}
