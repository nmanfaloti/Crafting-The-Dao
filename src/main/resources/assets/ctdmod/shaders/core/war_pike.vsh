#version 150

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 PlaceMat;        // from the model to the world, seen from the camera
uniform float GameTime;

out vec3 eye;                 // towards the viewer, in the world
out vec3 normal;
out vec2 skin;                // its matter, and how far along it is

void main() {
    vec3 at = Position;
    vec3 out_ = Normal;
    skin = vec2(UV0.x, 1.0 - UV0.y);
    if (skin.x > 0.8) {       // a cloth waves, more and more from its pole on
        float t = GameTime * 1200.0;
        float wave = skin.y * 5.0 - t * 7.0 + Position.y * 1.3;
        at.z += 0.22 * skin.y * sin(wave);
        at.y -= 0.10 * skin.y * skin.y;
        out_ = normalize(Normal + sign(Normal.z) * vec3(-0.9 * skin.y * cos(wave), 0.0, 0.0));
    }
    gl_Position = ProjMat * ModelViewMat * vec4(at, 1.0);
    eye = -(PlaceMat * vec4(at, 1.0)).xyz;
    normal = mat3(PlaceMat) * out_;
}
