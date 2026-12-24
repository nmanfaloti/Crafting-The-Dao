#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 fromEye;
out vec2 coords;
out vec4 tint;
out vec3 daylight;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    fromEye = Position;                                  // the world is drawn from the eye
    coords = UV0;
    tint = Color;
    daylight = texelFetch(Sampler2, UV2 / 16, 0).rgb;
}
