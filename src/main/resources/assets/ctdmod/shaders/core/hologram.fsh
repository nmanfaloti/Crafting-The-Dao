#version 150

// Someone made of light (see Hologram.java): their own picture, in the colour of an art, with a bright outline and fine lines that run up.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform vec3 Tint;
uniform float Shown;

out vec4 fragColor;

vec4 at(vec2 pixel) {
    return texelFetch(Sampler0, clamp(ivec2(pixel), ivec2(0), textureSize(Sampler0, 0) - 1), 0);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 p = gl_FragCoord.xy;
    float unit = max(1.0, float(textureSize(Sampler0, 0).y) / 720.0);
    // now and then a thin slice slips aside
    float slice = floor(p.y / (7.0 * unit)) + floor(t * 9.0) * 31.0;
    float slip = fract(sin(slice * 12.9898) * 43758.5453);
    p.x += slip > 0.985 ? 5.0 * unit : 0.0;
    vec4 own = at(p);
    float near = 0.0;
    float least = 1.0;
    float wide = 0.0;
    for (int i = 0; i < 8; i++) {
        float a = 0.7853982 * float(i);
        vec2 way = vec2(cos(a), sin(a));
        float close = step(0.1, at(p + way * 1.6 * unit).a);
        near = max(near, close);
        least = min(least, close);
        wide += step(0.1, at(p + way * 5.0 * unit).a) / 8.0;
    }
    float body = step(0.1, own.a);
    float halo = (1.0 - body) * (0.75 * near + 0.45 * wide);
    if (body + halo < 0.01) {
        discard;
    }
    float grey = dot(own.rgb, vec3(0.30, 0.59, 0.11));
    vec3 white = mix(Tint, vec3(1.0), 0.72);
    vec3 light = mix(own.rgb * 1.15, mix(Tint * 0.30, white, smoothstep(0.02, 0.85, grey)), 0.62) + Tint * 0.16;
    float line = 0.5 + 0.5 * sin(p.y / unit * 2.1 - t * 6.0);
    float sweep = pow(0.5 + 0.5 * sin(p.y / unit * 0.016 - t * 1.6), 14.0);
    light *= 0.84 + 0.22 * line;
    light += white * (0.22 * sweep + 0.70 * (1.0 - least));
    float alpha = body * (0.66 + 0.12 * line + 0.20 * (1.0 - least));
    fragColor = vec4(mix(mix(Tint, white, near), light, body), (alpha + halo * 0.8) * Shown);
}
