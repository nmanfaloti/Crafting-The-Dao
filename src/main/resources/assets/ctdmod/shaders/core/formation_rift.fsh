#version 150
// The picture of the other side is in Sampler0, as big as the screen
uniform sampler2D Sampler0;
// x: how open it is, y: how much of the other side is seen, z: light of a passage,
// w: 0 to draw the opening, 1 to draw the halo around it
uniform vec4 ColorModulator;
uniform vec2 ScreenSize;
uniform float Seconds;
in vec2 place;
out vec4 fragColor;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float clouds(vec2 p) { return noise(p) * 0.55 + noise(p * 2.1 + 7.0) * 0.3 + noise(p * 4.3 + 3.0) * 0.15; }

void main() {
    // A slit that widens, pointed at both ends
    float open = ColorModulator.x;
    float halfWidth = open * pow(max(0.0, 1.0 - place.y * place.y), 0.62);
    float torn = (noise(vec2(place.y * 7.0, sign(place.x) * 5.0 + Seconds * 0.35)) - 0.5) * 0.12
            + (noise(vec2(place.y * 23.0, sign(place.x) * 9.0 - Seconds * 0.6)) - 0.5) * 0.05;
    float edge = abs(place.x) - halfWidth * (0.86 + torn); // Below 0 inside
    float heat = clouds(place * vec2(3.0, 5.0) + vec2(0.0, -Seconds * 0.5));

    if ((edge > 0.0) != (ColorModulator.w > 0.5)) discard;
    vec3 violet = vec3(0.56, 0.16, 1.0);
    if (edge > 0.0) {
        // Also fades above and below the two ends
        float away = length(vec2(edge, max(abs(place.y) - 0.92, 0.0) * 2.0));
        float halo = exp(-away * (9.0 - 4.0 * ColorModulator.z)) * (0.35 + 0.65 * heat);
        float alpha = halo * 0.8 * smoothstep(0.0, 0.15, open) * smoothstep(0.62, 0.25, away);
        if (alpha < 0.01) discard;
        fragColor = vec4(mix(vec3(0.10, 0.0, 0.2), violet, halo), alpha);
        return;
    }
    float depth = -edge;
    // The other side, bent near the edges
    vec2 bend = vec2(noise(place * 9.0 + Seconds), noise(place * 9.0 - Seconds + 20.0)) - 0.5;
    vec2 screen = gl_FragCoord.xy / ScreenSize + bend * 0.05 * exp(-depth * 11.0);
    vec3 other = texture(Sampler0, screen).rgb;
    // The whirl shown from far away
    float turn = atan(place.y * 1.1, place.x) + 2.6 * log(length(place) + 0.08) + Seconds * 0.7;
    float arms = clouds(vec2(cos(turn), sin(turn)) * 2.2 + length(place) * 2.0);
    vec3 whirl = mix(vec3(0.02, 0.0, 0.05), vec3(0.38, 0.10, 0.72), smoothstep(0.35, 0.8, arms));
    whirl += vec3(0.75, 0.7, 0.95) * smoothstep(0.28, 0.0, length(place)) * 0.5;
    vec3 color = mix(whirl, other, ColorModulator.y);
    // Black edge, then a thin line of light
    float band = smoothstep(0.16, 0.03, depth + (heat - 0.5) * 0.09);
    color = mix(color, vec3(0.045, 0.0, 0.09), band * 0.93);
    color += (violet * 1.2 + 0.25) * exp(-depth * 42.0);
    color += violet * ColorModulator.z * ColorModulator.z * 0.8;
    fragColor = vec4(color, 1.0);
}
