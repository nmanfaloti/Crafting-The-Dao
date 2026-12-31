#version 150

// The sea of the lord of the tide (see TideWater.java): a black mirror, a road of moonlight on it, and slow rings.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Fury;
uniform float Dark;                                      // how dark the sky is made by what goes on, 0 to 1
uniform vec2 Middle;                                     // of the shoal, from the eye

in vec3 direction;                                       // from the eye, in blocks
out vec4 fragColor;

const float ARENA = 25.0;

float noise(vec2 p) {
    return texture(Sampler0, p).r;
}

float height(vec2 p, float t) {
    return noise(p * 0.020 + vec2(t * 0.0050, t * 0.0021)) * 0.55 + noise(p * 0.055 - vec2(t * 0.0032, t * 0.0068)) * 0.30 + noise(p * 0.13 + vec2(0.0, t * 0.012)) * 0.15;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 at = direction.xz - Middle;
    float eye = length(direction);
    vec3 d = direction / max(eye, 0.001);
    float r = length(at);

    // the slope of the water, less and less seen far away
    float e = 0.35;
    float h = height(at, t);
    vec2 slope = vec2(height(at + vec2(e, 0.0), t) - h, height(at + vec2(0.0, e), t) - h) / e;
    // far away a wave is smaller than what the eye can tell: there the sea is a mirror
    slope *= mix(1.0, 1.9, Fury) * smoothstep(70.0, 6.0, eye);
    vec3 n = normalize(vec3(-slope.x * 1.5, 1.0, -slope.y * 1.5));
    vec3 back = reflect(d, n);
    back.y = abs(back.y);

    vec3 low = mix(vec3(0.10, 0.17, 0.36), vec3(0.16, 0.26, 0.52), Fury);
    vec3 sky = mix(low, vec3(0.012, 0.020, 0.065), smoothstep(0.0, 0.55, back.y));
    // the moon in it, drawn out into a road by the waves
    vec3 moon = normalize(vec3(0.0, mix(0.42, 0.27, Fury), -1.0));
    float size = mix(0.27, 0.43, Fury);
    float on = dot(back, moon);
    float road = smoothstep(cos(atan(size)) - 0.004, cos(atan(size)) + 0.004, on);
    sky = mix(sky, vec3(0.80, 0.88, 1.0), road * 0.85);
    sky += vec3(0.30, 0.46, 0.95) * pow(max(on, 0.0), 14.0) * 0.45;

    float glancing = pow(1.0 - clamp(-d.y, 0.0, 1.0), 3.0);
    vec3 deep = vec3(0.010, 0.026, 0.075);
    vec3 c = mix(deep, sky, 0.24 + 0.72 * glancing);
    // thin lines of foam that wander
    float line = smoothstep(0.012, 0.002, abs(h - 0.50)) * smoothstep(55.0, 8.0, eye);
    c += vec3(0.30, 0.42, 0.72) * line * (0.35 + 0.4 * Fury);
    // the shore of the fight: a ring of pale light, broken by the water
    c += vec3(0.55, 0.72, 1.0) * smoothstep(0.42, 0.05, abs(r + 5.0 * (h - 0.5) - ARENA)) * 0.75;
    c *= 1.0 - 0.45 * Dark;
    float mist = smoothstep(45.0, 210.0, eye);
    c = mix(c, low * 0.9 * (1.0 - 0.6 * Dark), mist);
    fragColor = vec4(c, 1.0);
}
