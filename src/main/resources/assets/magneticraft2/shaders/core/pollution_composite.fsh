#version 150

uniform sampler2D SceneDepth;
uniform sampler2D VolumeResult;
uniform mat4 InverseViewProjection;
uniform float MaxDistance;
uniform vec3 SmogColor;

in vec2 texCoord;
out vec4 fragColor;

vec3 unproject(vec2 uv, float depth) {
    vec4 p = InverseViewProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}
void main() {
    float depth = texture(SceneDepth, texCoord).r;
    float sceneDistance = min(length(unproject(texCoord, depth) - unproject(texCoord, 0.0)), MaxDistance);
    ivec2 size = textureSize(VolumeResult, 0);
    vec2 coord = texCoord * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(coord));
    vec2 f = fract(coord);
    float opacity = 0.0;
    float weightSum = 0.0;
    // Four low-resolution taps, reject samples across depth discontinuities.
    // In particular a sky sample must not place distant smog over a nearby
    // wall or gear silhouette.
    for (int y = 0; y <= 1; ++y) {
        for (int x = 0; x <= 1; ++x) {
            ivec2 cell = clamp(base + ivec2(x, y), ivec2(0), size - ivec2(1));
            vec4 value = texelFetch(VolumeResult, cell, 0);
            float encodedDepth = dot(floor(value.gb * 255.0 + 0.5), vec2(256.0, 1.0));
            float distance = encodedDepth / 65535.0 * MaxDistance;
            float threshold = max(0.65, sceneDistance * 0.045);
            float compatible = 1.0 - smoothstep(threshold, threshold * 2.0, abs(distance - sceneDistance));
            float bilinear = (x == 0 ? 1.0 - f.x : f.x) * (y == 0 ? 1.0 - f.y : f.y);
            float w = bilinear * compatible;
            opacity += value.r * w;
            weightSum += w;
        }
    }
    // When none of the coarse samples describe this surface, prefer a clean
    // edge to smog incorrectly bleeding through opaque foreground geometry.
    float alpha = weightSum > 0.0001 ? opacity / weightSum : 0.0;
    fragColor = vec4(SmogColor, alpha);
}
