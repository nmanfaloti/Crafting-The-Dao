#version 150

// Through the eyes of who is in the sleeve: a sky all around, in the folds, and the world behind the mouth.
#moj_import <ctdmod:sleeve_sky.glsl>

uniform vec2 ScreenSize;
uniform vec2 Mouth;     // half of it, across and up, in halves of the height of the screen
uniform vec2 Turn;      // where they look, for the sky
uniform float Since;    // seconds
out vec4 fragColor;

const vec3 DARK = vec3(0.16, 0.19, 0.36);
const vec3 SILVER = vec3(0.90, 0.94, 0.99);
const int STEPS = 40;

vec2 lip(float a) {
    float up = sin(a);
    return vec2(cos(a) * (1.0 - 0.30 * up) * Mouth.x, up * Mouth.y);
}

void main() {
    vec2 p = (gl_FragCoord.xy * 2.0 - ScreenSize) / ScreenSize.y;
    float pixel = 2.0 / ScreenSize.y;
    vec2 q = vec2(p.x / (Mouth.x * max(0.35, 1.0 - 0.30 * clamp(p.y / Mouth.y, -1.0, 1.0))), p.y / Mouth.y);
    // how far from the lip: the nearest of its points
    float far = 1e6, along = 0.0, length_ = 0.0, before = 0.0;
    vec2 last = lip(0.0);
    for (int i = 1; i <= STEPS; i++) {
        vec2 next = lip(6.2831853 * float(i) / float(STEPS)), way = next - last;
        float size = max(length(way), 1e-5);
        float t = clamp(dot(p - last, way) / (size * size), 0.0, 1.0);
        float d = length(p - last - way * t);
        if (d < far) {
            far = d;
            along = length_ + t * size;
        }
        length_ += size;
        last = next;
    }
    bool out_ = dot(q, q) > 1.0;
    float hem = mix(0.035, 0.085, clamp(Mouth.x / 0.35, 0.0, 1.0));
    if (!out_) {
        if (far > pixel) {
            discard;
        }
        far = 0.0;
    }
    if (far < hem) {
        float clouds = max(8.0, floor(length_ / (hem * 1.25) + 0.5));
        float sewn = sleeveSewn(vec2(along / length_ * clouds, 1.0 - far / hem), pixel / hem, 1.25);
        fragColor = vec4(mix(DARK, SILVER, sewn), 1.0);
        return;
    }
    vec3 color = sleeveNight(p * 0.85 + Turn + vec2(0.012, 0.006) * Since);
    // the folds run to the mouth
    float a = atan(p.x, p.y), deep = log(length(p) + 0.15);
    float fold = 0.5 + 0.5 * sin(5.0 * a + 1.7 * sin(2.0 * a + 0.8) + 0.7 * deep + 0.25 * sin(Since * 0.9));
    float shine = pow(fold, 1.8) * (1.0 - 0.25 * smoothstep(0.75, 1.0, fold));
    color += vec3(0.11, 0.155, 0.30) * shine;
    color *= 0.78 + 0.22 * smoothstep(hem, hem + 0.12, far);
    fragColor = vec4(color, 1.0);
}
