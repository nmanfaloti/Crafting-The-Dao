#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 place;
out vec3 toEye;
out vec4 light;
flat out vec3 facet;

// Everything is in the space of the crystal, so that the void turns with it (see VoidCrystal.java)
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    place = vec3(UV0, float(UV2.y) / 32767.0);
    toEye = vec3(UV1, UV2.x) / 32767.0;
    light = Color;
    facet = normalize(Normal);
}
