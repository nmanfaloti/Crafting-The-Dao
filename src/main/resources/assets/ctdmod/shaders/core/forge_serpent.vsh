#version 150
// The body of a dragon, modelled straight, bent along 24 points from its neck to its tail.
in vec3 Position; in vec2 UV0; in vec4 Color; in vec3 Normal;
uniform mat4 ModelViewMat; uniform mat4 ProjMat;
uniform mat4 Modele;
uniform mat4 Corps0; uniform mat4 Corps1; uniform mat4 Corps2; uniform mat4 Corps3; uniform mat4 Corps4; uniform mat4 Corps5;
uniform mat4 Dos0; uniform mat4 Dos1; uniform mat4 Dos2; uniform mat4 Dos3; uniform mat4 Dos4; uniform mat4 Dos5;
uniform float Epaisseur;
out vec3 vue; out vec3 normale; out vec3 lieu; out vec2 relief; flat out int genre;

vec3 corps(int i) {
    i = clamp(i, 0, 23);
    int m = i / 4, k = i - 4 * m;
    return (m == 0 ? Corps0[k] : m == 1 ? Corps1[k] : m == 2 ? Corps2[k] : m == 3 ? Corps3[k] : m == 4 ? Corps4[k] : Corps5[k]).xyz;
}

vec3 dos(int i) {
    int m = i / 4, k = i - 4 * m;
    return (m == 0 ? Dos0[k] : m == 1 ? Dos1[k] : m == 2 ? Dos2[k] : m == 3 ? Dos3[k] : m == 4 ? Dos4[k] : Dos5[k]).xyz;
}

void main() {
    float along = clamp(-Position.z / 14.0, 0.0, 1.0) * 23.0;
    int i = min(int(along), 22);
    float t = along - float(i);
    vec3 a = corps(i - 1), b = corps(i), c = corps(i + 1), d = corps(i + 2);
    if (i == 0) a = 2.0 * b - c;
    if (i == 22) d = 2.0 * c - b;
    vec3 at = 0.5 * (2.0 * b + (c - a) * t + (2.0 * a - 5.0 * b + 4.0 * c - d) * t * t + (3.0 * b - a - 3.0 * c + d) * t * t * t);
    vec3 way = -normalize(0.5 * ((c - a) + 2.0 * (2.0 * a - 5.0 * b + 4.0 * c - d) * t + 3.0 * (3.0 * b - a - 3.0 * c + d) * t * t) + vec3(1e-5, 0.0, 0.0));
    vec3 up = mix(dos(i), dos(i + 1), t);
    up = normalize(up - way * dot(up, way));
    vec3 side = cross(up, way);
    float over = Position.z + clamp(-Position.z, 0.0, 14.0);          // the tuft goes on past the last point
    vec4 p = Modele * vec4(at + (side * Position.x + up * Position.y + way * over) * Epaisseur, 1.0);
    gl_Position = ProjMat * ModelViewMat * p;
    vue = p.xyz; normale = mat3(Modele) * (side * Normal.x + up * Normal.y + way * Normal.z);
    lieu = Position; relief = Color.rg; genre = int(Color.b * 255.0 + 0.5);
}
