#version 150
in vec3 Position; in vec2 UV0; in vec4 Color; in vec3 Normal;
uniform mat4 ModelViewMat; uniform mat4 ProjMat;
uniform mat4 Modele;                                                 // from the model to the camera
out vec3 place; out vec3 seen; out vec3 normal;
void main() {
    vec4 p = Modele * vec4(Position, 1.0);                             // exactly as in forge_weapon, to lie on it
    gl_Position = ProjMat * ModelViewMat * p;
    place = Position; seen = p.xyz; normal = mat3(Modele) * Normal;
}
