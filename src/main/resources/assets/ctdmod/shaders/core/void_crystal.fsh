#version 150

// The void seen through the facets of a crystal: the ray bends on the facet, then goes through a space much deeper than
// the crystal. The noise is the one of the auras (R = masses, G = buds); it tiles.
uniform sampler2D Sampler0;
uniform float GameTime;

in vec3 place;
in vec3 toEye;
in vec4 light;      // colour of the light of the void; alpha 1 on the worn edges, 0 on the facets
flat in vec3 facet;
out vec4 fragColor;

const float BEND = 1.0 / 1.45;
const int STEPS = 16;
const float DEPTH = 1.5;

float time = GameTime * 1200.0;

mat2 turn(float a) {
    return mat2(cos(a), -sin(a), sin(a), cos(a));
}

float hash(vec3 p) {
    return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453);
}

float mist(vec3 v) {
    float a = texture(Sampler0, v.xy * 0.31 + v.z * 0.17).r;
    float b = texture(Sampler0, v.zy * 0.27 + v.x * 0.21 + 0.4).g;
    return a * 0.6 + b * 0.4;
}

// The stars that the ray passes near, on its way through the cell it reaches at this depth.
vec3 stars(vec3 ray, float depth, float size, float rare) {
    vec3 at = (place + ray * depth) * size;
    vec3 cell = floor(at);
    float luck = hash(cell);
    if (luck < rare) {
        return vec3(0.0);
    }
    vec3 middle = 0.3 + 0.4 * vec3(hash(cell + 3.1), hash(cell + 5.7), hash(cell + 9.2));
    float away = length(cross(ray, fract(at) - middle));
    float twinkle = 0.55 + 0.45 * sin(time * (1.0 + 2.0 * hash(cell + 1.3)) + luck * 90.0);
    float star = smoothstep(0.09, 0.0, away) + 0.35 * smoothstep(0.26, 0.0, away);
    return mix(vec3(1.0, 0.96, 1.0), light.rgb * 1.4, hash(cell + 7.9)) * star * twinkle;
}

void main() {
    vec3 eye = normalize(toEye);
    float facing = clamp(dot(facet, eye), 0.0, 1.0);
    vec3 ray = refract(-eye, facet, BEND);

    // The mist of the void whirls round the axis of the crystal, and falls towards its heart
    vec3 color = vec3(0.010, 0.002, 0.024);
    float clear = 1.0;
    float stride = DEPTH / float(STEPS);
    float start = hash(vec3(gl_FragCoord.xy, 1.0)) * 0.6;
    for (int i = 0; i < STEPS; i++) {
        float far = (float(i) + start) * stride;
        vec3 at = place + ray * far;
        float axis = length(at.xz);
        at.xz = turn(0.55 / (axis + 0.14) + time * 0.10) * at.xz;
        at.y -= time * 0.02;
        float thick = smoothstep(0.62, 0.86, mist(at * 1.9)) * exp(-far * 0.9);
        vec3 tone = mix(light.rgb * vec3(0.55, 0.30, 0.95), light.rgb * vec3(1.35, 0.9, 1.2), smoothstep(0.35, 0.0, axis));
        color += clear * thick * tone * stride * 3.4;
        clear *= 1.0 - thick * stride * 3.0;
    }
    color += (stars(ray, 0.10, 11.0, 0.55) + stars(ray, 0.45, 13.0, 0.5) + stars(ray, 1.1, 17.0, 0.5) * 0.7) * clear;

    // A slit of light in the heart: where the ray goes nearest to the axis
    float along = -dot(place.xz, ray.xz) / max(dot(ray.xz, ray.xz), 1e-4);
    vec3 near = place + ray * clamp(along, 0.0, DEPTH);
    float beat = 0.85 + 0.15 * sin(time * 1.6);
    float slit = length(near.xz + 0.012 * vec2(sin(near.y * 21.0 + time), cos(near.y * 17.0 - time)));
    float ends = smoothstep(0.34, 0.05, abs(near.y));
    color += (light.rgb * exp(-slit * 38.0) * 0.8 + vec3(0.9, 0.8, 1.0) * exp(-slit * 120.0)) * ends * beat;

    // The surface: a rim, a window reflected from above, and edges that catch the light
    vec3 lamp = normalize(vec3(-0.35, 0.9, 0.3) + eye * 0.8);
    float shine = pow(clamp(dot(facet, normalize(lamp + eye)), 0.0, 1.0), 40.0);
    float rim = pow(1.0 - facing, 3.0);
    float sky = 0.5 + 0.5 * facet.y;
    color += light.rgb * (rim * 0.45 + sky * 0.035) + vec3(0.85, 0.78, 1.0) * shine * 0.35;
    vec3 edge = mix(light.rgb, vec3(1.0), 0.35) * (0.18 + 0.50 * sky * sky + 0.8 * shine);
    fragColor = vec4(mix(color, color * 0.5 + edge, light.a), 1.0);
}
