#version 150

// The skin a cicada leaves: pale, dry, torn along the back, and hollow.
uniform sampler2D Sampler0;    // of the body: only to know where it is empty

in vec3 toEye;
in vec3 face;
in vec2 uv;
in vec3 place;
in vec2 corner;
in vec2 told;
flat in int eyes;
out vec4 fragColor;

const vec3 HUSK = vec3(0.60, 0.50, 0.36);
const vec3 PALE = vec3(0.93, 0.87, 0.74);
const vec3 VEIN = vec3(0.40, 0.29, 0.18);
const vec3 DEEP = vec3(0.17, 0.12, 0.08);

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

// how far a point of the back is from the edge of the tear, in blocks: less than 0 in it
float tear(vec3 p) {
    float ragged = (noise(vec3(p.y * 9.0, sign(p.x) * 4.0, 1.0)) - 0.5) * 0.07 + (noise(vec3(p.y * 31.0, sign(p.x) * 4.0, 7.0)) - 0.5) * 0.03;
    float chest = 0.145 * pow(max(0.0, sin(3.1416 * clamp((p.y - 0.80) / 0.60, 0.0, 1.0))), 0.7);
    float head = 0.135 * smoothstep(1.82, 1.46, p.y) * step(1.37, p.y);
    float wide = max(chest, head);
    return wide < 0.004 ? 1.0 : abs(p.x) - max(0.0, wide + ragged);
}

void main() {
    if (texture(Sampler0, uv).a < 0.1) {
        discard;
    }
    // dust from the head down
    float dust = told.x * 2.0;
    float grain = (noise(place * 9.0) - 0.5) * 0.9 + (noise(place * 40.0) - 0.5) * 0.5 + (1.0 - place.y / 2.05) * 1.15 + 0.35;
    if (told.x > 0.0 && grain < dust) {
        discard;
    }
    vec3 flat_ = normalize(cross(dFdx(place), dFdy(place)));
    float torn = 1.0;
    if (place.z < 0.02 && abs(flat_.z) > 0.45) {
        torn = tear(place);
        if (torn < 0.0) {
            discard;
        }
    }
    // the edges of each part, in blocks
    vec2 near = min(corner, 1.0 - corner);
    vec2 across = vec2(length(vec2(dFdx(corner.x), dFdy(corner.x))), length(vec2(dFdx(corner.y), dFdy(corner.y))));
    float grown = length(vec2(length(dFdx(place)), length(dFdy(place)))) * 0.7071;
    vec2 off = near / max(across, vec2(1e-5)) * grown;
    float edge = 1.0 - smoothstep(0.004, 0.030, min(off.x, off.y));

    vec3 n = normalize(face), e = normalize(toEye);
    bool inside = !gl_FrontFacing;
    float facing = abs(dot(n, e));
    float rim = pow(1.0 - facing, 2.0);
    float mottled = noise(place * 7.0) * 0.6 + noise(place * 22.0) * 0.4;
    float veins = 1.0 - abs(2.0 * noise(place * vec3(7.0, 2.6, 7.0) + 3.0) - 1.0);
    float light = 0.72 + 0.28 * clamp(flat_.y * sign(dot(flat_, vec3(0.0, 1.0, 0.0)) + 0.001), 0.0, 1.0) + 0.10 * abs(flat_.x);
    vec3 color = mix(HUSK, PALE, clamp(0.12 + 0.34 * mottled + 0.40 * edge + 0.28 * rim, 0.0, 1.0));
    color = mix(color, VEIN, smoothstep(0.955, 0.995, veins) * 0.55);
    float alpha = 0.80 + 0.14 * edge + 0.06 * rim;
    if (inside) {
        color = mix(DEEP, HUSK, 0.10 + 0.22 * mottled + 0.12 * edge);
        alpha = 0.92;
    }
    color = mix(PALE * 1.05, color, smoothstep(0.004, 0.012, torn));
    if (eyes == 1 && !inside) {
        // two slits, nothing behind
        vec2 pixel = uv * 64.0;
        pixel.x = mod(pixel.x, 32.0);
        vec2 slit = vec2(abs(pixel.x - 12.0) - 2.0, pixel.y - 12.6) / vec2(1.05, 0.34);
        float open = length(slit);
        if (pixel.x > 8.0 && pixel.x < 16.0 && pixel.y > 8.0 && pixel.y < 16.0) {
            color = mix(color, PALE, 1.0 - smoothstep(1.25, 1.45, open));
            color = mix(color, DEEP * 0.4, 1.0 - smoothstep(0.92, 1.05, open));
        }
    }
    float burns = told.x > 0.0 ? 1.0 - smoothstep(0.0, 0.08, grain - dust) : 0.0;
    fragColor = vec4(mix(color * light, PALE, burns * 0.8) * told.y, alpha);
}
