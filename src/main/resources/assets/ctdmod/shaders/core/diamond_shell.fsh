#version 150

// A skin of cut diamond. Two layers of facets: those of the surface, and those of its back, that slide under them as the eye moves
// and give it its thickness. Light is premultiplied: the glints add to what is behind, the body stays visible through the rest.
uniform float GameTime;

in vec3 seen;
in vec3 toEye;
in vec3 up;
in vec2 pixel;
in vec4 told;
flat in vec3 face;
out vec4 fragColor;

const vec3 ICE = vec3(0.50, 0.86, 1.00);
const vec3 DEEP = vec3(0.10, 0.34, 0.62);

float time = GameTime * 1200.0;

vec2 hash(vec2 p) {
    return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

// The stone is cut in triangles whose corners are more or less deep. Gives the slope of the one a point is on, and how far the point
// is from its nearest side; its number goes to the last argument.
vec3 facet(vec2 p, out vec2 number) {
    vec2 g = vec2(p.x - p.y * 0.57735, p.y * 1.15470);
    vec2 cell = floor(g);
    vec2 f = fract(g);
    bool far = f.x + f.y > 1.0;
    number = cell + (far ? 0.5 : 0.0);
    float a = hash(cell + vec2(1.0, 0.0)).x;
    float b = hash(cell + vec2(0.0, 1.0)).x;
    float c = hash(far ? cell + 1.0 : cell).x;
    vec2 slope = far ? vec2(c - b, c - a) : vec2(a - c, b - c);
    vec3 sides = far ? vec3(f.x + f.y - 1.0, 1.0 - f) : vec3(1.0 - f.x - f.y, f);
    return vec3(slope.x, (2.0 * slope.y - slope.x) * 0.57735, min(sides.x, min(sides.y, sides.z)));
}

void main() {
    vec3 eye = normalize(toEye);
    // where the skin goes on the body, from how it changes on the screen
    vec3 px = dFdx(seen), py = dFdy(seen);
    vec2 ux = dFdx(pixel), uy = dFdy(pixel);
    float turn = ux.x * uy.y - uy.x * ux.y;
    vec3 across = (px * uy.y - py * ux.y) * sign(turn);
    vec3 along = (py * ux.x - px * uy.x) * sign(turn);
    across = length(across) > 1e-9 ? normalize(across) : vec3(1.0, 0.0, 0.0);
    along = length(along) > 1e-9 ? normalize(along) : vec3(0.0, 1.0, 0.0);

    vec2 p = pixel / 2.7 + 0.35;
    vec2 number;
    vec3 front = facet(p, number);
    vec2 luck = hash(number + 17.0);

    // it grows from the feet up, one facet after the other
    float comes = told.r * 0.72 + luck.x * 0.28;
    float reached = told.g * 1.06 - comes;
    if (reached < 0.0) {
        discard;
    }
    float fresh = told.g < 0.999 ? smoothstep(0.16, 0.0, reached) : 0.0;

    vec3 cut = normalize(face - (across * front.x + along * front.y) * 0.62);
    float facing = clamp(dot(cut, eye), 0.0, 1.0);

    // the back of the stone, seen through the front one
    float depth = 0.55 / max(dot(face, eye), 0.35);
    vec2 slide = vec2(dot(eye, across), dot(eye, along)) * depth;
    vec3 back = facet((p - slide) * 1.3 + 40.0, number);
    vec2 fate = hash(number + 5.0);
    vec3 cutBack = normalize(face - (across * back.x + along * back.y) * 1.1);

    vec3 lamp = normalize(up * 0.9 + vec3(0.35, 0.0, 0.55));
    vec3 half1 = normalize(lamp + eye);
    float shine = pow(clamp(dot(cut, half1), 0.0, 1.0), 26.0);
    float inner = pow(clamp(dot(cutBack, half1), 0.0, 1.0), 9.0);
    vec3 mirror = reflect(-eye, cut);
    float sky = smoothstep(-0.25, 0.9, dot(mirror, up));
    float rim = pow(1.0 - clamp(dot(face, eye), 0.0, 1.0), 2.4);

    // each facet splits the light a little, in its own colour
    vec3 split = 0.5 + 0.5 * cos(6.2832 * (fate.x + facing * 1.4 + vec3(0.0, 0.33, 0.67)));
    // now and then one of them catches the sun
    float wink = pow(0.5 + 0.5 * sin(time * (0.9 + luck.y) + luck.x * 60.0), 24.0) * smoothstep(0.72, 0.9, luck.y);

    float wide = fwidth(front.z) + 0.02;
    float line = 1.0 - smoothstep(0.012, 0.012 + wide, front.z);
    float lineBack = 1.0 - smoothstep(0.0, 1.5 * wide, back.z);
    // a band of light that goes up the body
    float sweep = exp(-pow((told.r - fract(time * 0.28) * 1.6 + 0.3) * 9.0, 2.0));

    // brighter towards one corner of each facet, as a mirror that is not quite flat
    float bend = 0.75 + 0.5 * smoothstep(0.0, 0.33, front.z);
    vec3 light = ICE * (0.05 + 0.34 * sky * sky) + DEEP * 0.16;
    light += mix(ICE, split, 0.5) * inner * 0.30;
    light += vec3(0.92, 0.98, 1.0) * (shine * 0.50 + wink * 0.42) * bend;
    light += ICE * lineBack * 0.07;
    light += mix(ICE, vec3(1.0), 0.4) * line * (0.10 + 0.34 * sky + 0.45 * sweep);
    light += ICE * rim * 0.55 + ICE * sweep * 0.16;
    float body = 0.38 + 0.22 * (1.0 - sky) + 0.25 * rim + 0.12 * line;

    // struck, it whitens along its cuts, as glass does
    float blow = told.b * (0.35 + 0.65 * smoothstep(0.16, 0.0, front.z));
    light += vec3(0.9, 0.97, 1.0) * (blow * 0.9 + fresh * 0.8);
    body += 0.3 * blow + 0.3 * fresh;

    fragColor = vec4(light, clamp(body, 0.0, 0.92)) * told.a;
}
