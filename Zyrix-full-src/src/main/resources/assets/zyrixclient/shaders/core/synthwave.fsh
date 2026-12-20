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

void main() {
    // Kynex Synthwave: retro neon grid horizon with a striped sun - the theme
    // color drives the grid, the sun keeps the classic magenta-orange fade.
    vec2 uv = gl_FragCoord.xy / uResolution;
    float t = uTime * uSpeed * 0.05;
    float horizon = 0.55;

    vec3 gridColor = uColor * (1.1 + uIntensity * 0.8);
    vec3 col;

    if (uv.y > horizon) {
        // Sky: dark violet with a gradient sun.
        col = mix(vec3(0.10, 0.02, 0.22), vec3(0.03, 0.01, 0.12), (uv.y - horizon) / (1.0 - horizon));
        vec2 sunPos = vec2(0.5, horizon - 0.02);
        float sunD = length((uv - sunPos) * vec2(1.35, 1.0));
        float sun = smoothstep(0.20, 0.19, sunD);
        // Horizontal scanline cuts in the sun's lower half.
        float stripes = step(0.45, fract((uv.y + t * 0.05) * 22.0));
        float sunMask = uv.y > horizon - 0.015 ? stripes : 1.0;
        vec3 sunCol = mix(vec3(1.0, 0.15, 0.55), vec3(1.0, 0.85, 0.30), smoothstep(0.14, 0.2, uv.y));
        col = mix(col, sunCol, sun * sunMask);
        col += gridColor * exp(-sunD * 9.0) * 0.4;
    } else {
        // Ground: pure dark with a perspective neon grid scrolling toward the
        // viewer and a bright horizon line.
        float depth = 1.0 / max(horizon - uv.y, 0.0015);
        float gx = abs(fract(depth * 0.35 - t) - 0.5);
        float gz = abs(fract(uv.x * (2.0 + uScale) + 0.5) - 0.5);
        float lineX = smoothstep(0.06, 0.0, gx) * depth;
        float lineZ = smoothstep(0.02, 0.0, gz);
        float glow = exp(-depth * 0.18);
        col = vec3(0.02, 0.005, 0.05);
        col += gridColor * min(lineX, 1.6) * glow;
        col += gridColor * min(lineZ, 1.2) * glow;
        float horizonGlow = exp(-(horizon - uv.y) * 55.0);
        col += gridColor * horizonGlow * 0.9;
    }

    col = mix(vec3(0.0), col, uAlpha);
    fragColor = vec4(col, uAlpha);
}
