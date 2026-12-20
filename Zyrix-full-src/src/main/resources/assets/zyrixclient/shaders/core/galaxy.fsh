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

void main() {
    // Kynex Galaxy: a tilted spiral band of star dust around the sky, with a
    // bright core riding the theme color and a dense starfield.
    vec2 uv = gl_FragCoord.xy / uResolution;
    vec2 sp = uv * 2.0 - 1.0;
    float aspect = uResolution.x / uResolution.y;
    float tanV = tan(radians(uFov) * 0.5);
    vec3 rayV = normalize(vec3(sp.x * tanV * aspect, sp.y * tanV, 1.0));
    vec3 ray = zyrixSkyRay(rotY(uCameraDir.x) * rotX(uCameraDir.y) * rayV);

    float t = uTime * uSpeed * 0.03;
    // Tilt the galactic plane.
    vec3 rp = rotX(0.45) * ray;
    float bandDist = abs(rp.y);
    float along = atan(rp.z, rp.x);
    float swirl = sin(along * 3.0 + t) * 0.15;
    float band = exp(-pow((bandDist + swirl) * (2.2 + uScale), 2.2));
    float dust = hash(floor(rp * (120.0 + uScale * 60.0)));
    float stars = pow(hash(floor(rp * 420.0)), 40.0) * 2.4;

    vec3 dark = vec3(0.006, 0.008, 0.02);
    vec3 core = uColor * (1.4 + uIntensity * 2.2);
    vec3 outer = mix(vec3(uColor.b, uColor.r, uColor.g), uColor, 0.4);
    vec3 col = dark;
    col += core * band * 0.55;
    col += outer * band * dust * 0.8;
    col += vec3(1.0) * stars * (0.35 + band * 1.4);
    // Faint core bulge at the center of the band.
    float bulge = exp(-pow(length(rp.xy * 1.8), 2.0));
    col += core * bulge * 0.35;
    col = mix(dark, col, uAlpha);

    fragColor = vec4(col, uAlpha);
}
