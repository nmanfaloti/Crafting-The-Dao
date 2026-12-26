#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 Place;                                                         // from the weapon to the camera, the vertical of the world upright
uniform vec2 Blade;                                                         // where the blade begins, how many times longer it is
uniform float Time;
uniform vec2 Size;                                                          // how far from the weapon, how high

out vec3 at;
out vec3 outwards;
out vec3 seen;
out float layer;
out float along;

void main() {
    layer = Color.r;
    along = UV0.y;
    outwards = normalize(mat3(Place) * Normal);
    float y = Position.y + max(0.0, Position.y - Blade.x) * (Blade.y - 1.0);
    vec3 foot = (Place * vec4(Position.x, y, Position.z, 1.0)).xyz;
    at = foot - Place[3].xyz;
    float rise = Size.y * pow(layer, 1.35);
    vec3 p = foot + outwards * Size.x * sqrt(layer);
    p.y += rise;
    p.xz += layer * layer * 0.022 * vec2(sin(Time * 6.1 + at.x * 11.0 + at.y * 7.0), cos(Time * 5.3 + at.z * 11.0 - at.y * 6.0));
    at.y += rise;
    seen = p;
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);
}
