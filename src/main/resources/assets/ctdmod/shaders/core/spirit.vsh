#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 eye;                 // towards the viewer, in the world
out vec3 normal;
out vec2 skin;
out vec4 tint;
flat out int kind;

void main() {
    vec4 place = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * place;
    eye = -transpose(mat3(ModelViewMat)) * place.xyz;
    normal = Normal;
    kind = int(floor(UV0.x / 4.0));
    skin = vec2(UV0.x - 4.0 * float(kind) - 1.0, UV0.y);
    tint = Color;
}
