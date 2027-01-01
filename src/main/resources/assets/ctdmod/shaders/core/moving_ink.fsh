#version 150

#moj_import <fog.glsl>

// Ink that climbs a painted cloth from its bottom as it does in water, and mist that drifts over the painting (see MovingInk.java).
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float GameTime;

in float far;
in vec3 light;
in vec2 uv;
in vec2 place;
out vec4 fragColor;

const float SECONDS = 1200.0;                            // in a day of the game
const vec3 INK = vec3(0.055, 0.052, 0.075);
const vec3 WASH = vec3(0.30, 0.29, 0.34);
const vec3 MIST = vec3(0.957, 0.945, 0.918);

float chance(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(chance(i), chance(i + vec2(1.0, 0.0)), f.x), mix(chance(i + vec2(0.0, 1.0)), chance(i + 1.0), f.x), f.y);
}

float clouds(vec2 p) {
    return 0.55 * noise(p) + 0.29 * noise(p * 2.1 + 17.0) + 0.16 * noise(p * 4.3 + 41.0);
}

void main() {
    vec4 cloth = texture(Sampler0, uv);
    if (cloth.a < 0.1) {
        discard;
    }
    float time = GameTime * SECONDS;
    vec3 c = cloth.rgb;

    // the mist, over the foot of the mountains
    float band = smoothstep(6.0, 9.5, place.y) * smoothstep(17.0, 12.0, place.y);
    float drift = clouds(vec2(place.x * 0.11 - time * 0.16, place.y * 0.30 + time * 0.03));
    c = mix(c, MIST, 0.85 * band * smoothstep(0.42, 0.66, drift));

    // the ink: it breathes, and its edge curls
    float top = 4.4 + 5.0 * clouds(vec2(place.x * 0.17 + 3.0, time * 0.10)) + 0.9 * sin(time * 0.55 + place.x * 0.12);
    vec2 curl = vec2(clouds(place * 0.28 + vec2(0.0, -time * 0.20)), clouds(place * 0.28 + vec2(9.0, -time * 0.16))) - 0.5;
    float threads = clouds(vec2(place.x * 0.55, place.y * 0.16 - time * 0.14) + 2.2 * curl) - 0.5;
    float deep = top - place.y + 5.5 * threads;
    float wash = smoothstep(-2.6, 0.2, deep) * (0.35 + 0.5 * clouds(place * 0.5 + curl * 3.0 - vec2(0.0, time * 0.15)));
    c = mix(c, WASH, wash);
    vec3 ink = INK + 0.055 * smoothstep(0.52, 0.72, clouds(place * 0.33 + curl * 2.5 - vec2(0.0, time * 0.12)));
    c = mix(c, ink, smoothstep(-0.25, 0.25, deep));

    fragColor = linear_fog(vec4(c * light, 1.0) * ColorModulator, far, FogStart, FogEnd, FogColor);
}
