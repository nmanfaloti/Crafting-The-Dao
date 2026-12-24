#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 shade;
in vec3 glow;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 skin = texture(Sampler0, texCoord0);
    if (skin.a < 0.1) {
        discard;
    }
    fragColor = linear_fog(skin * shade * ColorModulator, vertexDistance, FogStart, FogEnd, FogColor);
    fragColor.rgb += skin.rgb * glow * linear_fog_fade(vertexDistance, FogStart, FogEnd);
}
