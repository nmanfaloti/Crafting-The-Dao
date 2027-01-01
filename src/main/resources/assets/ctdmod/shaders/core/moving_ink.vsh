#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform int FogShape;

out float far;
out vec3 light;
out vec2 uv;
out vec2 place;                                          // on a body at rest, in pixels: from side to side, and above the ground

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    far = fog_distance(Position, FogShape);
    // the normals of the outfits look inwards (see OutfitPiece.java)
    light = (minecraft_mix_light(Light0_Direction, Light1_Direction, -Normal, vec4(1.0)) * texelFetch(Sampler2, UV2 / 16, 0)).rgb;
    uv = UV0;
    place = vec2(Color.r * 40.0 - 20.0, Color.g * 26.0 - 1.0);      // see MovingInk.java
}
