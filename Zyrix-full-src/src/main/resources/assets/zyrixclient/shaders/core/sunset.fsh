#version 150

in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform ShaderFogData {
    vec2 uResolution;
    vec2 uCameraDir;
    vec3 uColor;
    float uTime;
    float uAlpha;
    float uSpeed;
    float uScale;
    float uIntensity;
    float uFov;
    float uSaturnSize;
    float uRingTilt;
    float uGalaxy;
    vec4 uSkyMap;
    mat4 uInvViewProj;
};

vec3 zyrixSkyRay(vec3 legacy) {
    vec2 uv = gl_FragCoord.xy / uResolution;
    if (uSkyMap.x > 0.5) {
        vec2 o = uv * 2.0 - 1.0;
        vec2 p = vec2(o.x + o.y, o.x - o.y) * 0.5;
        return normalize(vec3(p.x, max(1.0 - abs(p.x) - abs(p.y), 0.0), p.y));
    }
    if (uSkyMap.y > 0.5) {
        vec4 w = uInvViewProj * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
        vec3 d = normalize(w.xyz / w.w);
        return vec3(-d.x, d.y, d.z);
    }
    return legacy;
}

float hash(vec2 p) {
    p = fract(p * vec2(443.897, 441.423));
    p += dot(p, p.yx + 19.19);
    return fract((p.x + p.y) * p.x);
}

float noise(vec2 x) {
    vec2 p = floor(x);
    vec2 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(p), hash(p + vec2(1, 0)), f.x),
               mix(hash(p + vec2(0, 1)), hash(p + vec2(1, 1)), f.x), f.y);
}

void main() {
    // Kynex Sunset: a warm dusk gradient with a low sun and drifting cloud
    // bands; the theme color rides the sun while the sky cools toward violet.
    vec2 uv = gl_FragCoord.xy / uResolution;
    float t = uTime * uSpeed * 0.02;
    float horizon = 0.62;

    vec3 zenith = vec3(0.09, 0.06, 0.22);
    vec3 mid = mix(vec3(0.98, 0.45, 0.20), uColor, 0.35);
    vec3 low = mix(vec3(1.0, 0.72, 0.35), uColor, 0.55);

    vec3 col = mix(low, mid, smoothstep(0.0, 0.55, uv.y));
    col = mix(col, zenith, smoothstep(0.35, 1.0, uv.y));

    // Low sun near the horizon.
    vec2 sunPos = vec2(0.5 + sin(t * 0.4) * 0.08, horizon - 0.16);
    float sunD = length((uv - sunPos) * vec2(1.6, 1.0));
    float sun = smoothstep(0.16, 0.0, sunD);
    float halo = exp(-sunD * (4.5 - uIntensity * 1.5)) * 0.55;
    col += (uColor * 1.2 + vec3(0.35)) * sun * (1.2 + uIntensity);
    col += uColor * halo;

    // Drifting cloud bands silhouetted against the glow.
    float clouds = noise(vec2(uv.x * (2.0 + uScale) + t, uv.y * 5.0)) * 0.6
                 + noise(vec2(uv.x * (7.0 + uScale) - t * 1.6, uv.y * 16.0)) * 0.4;
    float bandMask = smoothstep(0.25, 0.75, clouds) * smoothstep(0.85, 0.45, uv.y);
    col = mix(col, col * 0.32, bandMask * 0.8);
    col = mix(vec3(0.0), col, uAlpha);

    fragColor = vec4(col, uAlpha);
}
