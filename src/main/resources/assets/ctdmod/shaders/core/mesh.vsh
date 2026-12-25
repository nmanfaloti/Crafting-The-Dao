#version 150

// A big mesh kept on the graphics card (see MeshBuffer.java): what Mesh.java works out on the processor for small ones.

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 PlaceMat;        // from the mesh to the world around the camera, for the fog and the shade
uniform int FogShape;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform ivec2 WorldLight;
uniform vec4 Heat;            // colour, strength
uniform float HeatHeight;     // where the heat has died out, above the origin of the mesh

out float vertexDistance;
out vec4 shade;
out vec3 glow;
out vec2 texCoord0;

// Minecraft's shade of block faces: 1 above, 0.8 north and south, 0.6 east and west, 0.5 below; blended in between.
float blockShade(vec3 n) {
    return min(1.0, n.x * n.x * 0.6 + n.y * n.y * (3.0 + n.y) / 4.0 + n.z * n.z * 0.8);
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance((PlaceMat * vec4(Position, 1.0)).xyz, FogShape);
    vec4 face = vec4(vec3(blockShade(normalize(mat3(PlaceMat) * Normal))), 1.0);
    shade = minecraft_mix_light(Light0_Direction, Light1_Direction, vec3(0.0, 1.0, 0.0), face) * texelFetch(Sampler2, WorldLight / 16, 0);
    glow = Heat.rgb * clamp(Heat.a * (1.0 - Position.y / HeatHeight), 0.0, 1.0);
    texCoord0 = UV0;
}
