#version 150

// The body of a serpent of burning air (see HazeSerpent.java): it bends the image of what is behind it.
uniform sampler2D Sampler0;                              // the screen, before it
uniform float GameTime;

in vec3 eye;
in vec3 normal;
in vec2 skin;                                            // round the body (0 to 1), blocks from the snout
in vec4 tint;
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
    vec3 v = normalize(-eye);
    vec3 n = normalize(normal);
    if (dot(n, v) < 0.0) {
        n = -n;
    }
    float facing = dot(n, v);
    float rim = 1.0 - facing;

    // Scales: rows of lozenges, each catching the light on its own
    vec2 cell = vec2(skin.x * 18.0, skin.y * 9.0);
    vec2 a = vec2(cell.x + cell.y, cell.x - cell.y) * 0.5;
    vec2 in_ = abs(fract(a) - 0.5);
    float seam = smoothstep(0.38, 0.49, max(in_.x, in_.y));
    float glint = pow(0.5 + 0.5 * sin(hash(floor(a)) * 6.283 + t * 1.7), 12.0);

    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 heat = vec2(soft(gl_FragCoord.xy / size.y * 38.0 + vec2(0.0, -t * 3.0)), soft(gl_FragCoord.xy / size.y * 38.0 + vec2(9.0, -t * 2.6))) - 0.5;
    float near = clamp(3.0 / length(eye), 0.12, 0.6);    // the same bend at any distance
    vec2 bend = (-n.xy * (0.10 + 0.16 * rim * rim) + heat * 0.035 + (seam - 0.3) * n.yx * 0.02) * near * tint.a;
    vec2 at = gl_FragCoord.xy / size + bend * vec2(size.y / size.x, 1.0);
    vec3 behind = vec3(texture(Sampler0, at + bend * 0.05).r, texture(Sampler0, at).g, texture(Sampler0, at - bend * 0.05).b);

    vec3 light = tint.rgb * (pow(rim, 3.5) * 0.38 + seam * 0.05 * (1.0 - rim) + glint * 0.16 * (1.0 - seam));
    light += vec3(1.0, 0.95, 0.90) * pow(rim, 8.0) * 0.14;
    light += tint.rgb * pow(max(n.y, 0.0), 6.0) * 0.10;
    fragColor = vec4(behind * mix(1.0, 0.90 + 0.12 * facing, tint.a) + light * tint.a, 1.0);
}
