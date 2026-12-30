#version 150

// The hand of a gilded statue: a wheel engraved in its palm, fire deep in the lines. It comes and goes whole, as light.
uniform float GameTime;
uniform vec4 Tint;                                       // its alpha is how much of it is there

in vec3 eye;
in vec3 normal;
in vec2 skin;                                            // the page it is painted on: across the hand, then from the wrist to the fingers
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float soft(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    float t = GameTime * 1200.0;
    vec3 v = normalize(eye);
    vec3 n = normalize(normal);
    vec3 sun = normalize(vec3(0.35, 0.85, 0.25));
    float rim = 1.0 - max(dot(n, v), 0.0);
    float day = 0.5 + 0.5 * dot(n, sun);
    vec2 page = vec2(skin.x - 0.5, skin.y - 0.5) * 2.0;
    vec2 hub = page - vec2(0.0, -0.32);
    float far = length(hub);
    float spoke = abs(sin(atan(hub.y, hub.x) * 4.0)) * far;
    float wheel = smoothstep(0.022, 0.006, abs(far - 0.215)) + smoothstep(0.018, 0.005, abs(far - 0.165)) + smoothstep(0.018, 0.005, abs(far - 0.055))
            + smoothstep(0.030, 0.008, spoke) * step(0.055, far) * step(far, 0.165);
    float beads = smoothstep(-0.70, -0.76, page.y) * smoothstep(-0.92, -0.88, page.y);
    float worn = soft(page * 9.0) * 0.6 + soft(page * 23.0) * 0.4;
    float gleam = pow(max(dot(reflect(-v, n), sun), 0.0), 14.0);
    float climb = soft(vec2(page.x * 5.0, page.y * 4.0 - t * 1.5));
    vec3 light = mix(Tint.rgb * vec3(0.38, 0.24, 0.16), Tint.rgb * vec3(1.02, 0.96, 0.80), day * day * 0.85 + 0.15 * worn);
    light = mix(light, vec3(0.42, 0.07, 0.04) * (0.5 + 0.8 * day), beads * 0.85);
    light += mix(Tint.rgb, vec3(1.0, 0.95, 0.75), 0.6) * (gleam * 0.75 + min(wheel, 1.0) * (0.55 + 0.45 * climb));
    light += Tint.rgb * smoothstep(0.55, 0.85, climb) * 0.22;
    light += mix(Tint.rgb, vec3(1.0, 0.92, 0.65), 0.5) * pow(rim, 2.4) * 0.95;
    // the less of it there is, the more it is only light, brighter on its outline
    light = mix(mix(Tint.rgb, vec3(1.0, 0.95, 0.75), 0.35 + 0.65 * rim * rim), light, smoothstep(0.0, 1.0, Tint.a));
    fragColor = vec4(light, 1.0) * Tint.a;
}
