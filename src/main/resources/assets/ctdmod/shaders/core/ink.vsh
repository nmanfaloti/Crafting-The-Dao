#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Eye;                                        // where the eyes are in the world, a small number of blocks

out vec2 uv;
out vec4 tint;
out vec3 place;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0;
    tint = Color;
    place = Position + Eye;
}
