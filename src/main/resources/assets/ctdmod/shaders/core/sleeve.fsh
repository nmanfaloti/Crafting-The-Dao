#version 150

// A great sleeve of silk, its hem of night sewn with silver, and the sky in it.
#moj_import <ctdmod:sleeve_sky.glsl>

in vec3 view;
in vec3 toEye;
in vec3 normal;
in vec2 place;
in vec3 light;
flat in int kind;
flat in float zoom;
flat in vec2 middle;
out vec4 fragColor;

const int SILK = 0, HEM = 1, SKY = 2, NIGHT = 3;
const vec3 CLOTH = vec3(0.70, 0.765, 0.87);
const vec3 DARK = vec3(0.19, 0.22, 0.37);
const vec3 DEEP = vec3(0.15, 0.17, 0.32);
const vec3 SILVER = vec3(0.91, 0.94, 0.98);

void main() {
    if (kind == SKY) {
        // it stays behind its mouth, wherever the cloth goes
        fragColor = vec4(sleeveNight((view.xy + middle * view.z) * zoom), 1.0);
        return;
    }
    vec3 eye = normalize(toEye);
    vec3 n = normalize(normal);
    n = dot(n, eye) < 0.0 ? -n : n;
    float lit = 0.52 + 0.48 * max(0.0, dot(n, normalize(vec3(0.35, 0.85, 0.40))));
    float edge = pow(1.0 - max(0.0, dot(n, eye)), 3.0);
    vec3 color;
    if (kind == SILK) {
        color = CLOTH * (lit + 0.12) + 0.16 * edge;
    } else {
        float pixel = max(fwidth(place.y), 0.004);
        float sewn = kind == HEM ? sleeveSewn(place, pixel, 1.25)
                : max(sleeveLine(abs(place.y - 0.95), 0.05, pixel), max(sleeveLine(abs(place.y - 0.03), 0.03, pixel), sleeveLine(abs(place.y - 0.82), 0.016, pixel)));
        color = mix((kind == HEM ? DARK : DEEP) * (lit + 0.15) + 0.08 * edge, SILVER * (0.75 + 0.3 * lit), sewn);
    }
    fragColor = vec4(color * light, 1.0);
}
