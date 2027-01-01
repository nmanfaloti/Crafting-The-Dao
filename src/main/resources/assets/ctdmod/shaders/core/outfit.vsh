#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

// An outfit that the graphics card keeps: only the pose of who wears it is sent (see OutfitBuffer.java).
in vec3 Position;                                        // on a body at rest, in blocks from the neck, down
in vec2 UV0;
in ivec2 UV1;                                            // what it follows, or -1 for cloth that hangs; its shine
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform vec4 Bones[96];                                  // three rows for each: the chest, the legs and the shins for cloth, then the others
uniform vec2 Knees;                                      // how bent the right one and the left one are
uniform vec4 Tint;
uniform vec4 Hair;
uniform ivec2 WorldLight;
uniform ivec2 Overlay;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;

const int GLOWS = 1;                                     // see OutfitMesh.java
const int HAIR = 3;
const int CLOTH = 5;

float smoothly(float value, float from, float to) {
    float x = clamp((value - from) / (to - from), 0.0, 1.0);
    return x * x * x * (x * (x * 6.0 - 15.0) + 10.0);
}

void follow(int bone, float share, vec4 from, inout vec3 place, inout vec3 normal) {
    vec4 a = Bones[3 * bone], b = Bones[3 * bone + 1], c = Bones[3 * bone + 2];
    place += share * vec3(dot(a, from), dot(b, from), dot(c, from));
    normal += share * normalize(vec3(dot(a.xyz, Normal), dot(b.xyz, Normal), dot(c.xyz, Normal)));
}

void main() {
    vec3 place = vec3(0.0), normal = vec3(0.0);
    if (UV1.x < 0) {
        // the same numbers as in OutfitCloth.java, in pixels
        vec3 p = Position * 16.0;
        float hips = smoothly(p.y, 11.5, 14.5);
        float legs = hips * mix(1.0, 0.35, smoothly(p.z, 3.5, 6.0));
        float shins = smoothly(p.y, 18.5, 21.5);
        float left = smoothly(p.x, -2.5, 2.5);
        float push = hips == 0.0 ? 0.0 : 0.1 * smoothly(p.z, 0.0, -2.0) * (1.0 - smoothly(abs(p.y - 18.5), 0.0, 5.0));
        vec4 from = vec4(Position.xy, Position.z - push * mix(Knees.x, Knees.y, left), 1.0);
        follow(0, 1.0 - legs, from, place, normal);
        follow(1, legs * (1.0 - left) * (1.0 - shins), from, place, normal);
        follow(2, legs * left * (1.0 - shins), from, place, normal);
        follow(3, legs * (1.0 - left) * shins, from, place, normal);
        follow(4, legs * left * shins, from, place, normal);
    } else {
        follow(CLOTH + UV1.x, 1.0, vec4(Position, 1.0), place, normal);
    }
    gl_Position = ProjMat * ModelViewMat * vec4(place, 1.0);
    vertexDistance = fog_distance(place, FogShape);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(normal), UV1.y == HAIR ? Hair : Tint);
    lightMapColor = texelFetch(Sampler2, UV1.y == GLOWS ? ivec2(15) : WorldLight / 16, 0);
    overlayColor = texelFetch(Sampler1, Overlay, 0);
    texCoord0 = UV0;
}
