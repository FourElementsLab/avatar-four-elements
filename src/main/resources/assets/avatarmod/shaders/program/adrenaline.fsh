#version 150

uniform sampler2D DiffuseSampler;
uniform vec3 ColorMult;
uniform float BlurAmount;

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
    mat3 kernel = mat3(
        0.0, 0.3, 0.0,
        0.0, 0.4, 0.0,
        0.0, 0.3, 0.0
    );

    vec4 sum = vec4(0.0, 0.0, 0.0, 1.0);
    vec4 unblurredPixel = texture(DiffuseSampler, texCoord);
    vec2 polarBase = toPolar(texCoord);
    float blurWeight = min(1.0, polarBase.x * 2.0);

    for (int i = 0; i < 3; i++) {
        for (int j = 0; j < 3; j++) {
            float pixelWeight = kernel[i][j];
            if (pixelWeight <= 0.0) continue;
            vec2 offsetCoordinate = vec2(float(i - 1), float(j - 1)) * BlurAmount;
            vec2 newCoord = toRectangular(polarBase + offsetCoordinate);
            vec4 blurredPixel = texture(DiffuseSampler, newCoord) * vec4(ColorMult, 1.0);
            vec4 weightedBlur = mix(unblurredPixel, blurredPixel, blurWeight);
            sum.rgb += pixelWeight * weightedBlur.rgb;
        }
    }

    fragColor = sum;
}
