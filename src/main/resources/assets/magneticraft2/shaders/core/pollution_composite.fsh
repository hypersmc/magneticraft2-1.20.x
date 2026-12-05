#version 150

#moj_import <magneticraft2:pollution_raymarch.glsl>

uniform sampler2D VolumeResult;
uniform vec3 SootColor;
uniform vec3 AshColor;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    float depth = texture(SceneDepth, texCoord).r;
    vec3 nearPoint = unproject(texCoord, 0.0);
    vec3 delta = unproject(texCoord, depth) - nearPoint;
    float sceneDistance = min(length(delta), MaxDistance);
    ivec2 size = textureSize(VolumeResult, 0);
    vec2 coord = texCoord * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(coord));
    vec2 f = fract(coord);
    float opacity = 0.0;
    float weightSum = 0.0;
    float toneSum = 0.0;
    bool refine = false;
    // Smooth regions use the cheap 2x2 resolve. If a contributing tap is
    // unwritten or represents another surface, this is a depth edge and
    // the coarse grid cannot faithfully describe the full-resolution ray.
    float threshold = max(0.35, sceneDistance * 0.02);
    for (int y = 0; y <= 1; ++y) {
        for (int x = 0; x <= 1; ++x) {
            float w = (x == 0 ? 1.0 - f.x : f.x) * (y == 0 ? 1.0 - f.y : f.y);
            if (w <= 0.0001) continue;
            ivec2 cell = clamp(base + ivec2(x, y), ivec2(0), size - ivec2(1));
            vec4 value = texelFetch(VolumeResult, cell, 0);
            float encodedDepth = dot(floor(value.gb * 255.0 + 0.5), vec2(256.0, 1.0));
            float distance = encodedDepth / 65535.0 * MaxDistance;
            if (value.a < 0.5 || abs(distance - sceneDistance) > threshold) {
                refine = true;
            } else {
                opacity += value.r * w;
                // Weight colour by opacity so clear-air neighbours do not
                // wash out polluted samples during bilinear reconstruction.
                toneSum += value.r * decodeTone(value.a) * w;
                weightSum += w;
            }
        }
    }
    // Do not return zero when every coarse sample misses a thin foreground
    // object, or substitute a farther ray that includes air behind that object.
    // Re-march only these edge pixels with their real full-resolution depth.
    vec2 air;
    if (refine || weightSum <= 0.0001) {
        air = integratePollution(nearPoint, delta, sceneDistance);
    } else {
        air = vec2(opacity / weightSum, opacity > 0.000001 ? toneSum / opacity : 0.5);
    }
    fragColor = vec4(mix(SootColor, AshColor, clamp(air.y, 0.0, 1.0)),
                     clamp(air.x, 0.0, 1.0));
}
