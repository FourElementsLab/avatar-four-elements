#version 150

uniform sampler2D DiffuseSampler;
uniform vec3 CoordModifyX;
uniform vec3 CoordModifyY;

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
    vec4 finalColor = vec4(0.0, 0.0, 0.0, 1.0);
    vec2 polarBase = toPolar(texCoord);
    for (int i = 0; i < 3; i++) {
        vec2 offset = vec2(CoordModifyX[i], CoordModifyY[i]);
        vec2 modifiedCoord = toRectangular(polarBase + offset);
        finalColor[i] = texture(DiffuseSampler, modifiedCoord)[i];
    }
    fragColor = finalColor;
}
