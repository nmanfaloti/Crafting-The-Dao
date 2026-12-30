#version 150
in vec3 Position; in vec2 UV0;                                       // side (-1 or 1) and height; how wide and thick the sword is there
uniform mat4 ModelViewMat; uniform mat4 ProjMat;
uniform mat4 Modele;                                                 // from the model to the camera
uniform float Spread;
out float across; out float body; out float high;
void main() {
    vec3 eye = (inverse(ModelViewMat * Modele) * vec4(0.0, 0.0, 0.0, 1.0)).xyz;
    vec2 to = eye.xz;
    vec2 aside = normalize(vec2(to.y, -to.x) + vec2(1e-5, 0.0));       // around the axis of the sword, flat to the eye
    body = length(UV0 * aside);
    across = Position.x * (body + Spread);
    high = Position.y;
    gl_Position = ProjMat * ModelViewMat * Modele * vec4(aside.x * across, high, aside.y * across, 1.0);
}
