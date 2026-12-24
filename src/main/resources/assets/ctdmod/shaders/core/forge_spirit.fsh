#version 150

// A giant shape made of light: bright on its outline, almost empty inside. Premultiplied.
uniform sampler2D Sampler0;
uniform float Temps;
uniform float Force;
uniform vec3 Element;

in vec3 vue;
in vec3 normale;
in vec2 uv;
in vec4 matiere;
out vec4 fragColor;

void main() {
    float far = length(vue);
    if (far < 2.2) discard;                                                 // never a wall right before the eye
    vec3 n = normalize(normale);
    float rim = 1.0 - abs(dot(n, vue / far));
    float mist = texture(Sampler0, uv * vec2(0.35, 0.5) + vec2(0.0, Temps * 0.05)).r;
    float lit = 0.16 + 0.22 * max(n.y, 0.0);
    float l = lit + pow(rim, 2.2) * 1.15 + smoothstep(0.52, 0.75, mist) * 0.30;
    fragColor = vec4((Element * l + vec3(1.0) * pow(rim, 5.0) * 0.55) * Force, 0.55 * Force) * smoothstep(2.2, 4.0, far);
}
