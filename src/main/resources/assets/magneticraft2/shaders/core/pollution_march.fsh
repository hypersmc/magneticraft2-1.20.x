#version 150

uniform sampler2D SceneDepth;
uniform sampler2D PollutionField;
uniform mat4 InverseViewProjection;
uniform vec3 CameraInField;
uniform vec2 FieldSize; // block span, texel side count
uniform vec2 WorldPhase;
uniform float TimeSeconds;
uniform float MaxDistance;
uniform int StepCount;

in vec2 texCoord;
out vec4 fragColor;

vec3 unproject(vec2 uv, float depth) {
    vec4 p = InverseViewProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

// Continuous, periodic world-space value noise; no camera-facing geometry.
// A 256-cell period at 16-block scale matches the Java origin modulo 4096.
float hash(vec2 p) {
    p = mod(p, 256.0);
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}
float noise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x),
               mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

float densityAt(vec3 p) {
    vec2 uv = p.xz / FieldSize.x;
    float edge = min(min(uv.x, uv.y), min(1.0 - uv.x, 1.0 - uv.y));
    if (edge <= 0.0) return 0.0;
    float edgeFade = smoothstep(0.0, 1.0 / FieldSize.y, edge);
    vec2 lo = vec2(0.5 / FieldSize.y);
    vec4 field = texture(PollutionField, clamp(uv, lo, vec2(1.0) - lo));
    if (field.r <= 0.05 || field.a < 0.001) return 0.0;
    float terrain = (field.g + field.b * 256.0) * 255.0 / field.a;
    float strength = smoothstep(0.05, 1.0, field.r);
    float h = p.y - terrain;
    if (h < -4.0 || h > 36.0) return 0.0;
    // Dense near the surface and gradually thinner higher up. A soft,
    // irregular upper boundary is tied to world coordinates, not the viewer.
    vec2 phase = (p.xz + WorldPhase) / 16.0;
    phase += vec2(TimeSeconds * 0.0625, TimeSeconds * 0.0625);
    float n = noise2(phase + vec2(h * 0.045, -h * 0.031));
    float top = 12.0 + 15.0 * strength + 7.0 * n;
    float vertical = smoothstep(-4.0, 1.0, h) * (1.0 - smoothstep(top * 0.28, top, h));
    return strength * vertical * (0.50 + 0.90 * n) * edgeFade;
}

void main() {
    float depth = texture(SceneDepth, texCoord).r;
    vec3 nearPoint = unproject(texCoord, 0.0);
    vec3 hit = unproject(texCoord, depth);
    vec3 delta = hit - nearPoint;
    float sceneDistance = min(length(delta), MaxDistance);
    // Store scene distance with 16-bit precision in G/B for bilateral upscale.
    float encodedDepth = floor(clamp(sceneDistance / MaxDistance, 0.0, 1.0) * 65535.0 + 0.5);
    vec2 depthBytes = vec2(floor(encodedDepth / 256.0), mod(encodedDepth, 256.0)) / 255.0;
    if (sceneDistance <= 0.001) {
        fragColor = vec4(0.0, depthBytes, 1.0);
        return;
    }
    vec3 dir = normalize(delta);
    vec3 origin = nearPoint + CameraInField;
    int count = min(StepCount, max(1, int(ceil(sceneDistance / 2.5))));
    float stride = sceneDistance / float(count);
    float opticalDepth = 0.0;
    for (int i = 0; i < 40; ++i) {
        if (i >= count || opticalDepth >= 4.0) break;
        float t = (float(i) + 0.5) * stride;
        // Smooth range taper limits the sampled neighborhood; unlike vanilla
        // fog, clear air never contributes to opacity.
        float rangeFade = 1.0 - smoothstep(MaxDistance * 0.80, MaxDistance, t);
        opticalDepth += densityAt(origin + dir * t) * stride * 0.085 * rangeFade;
    }
    fragColor = vec4(1.0 - exp(-opticalDepth), depthBytes, 1.0);
}
