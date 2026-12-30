#version 150

// Light that runs through a sacred sword, added over its model. place: in the model, in blocks, the blade towards +y.
uniform sampler2D Sampler0;                              // noise: masses, buds, detail
uniform float Temps;
uniform vec3 Element;

in vec3 place; in vec3 seen; in vec3 normal;
out vec4 fragColor;

const float FOOT = 0.10, TIP = 1.50;                     // of the blade
const float EVERY = 2.6;                                 // seconds between two bursts from the guard to the tip

void main() {
    float y = place.y, x = abs(place.x);
    float blade = smoothstep(FOOT, FOOT + 0.10, y);
    float along = (y - FOOT) / (TIP - FOOT);

    // the line of gold: it always glows, and a burst goes up through it with a long tail
    float line = smoothstep(0.016, 0.004, x) * blade;
    float spill = exp(-x * 34.0) * blade;
    float head = fract(Temps / EVERY) * 1.7;
    float behind = head - along;
    float burst = behind > 0.0 ? exp(-behind * 5.0) : exp(behind * 45.0);
    float breath = 0.5 + 0.5 * sin(Temps * 1.7 - y * 3.0);

    // thin rivers of light in the steel, that flow to the tip
    float n = texture(Sampler0, vec2(place.x * 1.1 + 0.37, y * 0.42 - Temps * 0.045)).r;
    float rivers = pow(clamp(1.0 - abs(n - 0.5) * 6.0, 0.0, 1.0), 4.0) * blade * smoothstep(0.012, 0.03, x);

    // a gleam that crosses the flat, slanted
    float sweep = y + x * 1.3 - (fract(Temps / (EVERY * 1.9) + 0.3) * 4.0 - 0.8);
    float gleam = exp(-sweep * sweep * 420.0) * blade;

    float rim = pow(1.0 - abs(dot(normalize(normal), normalize(seen))), 3.0);

    vec3 hot = mix(Element, vec3(1.0, 0.95, 0.80), 0.55);
    vec3 light = Element * (line * (0.35 + 0.25 * breath) + spill * (0.12 + 0.75 * burst) + rivers * (0.35 + 0.65 * burst) + rim * 0.30 * mix(0.3, 1.0, blade))
               + hot * line * burst * 1.3 + vec3(1.0, 0.97, 0.90) * gleam * 0.55
               + Element * (1.0 - blade) * smoothstep(-0.12, 0.05, y) * (0.10 + 0.35 * exp(-head * 6.0));   // the guard flashes when a burst leaves
    fragColor = vec4(light, 1.0);
}
