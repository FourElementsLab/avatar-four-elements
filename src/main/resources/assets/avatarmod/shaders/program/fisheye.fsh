#version 150

uniform sampler2D DiffuseSampler;
uniform float Amount;
uniform float Zoom;

in vec2 texCoord;
out vec4 fragColor;

vec2 toPolar(vec2 inputt) {
    vec2 cartesian = inputt - vec2(0.5, 0.5);
    float angle = atan(cartesian.y, cartesian.x);
    float dist = length(cartesian);
    return vec2(dist, angle);
}

vec2 toRectangular(vec2 inputt) {
    float angle = inputt.y;
    float dist = inputt.x;
    return vec2(dist * cos(angle), dist * sin(angle)) + vec2(0.5, 0.5);
}

void main() {
    vec2 polar = toPolar(texCoord);
    polar.x = polar.x * (1.0 + Amount * polar.x * polar.x);
    polar.x *= (1.0 - Zoom);
    fragColor = texture(DiffuseSampler, toRectangular(polar));
}
