#version 150

// What the sleeve that holds a sky is made of: its night, and the clouds sewn on its hem.

float sleeveHash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float sleeveNoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(sleeveHash(i), sleeveHash(i + vec2(1.0, 0.0)), f.x), mix(sleeveHash(i + vec2(0.0, 1.0)), sleeveHash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float sleeveMist(vec2 p) {
    float sum = 0.0, part = 0.5;
    for (int i = 0; i < 5; i++) {
        sum += part * sleeveNoise(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 7.3;
        part *= 0.5;
    }
    return sum;
}

// Stars of one size, one for a cell at most. pixel: what a pixel is there
float sleeveStars(vec2 p, float cells, float size, float rare, float pixel) {
    vec2 q = p * cells, cell = floor(q);
    float lit = sleeveHash(cell + cells);
    if (lit < rare) {
        return 0.0;
    }
    vec2 at = 0.2 + 0.6 * vec2(sleeveHash(cell + 17.0), sleeveHash(cell + 41.0));
    float wide = max(size / cells, 0.8 * pixel);
    float seen = min(1.0, size / cells / wide);
    return smoothstep(1.0, 0.25, length(fract(q) - at) / cells / wide) * (0.35 + 0.65 * sleeveHash(cell + 5.0)) * mix(seen, 1.0, 0.35);
}

// A deep night with its river of stars across the middle, on a slant
vec3 sleeveNight(vec2 p) {
    float pixel = max(fwidth(p.x), fwidth(p.y));
    p = mat2(0.825, -0.565, 0.565, 0.825) * p;
    float bend = (sleeveMist(p * 1.5 + 3.0) - 0.5) * 0.45;
    float off = p.y + bend;
    float dust = clamp(exp(-9.0 * off * off) * clamp((sleeveMist(p * 5.0 + 7.0) - 0.34) * 2.5, 0.0, 1.0), 0.0, 1.0);
    vec3 color = mix(vec3(0.045, 0.060, 0.165), vec3(0.11, 0.17, 0.36), smoothstep(0.0, 0.3, dust));
    color = mix(color, vec3(0.27, 0.40, 0.68), smoothstep(0.3, 0.6, dust));
    color = mix(color, vec3(0.60, 0.72, 0.95), smoothstep(0.6, 1.0, dust));
    float stars = 0.75 * sleeveStars(p, 26.0, 0.13, 0.45, pixel) + sleeveStars(p, 12.0, 0.10, 0.55, pixel) + 1.2 * sleeveStars(p + 0.37, 5.0, 0.065, 0.45, pixel);
    return color + vec3(0.92, 0.96, 1.0) * stars;
}

// How much of a pixel is a line this far away
float sleeveLine(float far, float half_, float pixel) {
    return 1.0 - smoothstep(half_ - 0.6 * pixel, half_ + 0.6 * pixel, far);
}

// The hem: lines at its edges, and clouds that roll one into the next.
// at: which cloud, and how far across the hem, 0 to 1 at the lip; pixel: what a pixel is there, in shares of the hem; long_: how long a cloud is, in widths of the hem
float sleeveSewn(vec2 at, float pixel, float long_) {
    float sewn = max(sleeveLine(abs(at.y - 0.97), 0.035, pixel), sleeveLine(abs(at.y - 0.05), 0.045, pixel));
    sewn = max(sewn, 0.8 * sleeveLine(abs(at.y - 0.17), 0.012, pixel));
    vec2 p = (vec2(fract(at.x) - 0.5, at.y - 0.56) * vec2(long_, 1.0)) / 0.84;
    float r = length(p), turn = atan(p.y, p.x), far = 1.0;
    for (int i = 0; i < 3; i++) {
        float w = turn + 6.2831853 * float(i);
        float along = (w + 1.5707963) / (3.1 * 3.1415927);
        if (along >= 0.0 && along <= 1.0) {
            far = min(far, abs(r - 0.40 * (1.0 - 0.8 * along)));
        }
    }
    sewn = max(sewn, sleeveLine(far * 0.84, 0.030, pixel));
    // the stem of a cloud, up to the next one
    float stem = fract(at.x) - 0.5;
    float low = abs(at.y - 0.235 - 0.05 * sin(clamp(stem * 2.0, 0.0, 1.0) * 3.1415927));
    return stem > 0.0 ? max(sewn, sleeveLine(low, 0.022, pixel)) : sewn;
}
