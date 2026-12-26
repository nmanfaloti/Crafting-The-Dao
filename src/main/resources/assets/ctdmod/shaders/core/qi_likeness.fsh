#version 150

// A weapon made of light: clear where it faces the eye, bright where it turns away from it.
uniform vec3 Element;
uniform float Strength;

in vec3 vue; in vec3 normale; in vec2 uv; in vec4 matiere; in float haut;
out vec4 fragColor;

void main() {
    float side = 1.0 - abs(dot(normalize(normale), normalize(vue)));
    float bright = side * side;
    fragColor = vec4(mix(Element, vec3(0.86, 0.95, 1.0), 0.35 + 0.65 * bright), Strength * (0.30 + 0.70 * bright));
}
