uniform sampler2D SceneDepth;
uniform sampler2D PollutionField;
uniform sampler2D PlumeField;
uniform int HasPlumes;
uniform mat4 InverseViewProjection;
uniform vec3 CameraInField;
uniform vec2 FieldSize; // block span, texel side count
uniform vec2 WorldPhase;
uniform float TimeSeconds;
uniform float MaxDistance;
uniform int StepCount;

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

vec2 regionalAirAt(vec3 p) {
    vec2 uv = p.xz / FieldSize.x;
    float edge = min(min(uv.x, uv.y), min(1.0 - uv.x, 1.0 - uv.y));
    if (edge <= 0.0) return vec2(0.0, 0.5);
    float edgeFade = smoothstep(0.0, 1.0 / FieldSize.y, edge);
    vec2 lo = vec2(0.5 / FieldSize.y);
    vec4 field = texture(PollutionField, clamp(uv, lo, vec2(1.0) - lo));
    if (field.r <= 0.05 || field.a < 0.001) return vec2(0.0, 0.5);
    float terrain = (field.g + field.b * 256.0) * 255.0 / field.a;
    float strength = smoothstep(0.05, 1.0, field.r);
    float h = p.y - terrain;
    if (h < -4.0 || h > 36.0) return vec2(0.0, 0.5);
    // Dense near the surface and gradually thinner higher up. A soft,
    // irregular upper boundary is tied to world coordinates, not the viewer.
    vec2 phase = (p.xz + WorldPhase) / 16.0;
    phase += vec2(TimeSeconds * 0.0625, TimeSeconds * 0.0625);
    float n = noise2(phase + vec2(h * 0.045, -h * 0.031));
    float top = 12.0 + 15.0 * strength + 7.0 * n;
    float vertical = smoothstep(-4.0, 1.0, h) * (1.0 - smoothstep(top * 0.28, top, h));
    float density = strength * vertical * (0.50 + 0.90 * n) * edgeFade;
    // Reuse the same continuous world-space noise: thicker pockets read as
    // soot, while higher, thinner layers are lighter ash. Tone does not
    // change the extinction, height envelope, or density calculation.
    float tone = clamp(0.48 + (0.50 - n) * 1.25
                       + 0.42 * smoothstep(1.0, 24.0, h), 0.0, 1.0);
    return vec2(density, tone);
}

// Same finite support as PollutionPlume.concentration on the server.
// A bin contains each source whose support overlaps it, including across
// chunk boundaries. Empty bins cost one texel fetch; no global source loop.
float localPlumeAt(vec3 p) {
    if (HasPlumes == 0) return 0.0;
    ivec2 cell = ivec2(floor(p.xz / 16.0));
    int side = int(FieldSize.y);
    if (any(lessThan(cell, ivec2(0))) || any(greaterThanEqual(cell, ivec2(side)))) return 0.0;
    int base = cell.x * 16;
    vec4 first = texelFetch(PlumeField, ivec2(base, cell.y), 0);
    int count = min(8, int(floor(first.a * 255.0 + 0.5)));
    float result = 0.0;
    for (int i = 0; i < 8; ++i) {
        if (i >= count) break;
        vec4 entry = i == 0 ? first : texelFetch(PlumeField, ivec2(base + 2 * i, cell.y), 0);
        vec3 bytes = floor(entry.rgb * 255.0 + 0.5);
        vec2 heightBytes = floor(texelFetch(PlumeField, ivec2(base + 2 * i + 1, cell.y), 0).rg * 255.0 + 0.5);
        float h = p.y - dot(heightBytes, vec2(1.0, 256.0));
        if (h <= -2.0 || h >= 12.0) continue;
        vec2 outlet = vec2(cell) * 16.0 + bytes.rg - 16.0 + 0.5;
        vec2 offset = p.xz - outlet;
        float radius = 3.0 + 0.35 * max(0.0, h);
        float distanceSquared = dot(offset, offset);
        if (distanceSquared >= radius * radius) continue;
        float lateral = 1.0 - smoothstep(0.0, radius * radius, distanceSquared);
        float vertical = smoothstep(-2.0, 0.0, h) * (1.0 - smoothstep(1.0, 12.0, h));
        result = max(result, bytes.b / 100.0 * lateral * vertical);
    }
    // Same soft outer snapshot boundary as the regional field.
    vec2 uv = p.xz / FieldSize.x;
    float edge = min(min(uv.x, uv.y), min(1.0 - uv.x, 1.0 - uv.y));
    return result * smoothstep(0.0, 1.0 / FieldSize.y, edge);
}

vec2 densityAndToneAt(vec3 p) {
    vec2 background = regionalAirAt(p);
    if (HasPlumes == 0) return background;
    float plume = localPlumeAt(p);
    if (plume <= background.x) return background;
    // Near-source concentration replaces the weaker ambient density; no
    // extra persistent mass or additive double-counting. Fresh emissions
    // are sootier only to the extent that the local plume dominates.
    float dominance = (plume - background.x) / plume;
    return vec2(plume, mix(background.y, 0.12, dominance));
}

// Both the reduced-resolution pass and exact edge resolve use this identical
// integral, including the same maximum ray length and sample budget.
vec2 integratePollution(vec3 nearPoint, vec3 delta, float sceneDistance) {
    if (sceneDistance <= 0.001) return vec2(0.0, 0.5);
    vec3 dir = normalize(delta);
    vec3 origin = nearPoint + CameraInField;
    int count = min(StepCount, max(1, int(ceil(sceneDistance / 2.5))));
    float stride = sceneDistance / float(count);
    float opticalDepth = 0.0;
    float toneSum = 0.0;
    float toneWeight = 0.0;
    for (int i = 0; i < 40; ++i) {
        if (i >= count || opticalDepth >= 4.0) break;
        float t = (float(i) + 0.5) * stride;
        // Smooth range taper limits the sampled neighborhood; unlike vanilla
        // fog, clear air never contributes to opacity.
        float rangeFade = 1.0 - smoothstep(MaxDistance * 0.80, MaxDistance, t);
        vec2 air = densityAndToneAt(origin + dir * t);
        float segment = air.x * stride * 0.030 * rangeFade;
        // Approximate front-weighted scattering colour without another exp
        // per ray step. This weight affects only colour, not transmittance.
        float visibility = 1.0 / (1.0 + opticalDepth + 0.5 * segment);
        float weight = segment * visibility * visibility;
        toneSum += air.y * weight;
        toneWeight += weight;
        opticalDepth += segment;
    }
    float opacity = clamp(1.0 - exp(-opticalDepth), 0.0, 1.0);
    float tone = toneWeight > 0.000001 ? clamp(toneSum / toneWeight, 0.0, 1.0) : 0.5;
    return vec2(opacity, tone);
}

// Keep the existing RGBA8 target: A=0 is unwritten, A=128..255 is a
// valid sample with a seven-bit tone. R and both depth bytes are unchanged.
float encodeTone(float tone) {
    return (128.0 + 127.0 * clamp(tone, 0.0, 1.0)) / 255.0;
}
float decodeTone(float encoded) {
    return clamp((encoded * 255.0 - 128.0) / 127.0, 0.0, 1.0);
}
