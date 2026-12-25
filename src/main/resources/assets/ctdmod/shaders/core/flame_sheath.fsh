#version 150

// Fire moulded on a weapon (see FlameSheath.java): premultiplied. The noise tiles: R = masses, G = buds, B = detail.
uniform sampler2D Sampler0;
uniform float Time;
uniform vec3 Tint;
uniform float Strength;

in vec3 at;
in vec3 outwards;
in vec3 seen;
in float layer;
in float along;
out vec4 fragColor;

float fire(vec2 p) {
    float big = texture(Sampler0, vec2(p.x * 1.10, p.y * 0.55 - Time * 0.42)).r;
    float small = texture(Sampler0, vec2(p.x * 2.30 + 0.31, p.y * 1.05 - Time * 0.78)).r;
    return big * 0.6 + small * 0.4;
}

void main() {
    vec3 n = normalize(outwards);
    float side = n.x * n.x / max(n.x * n.x + n.z * n.z, 0.001);
    float flow = mix(fire(at.xy), fire(at.zy + 0.37), side);
    float left = flow - mix(0.20, 0.66, layer);                             // what is not worn out yet: less and less, up to the tips
    float body = smoothstep(0.0, 0.16, left);
    if (body < 0.01) discard;
    float edge = abs(dot(normalize(cross(dFdx(seen), dFdy(seen))), normalize(seen)));   // a skin seen from its side ends softly
    float facing = abs(dot(n, normalize(seen)));
    float clear = mix(1.0, 0.30, facing * facing * (1.0 - layer));          // the weapon is still seen through it
    float ends = smoothstep(0.0, 0.12, along);
    float heat = clamp(left * 2.6 + 0.35 * (1.0 - layer), 0.0, 1.0);
    vec3 color = mix(Tint * 0.75, mix(Tint, vec3(1.0), 0.36), heat * heat);
    float a = body * clear * ends * Strength * mix(0.20, 0.15, layer) * smoothstep(0.02, 0.55, edge);
    fragColor = vec4(color * a * 1.25, a * 0.55);
}
