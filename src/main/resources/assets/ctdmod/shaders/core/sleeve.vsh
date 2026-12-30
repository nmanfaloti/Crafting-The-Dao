#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 view;
out vec3 toEye;
out vec3 normal;
out vec2 place;          // on the hem, see SleevePaint.java
out vec3 light;
flat out int kind;
flat out float zoom;
flat out vec2 middle;    // of the mouth, on the screen

void main() {
    vec4 seen = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * seen;
    view = seen.xyz;
    toEye = -Position;
    normal = Normal;
    place = UV0;
    kind = UV1.x;
    zoom = Color.r * 8.0;
    light = texelFetch(Sampler2, UV2 / 16, 0).rgb;
    vec3 mouth = mat3(ModelViewMat) * vec3(cos(UV0.y) * sin(UV0.x), sin(UV0.y), cos(UV0.y) * cos(UV0.x));
    middle = mouth.z < -0.05 ? mouth.xy / -mouth.z : vec2(0.0);
}
