#version 150

// The sky while the Azure Dragon is there (see DivineSky.java), laid over the usual one: it turns to jade, and long clouds wind
// around the place over which the beast flies. The noise is the one of the Tribulation clouds.
uniform sampler2D Sampler0;
uniform float Seconds;
uniform float Shown;
uniform float Day;
uniform vec3 Toward;

in vec3 direction;
out vec4 fragColor;

float noise(vec2 p) {
    return texture(Sampler0, p).r;
}

void main() {
    vec3 d = normalize(direction);
    vec3 eye = normalize(Toward);
    vec3 side = normalize(cross(eye, abs(eye.y) > 0.98 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, eye);
    float far = acos(clamp(dot(d, eye), -1.0, 1.0));
    vec2 flat_ = vec2(dot(d, side), dot(d, up)) / max(sin(far), 0.001);

    // turned more and more towards the eye: straight clouds become arms
    float wind = 2.6 / (far + 0.35) + Seconds * 0.035;
    vec2 turned = mat2(cos(wind), sin(wind), -sin(wind), cos(wind)) * flat_ * far;
    float broad = noise(turned * 0.11 + 0.13);
    float fine = noise(turned * 0.31 + vec2(broad * 0.25, Seconds * 0.002));
    float arms = smoothstep(0.40, 0.72, broad * 0.62 + fine * 0.45);
    float edge = arms * (1.0 - smoothstep(0.55, 1.0, arms)) * 2.2;

    float eyeLight = exp(-far * far * 14.0);
    float halo = exp(-far * 2.1);

    vec3 deep = mix(vec3(0.010, 0.055, 0.085), vec3(0.10, 0.44, 0.50), Day);
    vec3 cloud = mix(vec3(0.05, 0.24, 0.24), vec3(0.50, 0.86, 0.76), Day);
    vec3 rim = mix(vec3(0.16, 0.62, 0.46), vec3(0.86, 1.00, 0.78), Day);
    vec3 color = mix(deep, cloud, arms * (0.55 + 0.45 * halo));
    color += rim * edge * (0.18 + mix(0.75, 0.40, Day) * halo);
    color += rim * eyeLight * mix(0.55, 0.22, Day) * (1.0 + 0.4 * sin(Seconds * 0.7));

    float seen = smoothstep(-0.10, 0.16, d.y) * Shown;
    float hides = clamp(0.62 + 0.30 * arms + 0.25 * halo, 0.0, 0.94) * seen;
    fragColor = vec4(color * hides, hides);
}
