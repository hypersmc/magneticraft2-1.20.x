#version 150

#moj_import <magneticraft2:pollution_raymarch.glsl>

in vec2 texCoord;
out vec4 fragColor;

void main() {
    float depth = texture(SceneDepth, texCoord).r;
    vec3 nearPoint = unproject(texCoord, 0.0);
    vec3 hit = unproject(texCoord, depth);
    vec3 delta = hit - nearPoint;
    float sceneDistance = min(length(delta), MaxDistance);
    // Store scene distance with 16-bit precision in G/B for bilateral upscale.
    float encodedDepth = floor(clamp(sceneDistance / MaxDistance, 0.0, 1.0) * 65535.0 + 0.5);
    vec2 depthBytes = vec2(floor(encodedDepth / 256.0), mod(encodedDepth, 256.0)) / 255.0;
    vec2 air = integratePollution(nearPoint, delta, sceneDistance);
    fragColor = vec4(air.x, depthBytes, encodeTone(air.y));
}
