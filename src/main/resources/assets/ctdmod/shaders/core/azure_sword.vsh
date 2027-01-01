#version 150

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 PlaceMat;        // from the model to the world, seen from the camera

out vec3 eye;                 // towards the viewer, in the world
out vec3 normal;
out vec2 skin;                // its matter and how far aside, and how high on the sword

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    skin = vec2(UV0.x, 1.0 - UV0.y);
    eye = -(PlaceMat * vec4(Position, 1.0)).xyz;
    normal = mat3(PlaceMat) * Normal;
}
