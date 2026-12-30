#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 toEye;
out vec3 face;
out vec2 uv;
out vec3 place;     // on the body, in blocks from its feet, z ahead
out vec2 corner;    // on the face, 0 to 1 from side to side
out vec2 told;      // how much of it is dust, brightness of the place (see EmptySkinPaint.java)
flat out int eyes;  // whether the eyes are where they are on a player

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    toEye = -view.xyz;
    face = mat3(ModelViewMat) * Normal;
    place = vec3(UV2.x, UV1.x, UV2.y) / 256.0;
    uv = UV0;
    corner = Color.rg;
    told = Color.ba;
    eyes = UV1.y;
}
