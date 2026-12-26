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
    // A round gate that widens
    float open = ColorModulator.x;
    float edge = length(place) - open; // Below 0 inside
    if ((edge > 0.0) != (ColorModulator.w > 0.5)) discard;
    vec3 glow = vec3(0.59, 0.41, 0.59);
    if (edge > 0.0) {
        float alpha = exp(-edge * (11.0 - 5.0 * ColorModulator.z)) * 0.4 * open * smoothstep(0.42, 0.2, edge);
        if (alpha < 0.01) discard;
        fragColor = vec4(glow + 0.15, alpha);
        return;
    }
    vec3 other = texture(Sampler0, gl_FragCoord.xy / ScreenSize).rgb;
    // The whirl of sand in the night, shown from far away
    float turn = atan(place.y, place.x) + 2.6 * log(length(place) + 0.08) + Seconds * 0.5;
    float arms = clouds(vec2(cos(turn), sin(turn)) * 2.2 + length(place) * 2.0);
    vec3 whirl = mix(vec3(0.03, 0.02, 0.08), vec3(0.42, 0.24, 0.55), smoothstep(0.35, 0.8, arms));
    whirl += vec3(1.0, 0.87, 0.59) * smoothstep(0.3, 0.0, length(place)) * 0.5;
    vec3 color = mix(whirl, other, ColorModulator.y);
    // A mist of light along the inside of the frame
    float mist = smoothstep(0.16, 0.0, -edge) * 0.55;
    color = color * (1.0 - mist * 0.6) + glow * mist;
    color += glow * ColorModulator.z * ColorModulator.z * 0.7;
    fragColor = vec4(color, 1.0);
}
