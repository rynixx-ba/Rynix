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
        p *= 2.03;
        a *= 0.5;
    }
    return v;
}

void main() {
    // Kynex Blood Moon: a huge crimson moon hanging over churning dark smoke;
    // the theme color tints the haze while the moon stays deep red.
    vec2 uv = gl_FragCoord.xy / uResolution;
    vec2 sp = uv * 2.0 - 1.0;
    float aspect = uResolution.x / uResolution.y;
    float tanV = tan(radians(uFov) * 0.5);
    vec3 rayV = normalize(vec3(sp.x * tanV * aspect, sp.y * tanV, 1.0));
    vec3 ray = zyrixSkyRay(rotY(uCameraDir.x) * rotX(uCameraDir.y) * rayV);

    float t = uTime * uSpeed * 0.035;
    vec3 p = ray * (0.6 + uScale * 0.3);
    vec3 q = vec3(fbm(p + vec3(0.0, t, 0.0)), fbm(p + vec3(1.3, 0.7, t * 0.7)), fbm(p + vec3(2.1, t, 0.4)));
    float smoke = fbm(p + q * 1.6);
    float cloud = pow(clamp(smoke, 0.0, 1.0), 1.8);

    vec3 night = vec3(0.02, 0.004, 0.008);
    vec3 hazeColor = mix(vec3(0.45, 0.03, 0.06), uColor * 0.6, 0.35);
    vec3 col = mix(night, hazeColor * 0.55, cloud);

    // The blood moon disc, fixed in the sky.
    vec3 moonDir = normalize(vec3(0.35, 0.42, 1.0));
    float moonD = distance(normalize(ray), moonDir);
    float moonSize = 0.18 + uIntensity * 0.08;
    float moon = smoothstep(moonSize, moonSize - 0.004, moonD);
    float moonGlow = exp(-moonD * (6.0 + uScale * 4.0)) * 0.6;
    vec3 moonColor = vec3(0.85, 0.08, 0.13);
    col = mix(col, moonColor, moon * 0.92);
    col += moonColor * moonGlow;
    // Craters: darker patches across the disc.
    float craters = fbm(ray * 14.0) * moon;
    col = mix(col, moonColor * 0.55, craters * 0.5);
    // Smoke occludes the moon softly.
    col = mix(col, hazeColor * 0.4, cloud * smoothstep(0.25, 0.75, smoke));
    col = mix(night, col, uAlpha);

    fragColor = vec4(col, uAlpha);
}
