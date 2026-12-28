#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 seen;      // the place, as seen from the eye
out vec3 toEye;
out vec3 up;        // the sky, as seen from the eye
out vec2 pixel;     // on the skin: the facets stay where they are on the body
out vec4 told;      // height on the body, how much has grown, how hard it is struck, strength (see DiamondShell.java)
flat out vec3 face;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    seen = view.xyz;
    // in a screen there is no perspective: everything is seen from ahead
    toEye = ProjMat[3][3] == 0.0 ? -view.xyz : vec3(0.0, 0.0, 1.0);
    up = mat3(ModelViewMat) * vec3(0.0, 1.0, 0.0);
    pixel = UV0 * 64.0;
    told = Color;
    face = normalize(mat3(ModelViewMat) * Normal);
}
