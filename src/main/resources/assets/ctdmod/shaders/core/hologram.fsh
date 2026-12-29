#version 150

// Someone made of light (see Hologram.java): their own picture, in the colour of an art, with a bright outline and fine lines that run up.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform vec3 Tint;
uniform float Shown;
// 1 for what is made of steam: it wavers instead of slipping, and has no lines
uniform float Steam;
// how high on the screen it has taken shape: it burns there
uniform float Front;

out vec4 fragColor;

vec4 at(vec2 pixel) {
    return texelFetch(Sampler0, clamp(ivec2(pixel), ivec2(0), textureSize(Sampler0, 0) - 1), 0);
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 p = gl_FragCoord.xy;
    float unit = max(1.0, float(textureSize(Sampler0, 0).y) / 720.0);
    // now and then a thin slice slips aside
    float slice = floor(p.y / (7.0 * unit)) + floor(t * 9.0) * 31.0;
    float slip = fract(sin(slice * 12.9898) * 43758.5453);
    p.x += slip > 0.985 && Steam < 0.5 ? 5.0 * unit : 0.0;
    vec2 wisp = p / unit * vec2(0.022, 0.012) - vec2(0.0, t * 0.9);
    float cloud = 0.65 * noise(wisp) + 0.35 * noise(wisp * 2.7 + 9.0);
    p += Steam * unit * vec2(7.0 * (noise(wisp * 1.6 + 40.0) - 0.5), 4.0 * (cloud - 0.5));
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
    float line = mix(0.5 + 0.5 * sin(p.y / unit * 2.1 - t * 6.0), 1.6 * cloud, Steam);
    float sweep = pow(0.5 + 0.5 * sin(p.y / unit * 0.016 - t * 1.6), 14.0);
    light *= 0.84 + 0.22 * line;
    light += white * (0.22 * sweep + 0.70 * (1.0 - least));
    float alpha = body * (0.66 + 0.12 * line + 0.20 * (1.0 - least));
    // it goes away in shreds
    float torn = mix(1.0, smoothstep(0.0, 0.35, Shown * 1.35 - 1.0 + cloud), Steam);
    alpha *= torn * mix(1.0, 0.55 + 0.75 * cloud, Steam);
    halo *= torn;
    float under = Front - (gl_FragCoord.y / float(textureSize(Sampler0, 0).y) * 2.0 - 1.0) + 0.35 * (cloud - 0.5);
    float formed = smoothstep(0.0, 0.10, under);
    alpha *= formed;
    halo *= formed;
    light += white * 1.4 * formed * (1.0 - smoothstep(0.05, 0.28, under)) * step(Front, 1.9);
    fragColor = vec4(mix(mix(Tint, white, near), light, body), (alpha + halo * 0.8) * Shown);
}
