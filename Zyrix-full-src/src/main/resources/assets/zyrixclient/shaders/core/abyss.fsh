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

mat3 rotX(float a) {
    float c = cos(a), s = sin(a);
    return mat3(1.0, 0.0, 0.0, 0.0, c, s, 0.0, -s, c);
}

mat3 rotY(float a) {
    float c = cos(a), s = sin(a);
    return mat3(c, 0.0, s, 0.0, 1.0, 0.0, -s, 0.0, c);
}

float hash(vec3 p) {
    p = fract(p * vec3(443.897, 441.423, 437.195));
    p += dot(p, p.yzx + 19.19);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 x) {
    vec3 p = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(hash(p + vec3(0,0,0)), hash(p + vec3(1,0,0)), f.x),
            mix(hash(p + vec3(0,1,0)), hash(p + vec3(1,1,0)), f.x), f.y),
        mix(mix(hash(p + vec3(0,0,1)), hash(p + vec3(1,0,1)), f.x),
            mix(hash(p + vec3(0,1,1)), hash(p + vec3(1,1,1)), f.x), f.y),
        f.z
    );
}

float fbm(vec3 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; ++i) {
        v += a * noise(p);
        p *= 2.05;
        a *= 0.5;
    }
    return v;
}

void main() {
    // Kynex Abyss: an endless deep-ocean ceiling - near-black blue with slow
    // rolling pressure waves and faint god-rays beaming down from above.
    vec2 uv = gl_FragCoord.xy / uResolution;
    vec2 sp = uv * 2.0 - 1.0;
    float aspect = uResolution.x / uResolution.y;
    float tanV = tan(radians(uFov) * 0.5);
    vec3 rayV = normalize(vec3(sp.x * tanV * aspect, sp.y * tanV, 1.0));
    vec3 ray = zyrixSkyRay(rotY(uCameraDir.x) * rotX(uCameraDir.y) * rayV);

    float t = uTime * uSpeed * 0.02;
    float depthFade = clamp(ray.y * 0.5 + 0.5, 0.0, 1.0);
    vec3 deep = vec3(0.004, 0.014, 0.03);
    vec3 shallow = mix(vec3(0.02, 0.10, 0.16), uColor * 0.22, 0.45);
    vec3 col = mix(deep, shallow, pow(depthFade, 1.6));

    // Slow rolling pressure waves.
    vec3 p = ray * (1.1 + uScale * 0.4);
    float wave = fbm(p + vec3(0.0, t, t * 0.3));
    float wave2 = fbm(p * 1.7 - vec3(t * 0.5, 0.0, t));
    col += shallow * pow(clamp(wave * wave2, 0.0, 1.0), 2.0) * (0.35 + uIntensity * 0.25);

    // Faint god-rays from straight above.
    float rays = pow(clamp(wave2, 0.0, 1.0), 3.0) * clamp(ray.y, 0.0, 1.0);
    col += mix(uColor, vec3(0.4, 0.85, 1.0), 0.4) * rays * 0.22;

    // Suspended marine snow drifting down.
    float snow = pow(hash(floor(ray * 90.0 + vec3(0.0, -t * 2.0, 0.0))), 60.0);
    col += vec3(0.55, 0.75, 0.9) * snow * 0.35;
    col = mix(deep, col, uAlpha);

    fragColor = vec4(col, uAlpha);
}
