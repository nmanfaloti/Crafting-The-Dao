#version 150

// A halo around the outline of a sacred sword, blown towards its handle.
uniform sampler2D Sampler0;                              // noise: masses, buds, detail
uniform float Temps;
uniform vec3 Element;
uniform vec2 Ends;                                       // of the sword, in blocks
uniform float Spread;
uniform float Strength;
uniform float From;                                      // nothing shows lower

in float across; in float body; in float high;
out vec4 fragColor;

void main() {
    float beyond = max(max(high - Ends.y, Ends.x - high), 0.0);
    float far = length(vec2(max(abs(across) - body, 0.0), beyond)) / Spread;
    float near = clamp(1.0 - far, 0.0, 1.0);
    float n = texture(Sampler0, vec2(across * 0.9, high * 0.55 + Temps * 0.22)).r;
    float wisps = smoothstep(0.35, 0.75, n + near * 0.25);
    float blade = mix(0.35, 1.0, smoothstep(-0.05, 0.20, high));
    float light = (pow(near, 3.0) * 0.42 + near * near * wisps * 0.30) * blade * (0.88 + 0.12 * sin(Temps * 1.7)) * Strength * smoothstep(From, From + 0.14, high);
    if (light < 0.004) discard;
    fragColor = vec4(mix(Element, vec3(1.0, 0.95, 0.82), near * near * 0.5), light);
}
