#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 eye;
out vec3 normal;
out vec2 skin;
out vec4 tint;

void main() {
    vec4 place = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * place;
    eye = place.xyz;
    normal = mat3(ModelViewMat) * Normal;
    skin = UV0;
    tint = Color;
}
