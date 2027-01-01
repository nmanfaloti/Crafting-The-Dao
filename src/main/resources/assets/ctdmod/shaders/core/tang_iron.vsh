#version 150

in vec3 Position;             // from the camera
in vec4 Color;
in vec2 UV0;                  // the matter and what goes once around, then what goes along
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 eye;
out vec3 normal;
out vec4 tint;
out vec2 skin;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    eye = -Position;
    normal = Normal;
    tint = Color;
    skin = UV0;
}
