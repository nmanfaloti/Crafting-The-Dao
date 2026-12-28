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
out vec3 place;     // on the body, in blocks from its feet
out vec4 told;      // how much has grown, second number of the skin, height from 0 to 1, strength (see BodyLight.java)
flat out int skin;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    toEye = ProjMat[3][3] == 0.0 ? -view.xyz : vec3(0.0, 0.0, 1.0);
    face = mat3(ModelViewMat) * Normal;
    place = vec3(UV2.x, UV1.x, UV2.y) / 256.0;
    uv = UV0;
    told = Color;
    skin = UV1.y;
}
