#version 150
in vec3 Position; in vec2 UV0; in vec4 Color; in vec3 Normal;
uniform mat4 ModelViewMat; uniform mat4 ProjMat;
uniform mat4 Modele;                                                 // from the model to the camera
out vec3 vue; out vec3 normale; out vec3 lieu; out vec2 relief; flat out int genre;
void main() {
    vec4 p = Modele * vec4(Position, 1.0);
    gl_Position = ProjMat * ModelViewMat * p;
    vue = p.xyz; normale = mat3(Modele) * Normal; lieu = Position; relief = Color.rg; genre = int(Color.b * 255.0 + 0.5);
}
