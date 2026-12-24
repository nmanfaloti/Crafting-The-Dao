#version 150

// The inner world (see InnerWorld.java): a void of stars over still water, painted by the direction of the view.
uniform sampler2D Sampler0;
uniform float GameTime;
uniform float Openness;

in vec3 direction;
out vec4 fragColor;

const float WATER = 1.45;                                // depth of the water under the eyes

// Noise around the sphere, without a seam.
vec3 around(vec3 d, float scale) {
    vec3 w = pow(abs(d), vec3(4.0));
    w /= w.x + w.y + w.z;
    return texture(Sampler0, d.yz * scale).rgb * w.x + texture(Sampler0, d.xz * scale + 0.37).rgb * w.y
         + texture(Sampler0, d.xy * scale + 0.71).rgb * w.z;
}

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

vec3 stars(vec3 d, float cells, float amount, float t) {
    vec3 cell = floor(d * cells);
    float chance = hash(cell);
    if (chance > amount) {
        return vec3(0.0);
    }
    vec3 at = normalize(cell + 0.3 + 0.4 * vec3(hash(cell + 7.0), hash(cell + 13.0), hash(cell + 29.0)));
    float off = length(d - at) * cells;
    float beat = 0.7 + 0.3 * sin(t * (0.6 + 2.0 * hash(cell + 3.0)) + chance * 900.0);
    vec3 tone = mix(vec3(0.65, 0.80, 1.0), vec3(1.0, 0.86, 0.66), hash(cell + 41.0));
    return tone * (smoothstep(0.16, 0.0, off) + 0.25 * smoothstep(0.42, 0.0, off)) * beat;
}

vec3 sky(vec3 d, float t) {
    float high = clamp(d.y, 0.0, 1.0);
    vec3 c = mix(vec3(0.030, 0.050, 0.120), vec3(0.004, 0.006, 0.022), smoothstep(0.0, 0.7, high));
    vec3 n = around(d + vec3(t * 0.0025, 0.0, 0.0), 0.33);
    vec3 fine = around(d, 0.9);
    float river = exp(-pow(dot(d, normalize(vec3(0.55, 0.52, -0.65))), 2.0) * 9.0);   // the river of stars
    float mist = smoothstep(0.40, 0.75, n.r * 0.7 + fine.g * 0.35);
    c += mix(vec3(0.05, 0.10, 0.30), vec3(0.26, 0.12, 0.38), n.g) * mist * (0.25 + 0.9 * river);
    c += vec3(0.30, 0.42, 0.60) * pow(river, 3.0) * smoothstep(0.35, 0.8, fine.r) * 0.35;
    c += stars(d, 42.0, 0.10 + 0.14 * river, t) + stars(d, 85.0, 0.10 + 0.22 * river, t) * 0.55;
    c += vec3(0.16, 0.30, 0.48) * exp(-high * 11.0) * (0.6 + 0.6 * n.r);               // light on the horizon
    return c;
}

void main() {
    float t = GameTime * 1200.0;
    vec3 d = normalize(direction);
    vec3 c;
    if (d.y >= 0.0) {
        c = sky(d, t);
    } else {
        float far = WATER / max(-d.y, 0.004);
        vec2 at = d.xz * far;
        float reach = length(at);
        float calm = 1.0 / (1.0 + reach * 0.12);
        float ring = sin(reach * 5.0 - t * 1.6) * exp(-reach * 0.35);                 // waves leave from the player
        vec2 slope = (texture(Sampler0, at * 0.05 + t * 0.004).rg + texture(Sampler0, at * 0.09 - t * 0.006).gr - 1.0) * 0.16 * calm;
        slope += at / max(reach, 1e-3) * ring * 0.05;
        vec3 mirror = normalize(vec3(d.x + slope.x, -d.y, d.z + slope.y));
        float glance = pow(1.0 - clamp(-d.y, 0.0, 1.0), 3.0);
        c = sky(mirror, t) * mix(0.35, 0.95, glance) + vec3(0.004, 0.012, 0.030);
        c += vec3(0.35, 0.60, 0.85) * smoothstep(0.6, 1.0, ring * exp(reach * 0.30)) * 0.10 * smoothstep(9.0, 1.0, reach);
    }
    // the void eats the world from its cracks
    float bite = around(d, 0.6).r * 0.8 + 0.1;
    float eaten = smoothstep(bite - 0.06, bite + 0.06, Openness * 1.12 - 0.06);
    float rim = eaten * (1.0 - eaten) * 4.0 * step(Openness, 0.999);
    fragColor = vec4(c + vec3(0.35, 0.65, 1.0) * rim, eaten);
}
